package com.corpinsight.common.aspect;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.corpinsight.infra.OutboundContext;

import java.io.IOException;
import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

@Aspect
@Component
public class TrafficLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(TrafficLoggingAspect.class);
    private static final int MAX_JSON_LENGTH = 200;

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(byte[].class, new TypeAdapter<byte[]>() {
                @Override
                public void write(JsonWriter out, byte[] value) throws IOException {
                    out.value("byte[" + (value == null ? 0 : value.length) + "]");
                }

                @Override
                public byte[] read(JsonReader in) {
                    throw new UnsupportedOperationException();
                }
            })
            .create();

    @Pointcut("execution(* com.corpinsight.adapter..*(..)) "
            + "&& !within(com.corpinsight.adapter.controller.GlobalExceptionHandler)")
    public void inbound() {
    }

    @Pointcut("execution(* com.corpinsight.infra..*(..))")
    public void outbound() {
    }

    @Around("inbound()")
    public Object logInbound(ProceedingJoinPoint joinPoint) throws Throwable {
        return doLog(joinPoint, "INBOUND");
    }

    @Around("outbound()")
    public Object logOutbound(ProceedingJoinPoint joinPoint) throws Throwable {
        return doLog(joinPoint, "OUTBOUND");
    }

    private Object doLog(ProceedingJoinPoint joinPoint, String direction) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        String args = summarizeArgs(joinPoint.getArgs());

        String status = "ERR";
        String detail = "";
        Object result = null;
        long start = System.nanoTime();
        try {
            result = joinPoint.proceed();
            status = "OK";
            detail = "result=" + summarizeResult(result);
            return result;
        } catch (Throwable ex) {
            detail = "threw=" + ex.getClass().getSimpleName();
            throw ex;
        } finally {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            List<String> urls = OutboundContext.drainUrls();
            String endpoint = urls.isEmpty() ? "" : " url=" + String.join(", ", urls);
            log.info("[{}] {}.{}(){} args={} => {} {} elapsed={}ms",
                    direction, className, methodName, endpoint, args, status, detail, elapsedMs);
        }
    }

    private String summarizeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        return Arrays.stream(args)
                .map(this::summarizeObject)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private String summarizeResult(Object result) {
        if (result instanceof ResponseEntity<?> resp) {
            Object body = resp.getBody();
            String bodyDesc = (body instanceof byte[] bytes)
                    ? "byte[" + bytes.length + "]"
                    : summarizeObject(body);
            return "ResponseEntity(status=" + resp.getStatusCode().value() + ", body=" + bodyDesc + ")";
        }
        return summarizeObject(result);
    }

    private String summarizeObject(Object obj) {
        if (obj == null) {
            return "null";
        }
        if (obj instanceof byte[] bytes) {
            return "byte[" + bytes.length + "]";
        }
        try {
            String json = GSON.toJson(obj);
            if (json.length() > MAX_JSON_LENGTH) {
                return json.substring(0, MAX_JSON_LENGTH) + "...(truncated)";
            }
            return json;
        } catch (Exception e) {
            return obj.getClass().getSimpleName() + "(serialization failed)";
        }
    }
}
