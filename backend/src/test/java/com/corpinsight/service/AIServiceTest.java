package com.corpinsight.service;

import com.corpinsight.infra.http.DeepSeekClient;
import com.corpinsight.model.CompanySnapshot;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class AIServiceTest {

    private final DeepSeekClient deepSeekClient = new DeepSeekClient("", "", "", 60000L);
    private final AIService aiService = new AIService(deepSeekClient);

    @Test
    void parseResponse_validJson_returnsCompanySnapshot() throws Exception {
        String json = """
                {
                  "companyName": "Intel Corporation",
                  "ticker": "INTC",
                  "employeeCount": "85,100+",
                  "foundedYear": 1968,
                  "headquarters": "Santa Clara, CA",
                  "customers": [
                    {"name": "Microsoft", "domain": "microsoft.com"},
                    {"name": "Google", "domain": "google.com"}
                  ],
                  "revenueSegments": [
                    {"name": "Client Computing Group", "percentage": 45.7},
                    {"name": "Data Center & AI", "percentage": 24.0},
                    {"name": "Intel Foundry", "percentage": 25.3},
                    {"name": "All Other", "percentage": 5.0}
                  ]
                }
                """;

        Method parseMethod = AIService.class.getDeclaredMethod("parseResponse", String.class);
        parseMethod.setAccessible(true);
        CompanySnapshot snapshot = (CompanySnapshot) parseMethod.invoke(aiService, json);

        assertEquals("Intel Corporation", snapshot.getCompanyName());
        assertEquals("INTC", snapshot.getTicker());
        assertEquals("85,100+", snapshot.getEmployeeCount());
        assertEquals(1968, snapshot.getFoundedYear());
        assertEquals("Santa Clara, CA", snapshot.getHeadquarters());
        assertEquals(2, snapshot.getCustomers().size());
        assertEquals("Microsoft", snapshot.getCustomers().get(0).getName());
        assertEquals("microsoft.com", snapshot.getCustomers().get(0).getDomain());
        assertEquals(4, snapshot.getRevenueSegments().size());

        double totalPercentage = snapshot.getRevenueSegments().stream()
                .mapToDouble(CompanySnapshot.RevenueSegment::getPercentage)
                .sum();
        assertEquals(100.0, totalPercentage, 1.0);
    }

    @Test
    void parseResponse_invalidJson_throwsAIServiceException() throws Exception {
        Method parseMethod = AIService.class.getDeclaredMethod("parseResponse", String.class);
        parseMethod.setAccessible(true);

        assertThrows(Exception.class, () -> {
            try {
                parseMethod.invoke(aiService, "not valid json");
            } catch (java.lang.reflect.InvocationTargetException e) {
                throw e.getCause();
            }
        });
    }
}
