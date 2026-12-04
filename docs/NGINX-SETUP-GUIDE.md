# Hướng dẫn setup Nginx (edge proxy trước Kong)

Stack tham chiếu: Nginx `1.28.0-alpine`, Kong Gateway OSS `3.9.1` (xem [KONG-SETUP-GUIDE.md](KONG-SETUP-GUIDE.md)), Docker Compose.

---

## 1. Brainstorming — Nginx đặt ở đâu?

| # | Phương án | Ưu | Nhược | Kết luận |
|---|---|---|---|---|
| A | **Nginx (edge) → Kong → app** | Tách bạch: Nginx lo tầng kết nối (TLS, gzip, static, chống flood thô), Kong lo tầng API (route, auth, rate limit theo consumer, plugin). Thay/nâng cấp từng lớp độc lập | Thêm 1 hop (~<1ms trong cùng network) | ✅ **Đang dùng** |
| B | Nginx thay Kong làm API gateway | Ít thành phần | Auth, rate limit theo consumer, key-auth/JWT, metrics theo route… phải tự viết bằng Lua/OpenResty — chính là thứ Kong đã đóng gói sẵn (Kong chạy trên OpenResty/Nginx) | ❌ |
| C | Nginx phục vụ frontend (SPA) + proxy `/api` sang Kong | 1 domain cho cả web và API, không cần CORS | Chỉ có ý nghĩa khi có frontend | Mở rộng từ A khi cần (mục 5) |
| D | Kong → Nginx → app (Nginx làm sidecar/LB cho từng service) | Cache/LB cục bộ cho từng service | Kong đã có upstream + health check + load balancing; trên k8s đã có Service | ❌ |

Phân chia trách nhiệm ở phương án A:

| Việc | Nginx | Kong |
|---|---|---|
| TLS termination, HTTP/2, redirect 80→443 | ✅ | |
| gzip, security headers, `client_max_body_size` | ✅ | (request-size-limiting dự phòng) |
| Sinh `X-Request-ID` sớm nhất, access log JSON | ✅ | forward (correlation-id) |
| Static file / SPA | ✅ | |
| Routing theo service, strip prefix | | ✅ |
| Auth (key-auth, JWT), rate limit theo consumer/IP | | ✅ |
| Metrics theo route/service | `stub_status` (tổng) | ✅ prometheus |

## 2. Luồng request

```
Client ──► Nginx :80 ──► Kong :8000 ──► app :8080
           │              │              │
           │ X-Request-ID │ giữ nguyên   │ RequestIdFilter → MDC → log
           │ (sinh nếu    │ (correlation │
           │  thiếu)      │  -id)        │
```

Cùng một `request_id` xuất hiện trong access log Nginx, header response và log app → trace xuyên suốt 3 lớp.

## 3. Các file trong repo

| Đường dẫn | Nội dung |
|---|---|
| `docker-compose.yml` | Service `nginx` (phụ thuộc `kong` healthy) |
| `nginx/nginx.conf` | Cấu hình chung: worker, log JSON, gzip, map request id / websocket |
| `nginx/conf.d/default.conf` | Upstream `kong`, server block `:80` (proxy + `/nginx-health`), server block `:8081` (`/nginx-status`, không publish) |

Điểm đáng chú ý trong config:

- `map $http_x_request_id $req_id` — giữ id client gửi lên, thiếu thì dùng `$request_id` của Nginx.
- `upstream kong { keepalive 64; }` + `proxy_http_version 1.1` — tái sử dụng kết nối Nginx→Kong. Để keepalive thực sự hoạt động, header `Connection` phải rỗng khi request không phải WebSocket — đã xử lý bằng `map $http_upgrade $connection_upgrade`.
- `client_max_body_size 10m` — khớp `request-size-limiting` của Kong; chặn ở Nginx để body lớn không đi tới Kong.
- `proxy_next_upstream error timeout` — mặc định Nginx **không** retry POST/PATCH/LOCK (non-idempotent), giữ nguyên hành vi đó.

## 4. Chạy local

```bash
docker compose --env-file .env.docker up -d nginx   # tự kéo kong, app...

curl -i http://localhost/template/api/v1/thread
curl -i http://localhost/nginx-health

# Validate & reload config không downtime
docker compose exec nginx nginx -t
docker compose exec nginx nginx -s reload
```

