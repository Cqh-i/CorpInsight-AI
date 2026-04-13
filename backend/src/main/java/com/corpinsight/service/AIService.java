package com.corpinsight.service;

import com.corpinsight.common.enums.OutputLanguageEnum;
import com.corpinsight.common.utils.GsonUtils;
import com.corpinsight.infra.http.DeepSeekClient;
import com.corpinsight.model.CompanySnapshot;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);

    private final DeepSeekClient deepSeekClient;

    public AIService(DeepSeekClient deepSeekClient) {
        this.deepSeekClient = deepSeekClient;
    }

    public CompanySnapshot fetchCompanyData(String companyInput, OutputLanguageEnum language) {
        String prompt = buildPrompt(companyInput, language);
        String jsonContent = deepSeekClient.chatCompletion(prompt);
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
