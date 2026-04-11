package com.corpinsight.adapter.controller;

import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.model.CompanySnapshot.Customer;
import com.corpinsight.service.AIService;
import com.corpinsight.service.LogoService;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Temporary controller for testing AIService and LogoService.
 * TODO: Remove after Step 10 (CompanyController) is implemented.
 */
@RestController
public class TestAIController {

    private final AIService aiService;
    private final LogoService logoService;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public TestAIController(AIService aiService, LogoService logoService) {
        this.aiService = aiService;
        this.logoService = logoService;
    }

    @GetMapping("/test/ai")
    public String testAI(
            @RequestParam(defaultValue = "Intel") String company,
            @RequestParam(defaultValue = "en") String language) {
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);
        return gson.toJson(snapshot);
    }

    @GetMapping("/test/logo")
    public List<Map<String, Object>> testLogo(
            @RequestParam(defaultValue = "microsoft.com,google.com,apple.com") String domains) {
        List<Customer> customers = new ArrayList<>();
        for (String domain : domains.split(",")) {
            Customer c = new Customer();
            c.setName(domain.trim().split("\\.")[0]);
            c.setDomain(domain.trim());
            customers.add(c);
        }
        logoService.fetchLogos(customers);
        return customers.stream().map(c -> Map.<String, Object>of(
                "name", c.getName(),
                "domain", c.getDomain(),
                "logoUrl", c.getLogoUrl() != null ? c.getLogoUrl() : "",
                "bytesLength", c.getLogoBytes() != null ? c.getLogoBytes().length : 0
        )).collect(Collectors.toList());
    }
}
