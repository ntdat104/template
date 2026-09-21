package io.tcbs.template.model;

import io.tcbs.template.enums.EventTypeEnum;
import io.tcbs.template.enums.InboxStatus;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@ToString
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "inbox_events", indexes = { @Index(columnList = "status"), @Index(columnList = "aggregate_code") })
public class InboxEvent extends AbstractAuditingEntity<Long> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Column(name = "request_id", nullable = false)
    private String requestId;

    @Column(name = "topic", nullable = false)
    private String topic;

    @Column(name = "\"partition\"", nullable = false)
    private Integer partition;

    @Column(name = "\"offset\"", nullable = false)
    private Long offset;

    @Column(name = "\"key\"", nullable = false)
    private String key;

    @Column(name = "timestamp", nullable = false)
    private Long timestamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventTypeEnum eventType;

    @Column(name = "aggregate_code", nullable = false)
    private String aggregateCode;

    @Column(name = "aggregate_type", nullable = false)
    private String aggregateType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private InboxStatus status;

    @Column(name = "processed_at")
    private Instant processedAt;
}