Bộ request mẫu đi qua đủ Nginx → Kong → app: `api.http` (gọi thẳng app: `test.http`).

Port 80 bị chiếm → `NGINX_HTTP_PORT=8088 docker compose ... up -d nginx`.

## 5. Mở rộng

### 5.1. HTTPS

```nginx
server {
    listen 80;
    server_name api.example.com;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl;
    http2 on;
    server_name api.example.com;

    ssl_certificate     /etc/nginx/certs/fullchain.pem;
    ssl_certificate_key /etc/nginx/certs/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_session_cache shared:SSL:10m;

    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;

    # ...các location giống default.conf
}
```

Compose: mount `./nginx/certs:/etc/nginx/certs:ro` và map thêm port `443:443`. Local dùng `mkcert` để có cert tin cậy.

### 5.2. Frontend SPA (phương án C)

```nginx
location / {
    root /usr/share/nginx/html;
    try_files $uri $uri/ /index.html;
}

location ~* \.(js|css|png|svg|woff2)$ {
    root /usr/share/nginx/html;
    expires 30d;
    add_header Cache-Control "public, immutable";
}

location /api/ {
    proxy_pass http://kong/;   # /api/template/... -> Kong /template/...
    # ...proxy_set_header như default.conf
}
```

### 5.3. Chống flood thô

Kong đã rate limit theo nghiệp vụ. Ở Nginx chỉ nên đặt ngưỡng rộng để chặn flood trước khi tốn tài nguyên Kong:

```nginx
# trong http {}
limit_req_zone  $binary_remote_addr zone=per_ip:10m rate=50r/s;
limit_conn_zone $binary_remote_addr zone=conn_ip:10m;

# trong location /
limit_req  zone=per_ip burst=100 nodelay;
limit_conn conn_ip 50;
limit_req_status 429;
```

### 5.4. Metrics

`/nginx-status` (stub_status) nằm ở port nội bộ `8081`, không map ra host. Không dùng `allow/deny` theo dải IP private trên port 80 vì Docker Desktop NAT request từ host thành IP của bridge network (vd. `192.168.x.1`) → lọt qua allow. Dùng `nginx/nginx-prometheus-exporter` với `--nginx.scrape-uri=http://nginx:8081/nginx-status`.

## 6. Production / Kubernetes

- **Chỉ public Nginx** (80/443). Bỏ `ports` của `kong` (8000) và `app` (8080), để chúng chỉ nhận traffic trong network nội bộ.
- Kong đứng sau Nginx → đặt `KONG_TRUSTED_IPS` = CIDR network nội bộ (thay `0.0.0.0/0`) để Kong lấy đúng IP client từ `X-Forwarded-For` do Nginx gắn, client bên ngoài không giả mạo được.
- **Trên k8s thường không cần lớp Nginx riêng**: Cloud LB (TLS) → Kong Ingress Controller là đủ. Lưu ý project **`ingress-nginx` (kubernetes/ingress-nginx) đã ngừng phát triển** từ tháng 3/2026 (không còn bản vá bảo mật) → không chọn nó làm ingress mới; dùng Kong Ingress Controller / Gateway API.
- Giữ lớp Nginx khi: chạy trên VM/bare-metal, cần phục vụ static/SPA cùng domain, hoặc cần TLS termination mà không có cloud LB.

## 7. Troubleshooting

| Triệu chứng | Nguyên nhân thường gặp |
|---|---|
| Nginx không start: `host not found in upstream "kong:8000"` | Kong chưa chạy / khác network. Compose đã `depends_on: kong: service_healthy` |
| `502 Bad Gateway` từ Nginx (`Server: nginx`) | Kong down |
| `502` có header `Via: kong` | App down — xem troubleshooting Kong |
| `413 Request Entity Too Large` | Vượt `client_max_body_size` |
| `504 Gateway Time-out` | Tăng `proxy_read_timeout` (Nginx) **và** `read_timeout` (Kong) — lớp nào timeout ngắn hơn sẽ cắt trước |
| Sửa config không ăn | Quên `nginx -s reload`; hoặc file mount sai đường dẫn |

Log: `docker compose logs -f nginx` (access log dạng JSON trên stdout).
