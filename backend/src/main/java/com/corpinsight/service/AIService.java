package com.corpinsight.service;

import com.corpinsight.common.enums.OutputLanguageEnum;
import com.corpinsight.common.utils.GsonUtils;
import com.corpinsight.model.CompanySnapshot;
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
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final int MAX_RETRIES = 2;

    private final OkHttpClient httpClient;

    @Value("${deepseek.api-key}")
    private String apiKey;

    @Value("${deepseek.base-url}")
    private String baseUrl;

    @Value("${deepseek.model}")
    private String model;

    public AIService(@Value("${deepseek.timeout}") long timeoutMs) {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .build();
    }

    public CompanySnapshot fetchCompanyData(String companyInput, OutputLanguageEnum language) {
        String prompt = buildPrompt(companyInput, language);
        String jsonContent = callDeepSeekApi(prompt);
        log.debug("DeepSeek raw response JSON: {}", jsonContent);
        return parseResponse(jsonContent);
    }

    private String buildPrompt(String companyInput, OutputLanguageEnum language) {
        String langInstruction = language == OutputLanguageEnum.ZH
                ? "All text fields (companyName, headquarters, customer names, revenue segment names) MUST be in Chinese."
                : "All text fields (companyName, headquarters, customer names, revenue segment names) MUST be in English.";

        return """
                You are a company research analyst. Given a company name or stock ticker, return structured JSON data about the company.

                Company input: %s

                %s

                Return a JSON object with exactly these fields:
                {
                  "companyName": "Full official company name",
                  "ticker": "Stock ticker symbol (e.g. INTC, NVDA, 0700.HK)",
                  "employeeCount": "Approximate employee count as a formatted string (e.g. '85,100+')",
                  "foundedYear": 1968,
                  "headquarters": "City, State/Country",
                  "customers": [
                    {"name": "Customer company name", "domain": "customer-company.com"}
                  ],
                  "revenueSegments": [
                    {"name": "Segment name", "percentage": 45.7}
                  ]
                }

                Rules:
                - customers: return exactly 6 major customers. The "domain" must be the company's primary official website domain (e.g. "microsoft.com", "aws.amazon.com").
                - revenueSegments: return the major business segments with percentage of total revenue. Percentages must sum to approximately 100.
                - ticker: use the most commonly recognized stock ticker.
                - employeeCount: use approximate latest known figure, formatted with commas.
                - Return ONLY the JSON object, no additional text.
                """.formatted(companyInput, langInstruction);
    }

    private String callDeepSeekApi(String prompt) {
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

    private CompanySnapshot parseResponse(String jsonContent) {
        try {
            JsonObject root = GsonUtils.parseObject(jsonContent);

            CompanySnapshot snapshot = new CompanySnapshot();
            snapshot.setCompanyName(root.get("companyName").getAsString());
            snapshot.setTicker(root.get("ticker").getAsString());
            snapshot.setEmployeeCount(root.get("employeeCount").getAsString());
            snapshot.setFoundedYear(root.get("foundedYear").getAsInt());
            snapshot.setHeadquarters(root.get("headquarters").getAsString());

            List<CompanySnapshot.Customer> customers = new ArrayList<>();
            JsonArray customersArray = root.getAsJsonArray("customers");
            if (customersArray != null) {
                for (var element : customersArray) {
                    JsonObject obj = element.getAsJsonObject();
                    CompanySnapshot.Customer customer = new CompanySnapshot.Customer();
                    customer.setName(obj.get("name").getAsString());
                    customer.setDomain(obj.get("domain").getAsString());
                    customers.add(customer);
                }
            }
            snapshot.setCustomers(customers);

            List<CompanySnapshot.RevenueSegment> segments = new ArrayList<>();
            JsonArray segmentsArray = root.getAsJsonArray("revenueSegments");
            if (segmentsArray != null) {
                for (var element : segmentsArray) {
                    JsonObject obj = element.getAsJsonObject();
                    CompanySnapshot.RevenueSegment segment = new CompanySnapshot.RevenueSegment();
                    segment.setName(obj.get("name").getAsString());
                    segment.setPercentage(obj.get("percentage").getAsDouble());
                    segments.add(segment);
                }
            }
            snapshot.setRevenueSegments(segments);

            return snapshot;
        } catch (Exception e) {
            throw new AIServiceException("Failed to parse DeepSeek API response: " + e.getMessage(), e);
        }
    }
}
