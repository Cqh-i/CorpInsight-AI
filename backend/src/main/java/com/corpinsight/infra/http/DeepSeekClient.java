package com.corpinsight.infra.http;

import com.corpinsight.common.utils.GsonUtils;
import com.corpinsight.infra.OutboundContext;
import com.corpinsight.service.AIServiceException;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
public class DeepSeekClient {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekClient.class);
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final int MAX_RETRIES = 2;

    private final OkHttpClient httpClient;
    private final String apiKey;
    private final String baseUrl;
    private final String model;

    public DeepSeekClient(@Value("${deepseek.api-key}") String apiKey,
                          @Value("${deepseek.base-url}") String baseUrl,
                          @Value("${deepseek.model}") String model,
                          @Value("${deepseek.timeout}") long timeoutMs) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .build();
    }

    public String chatCompletion(String prompt) {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("model", model);

        JsonArray messages = new JsonArray();
        JsonObject message = new JsonObject();
        message.addProperty("role", "user");
        message.addProperty("content", prompt);
        messages.add(message);
        requestBody.add("messages", messages);

        JsonObject responseFormat = new JsonObject();
        responseFormat.addProperty("type", "json_object");
        requestBody.add("response_format", responseFormat);

        requestBody.addProperty("temperature", 0);

        String body = GsonUtils.toJson(requestBody);
        String url = baseUrl + "/v1/chat/completions";
        OutboundContext.addUrl(url);

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                Request request = new Request.Builder()
                        .url(url)
                        .addHeader("Authorization", "Bearer " + apiKey)
                        .addHeader("Content-Type", "application/json")
                        .post(RequestBody.create(body, JSON_MEDIA_TYPE))
                        .build();

                log.info("Calling DeepSeek API, attempt {}/{}", attempt + 1, MAX_RETRIES + 1);

                try (Response response = httpClient.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        String errorBody = response.body() != null ? response.body().string() : "no body";
                        log.error("DeepSeek API returned HTTP {}: {}", response.code(), errorBody);
                        if (attempt < MAX_RETRIES) {
                            continue;
                        }
                        throw new AIServiceException("DeepSeek API returned HTTP " + response.code() + ": " + errorBody);
                    }

                    String responseBody = response.body().string();
                    JsonObject json = GsonUtils.parseObject(responseBody);
                    JsonArray choices = json.getAsJsonArray("choices");
                    if (choices == null || choices.isEmpty()) {
                        throw new AIServiceException("DeepSeek API returned no choices");
                    }

                    return choices.get(0).getAsJsonObject()
                            .getAsJsonObject("message")
                            .get("content")
                            .getAsString();
                }
            } catch (IOException e) {
                log.error("DeepSeek API call failed, attempt {}/{}: {}", attempt + 1, MAX_RETRIES + 1, e.getMessage());
                if (attempt < MAX_RETRIES) {
                    continue;
                }
                throw new AIServiceException("DeepSeek API call failed after " + (MAX_RETRIES + 1) + " attempts", e);
            }
        }

        throw new AIServiceException("DeepSeek API call failed after exhausting all retries");
    }
}
