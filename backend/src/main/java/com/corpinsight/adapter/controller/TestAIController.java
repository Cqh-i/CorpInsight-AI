package com.corpinsight.adapter.controller;

import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.service.AIService;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Temporary controller for testing AIService.
 * TODO: Remove after Step 10 (CompanyController) is implemented.
 */
@RestController
public class TestAIController {

    private final AIService aiService;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public TestAIController(AIService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/test/ai")
    public String testAI(
            @RequestParam(defaultValue = "Intel") String company,
            @RequestParam(defaultValue = "en") String language) {
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);
        return gson.toJson(snapshot);
    }
}
