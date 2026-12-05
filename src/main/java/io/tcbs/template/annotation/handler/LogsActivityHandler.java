package io.tcbs.template.annotation.handler;

import io.tcbs.template.annotation.LogsActivity;
import io.tcbs.template.constants.AspectOrder;
import io.tcbs.template.constants.Constant;
import io.tcbs.template.constants.RequestKey;
import io.tcbs.template.enums.ErrorCode;
import io.tcbs.template.enums.LogType;
import io.tcbs.template.util.ContextUtil;
import io.tcbs.template.util.MessagesUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Aspect
@Component
@Order(AspectOrder.LOGS_ACTIVITY)
@RequiredArgsConstructor
public class LogsActivityHandler {

    private final ObjectMapper objectMapper;

    @Around("@annotation(logsActivity)")
    public Object logsActivityAnnotation(ProceedingJoinPoint joinPoint, LogsActivity logsActivity) throws Throwable {
        if (logsActivity.type() == LogType.HTTP) {
            return handleHttpLog(joinPoint);
        } else {
            return handleMethodLog(joinPoint);
        }
    }

    private Object handleHttpLog(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        HttpServletRequest request = null;
        HttpServletResponse response = null;

        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes servletAttrs) {
            request = servletAttrs.getRequest();
            response = servletAttrs.getResponse();
        }

        Map<String, Object> requestLog = buildBaseLog(joinPoint, RequestKey.REQUEST);
        requestLog.put(RequestKey.METHOD, request != null ? request.getMethod() : joinPoint.getSignature().getName());
        requestLog.put(RequestKey.PATH, request != null ? request.getRequestURI() : joinPoint.getSignature().toShortString());
        requestLog.put(RequestKey.QUERY_STRING, request != null ? request.getQueryString() : null);
        requestLog.put(RequestKey.REQUEST_PARAMS, request != null ? request.getParameterMap() : joinPoint.getArgs());
        requestLog.put(RequestKey.CLIENT_IP, request != null ? request.getRemoteAddr() : "N/A");
        requestLog.put(RequestKey.USER_AGENT, request != null ? request.getHeader("User-Agent") : "N/A");
        requestLog.put(RequestKey.START_TIME, startTime);
        requestLog.put(RequestKey.DATETIME, new Date().toString());
        requestLog.put(RequestKey.REQUEST_BODY, toJson(extractRequestBody(joinPoint)));

        if (request != null) {
            requestLog.put(RequestKey.HEADERS, extractHeaders(request));
        }

        log.info("API LOG REQUEST: {}", toJson(requestLog));

        try {
            Object result = joinPoint.proceed();
            long endTime = System.currentTimeMillis();

            Map<String, Object> responseLog = buildBaseLog(joinPoint, RequestKey.RESPONSE);
            responseLog.put(RequestKey.METHOD, request != null ? request.getMethod() : joinPoint.getSignature().getName());
            responseLog.put(RequestKey.PATH, request != null ? request.getRequestURI() : joinPoint.getSignature().toShortString());
            responseLog.put(RequestKey.STATUS, response != null ? response.getStatus() : 200);
            responseLog.put(RequestKey.RESPONSE_BODY, result);
            responseLog.put(RequestKey.START_TIME, startTime);
            responseLog.put(RequestKey.END_TIME, endTime);
            responseLog.put(RequestKey.EXECUTION_TIME, endTime - startTime);
            responseLog.put(RequestKey.TIMESTAMP, Instant.now().toEpochMilli());
            responseLog.put(RequestKey.MESSAGE, MessagesUtil.getMessage(ErrorCode.SUCCESS));

            log.info("API LOG RESPONSE SUCCESS: {}", toJson(responseLog));
            return result;
        } catch (Throwable ex) {
            long endTime = System.currentTimeMillis();

            Map<String, Object> responseLog = buildBaseLog(joinPoint, RequestKey.RESPONSE);
            responseLog.put(RequestKey.METHOD, request != null ? request.getMethod() : joinPoint.getSignature().getName());
            responseLog.put(RequestKey.PATH, request != null ? request.getRequestURI() : joinPoint.getSignature().toShortString());
            responseLog.put(RequestKey.STATUS, 500);
            responseLog.put(RequestKey.ERRORS, ex.getMessage());
            responseLog.put(RequestKey.START_TIME, startTime);
            responseLog.put(RequestKey.END_TIME, endTime);
            responseLog.put(RequestKey.EXECUTION_TIME, endTime - startTime);
            responseLog.put(RequestKey.TIMESTAMP, Instant.now().toEpochMilli());
            responseLog.put(RequestKey.MESSAGE, MessagesUtil.getMessage(ErrorCode.INTERNAL_SERVER_ERROR));

            log.error("API LOG RESPONSE ERROR: {}", toJson(responseLog), ex);
            throw ex;
        }
    }

    private Object handleMethodLog(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        Map<String, Object> logData = buildBaseLog(joinPoint, RequestKey.METHOD);
        logData.put(RequestKey.METHOD, joinPoint.getSignature().toShortString());
        logData.put(RequestKey.START_TIME, startTime);
        logData.put(RequestKey.DATETIME, new Date().toString());
        logData.put(RequestKey.REQUEST_BODY, toJson(joinPoint.getArgs()));

        try {
            Object result = joinPoint.proceed();
            long endTime = System.currentTimeMillis();

            logData.put(RequestKey.RESPONSE_BODY, result);
            logData.put(RequestKey.END_TIME, endTime);
            logData.put(RequestKey.EXECUTION_TIME, endTime - startTime);
            logData.put(RequestKey.TIMESTAMP, Instant.now().toEpochMilli());
            logData.put(RequestKey.STATUS, "SUCCESS");
            logData.put(RequestKey.MESSAGE, MessagesUtil.getMessage(ErrorCode.SUCCESS));

            log.info("METHOD LOG SUCCESS: {}", toJson(logData));
            return result;
        } catch (Throwable ex) {
            long endTime = System.currentTimeMillis();

            logData.put(RequestKey.END_TIME, endTime);
            logData.put(RequestKey.EXECUTION_TIME, endTime - startTime);
            logData.put(RequestKey.TIMESTAMP, Instant.now().toEpochMilli());
            logData.put(RequestKey.ERRORS, ex.getMessage());
            logData.put(RequestKey.STATUS, "ERROR");
            logData.put(RequestKey.MESSAGE, MessagesUtil.getMessage(ErrorCode.INTERNAL_SERVER_ERROR));

            log.error("METHOD LOG ERROR: {}", toJson(logData), ex);
            throw ex;
        }
    }

    private Map<String, Object> buildBaseLog(ProceedingJoinPoint joinPoint, String messageType) {
        Map<String, Object> logData = new HashMap<>();
        logData.put(RequestKey.REQUEST_ID, ContextUtil.getRequestId());
        logData.put(RequestKey.SERVICE_NAME, Constant.SERVICE_NAME);
        logData.put(RequestKey.SERVICE_VERSION, Constant.SERVICE_VERSION);
        logData.put(RequestKey.CODE_FILE, joinPoint.getSignature().getDeclaringTypeName());
        logData.put(RequestKey.MESSAGE_TYPE, messageType);
        return logData;
    }

    private Map<String, String> extractHeaders(HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            headers.put(name, request.getHeader(name));
        }
        return headers;
    }

    private Object extractRequestBody(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] paramNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();

        Map<String, Object> bodyMap = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof HttpServletRequest || args[i] instanceof HttpServletResponse) continue;
            bodyMap.put(paramNames[i], args[i]);
        }

        return bodyMap.size() == 1 ? bodyMap.values().iterator().next() : bodyMap;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }
}
