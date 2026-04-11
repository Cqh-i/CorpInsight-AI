package com.corpinsight.adapter.controller;

import com.corpinsight.common.utils.GsonUtils;
import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.model.CompanySnapshot.Customer;
import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import com.corpinsight.service.AIService;
import com.corpinsight.service.ChartService;
import com.corpinsight.service.DocumentService;
import com.corpinsight.service.LogoService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Temporary controller for testing AIService, LogoService, and ChartService.
 * TODO: Remove after Step 10 (CompanyController) is implemented.
 */
@RestController
public class TestAIController {

    private final AIService aiService;
    private final LogoService logoService;
    private final ChartService chartService;
    private final DocumentService documentService;

    public TestAIController(AIService aiService, LogoService logoService,
                            ChartService chartService, DocumentService documentService) {
        this.aiService = aiService;
        this.logoService = logoService;
        this.chartService = chartService;
        this.documentService = documentService;
    }

    @GetMapping("/test/ai")
    public String testAI(
            @RequestParam(defaultValue = "Intel") String company,
            @RequestParam(defaultValue = "en") String language) {
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);
        return GsonUtils.toPrettyJson(snapshot);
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

    @GetMapping("/test/chart")
    public ResponseEntity<byte[]> testChart() {
        List<RevenueSegment> segments = new ArrayList<>();
        segments.add(createSegment("Client Computing", 52.0));
        segments.add(createSegment("Data Center & AI", 26.0));
        segments.add(createSegment("Network & Edge", 12.0));
        segments.add(createSegment("Mobileye", 4.0));
        segments.add(createSegment("Foundry Services", 3.0));
        segments.add(createSegment("Other", 3.0));

        byte[] png = chartService.generatePieChart(segments);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    private static RevenueSegment createSegment(String name, double percentage) {
        RevenueSegment seg = new RevenueSegment();
        seg.setName(name);
        seg.setPercentage(percentage);
        return seg;
    }

    @GetMapping("/test/pdf")
    public ResponseEntity<byte[]> testPdf(
            @RequestParam(defaultValue = "Intel") String company,
            @RequestParam(defaultValue = "en") String language) {
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);
        logoService.fetchLogos(snapshot.getCustomers());
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] pdf = documentService.generatePdf(snapshot, chartPng);

        String filename = snapshot.getTicker() + "_CompanySnapshot.pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/test/pptx")
    public ResponseEntity<byte[]> testPptx(
            @RequestParam(defaultValue = "Intel") String company,
            @RequestParam(defaultValue = "en") String language) {
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);
        logoService.fetchLogos(snapshot.getCustomers());
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] pptx = documentService.generatePptx(snapshot, chartPng);

        String filename = snapshot.getTicker() + "_CompanySnapshot.pptx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation"))
                .body(pptx);
    }

    @GetMapping("/test/docx")
    public ResponseEntity<byte[]> testDocx(
            @RequestParam(defaultValue = "Intel") String company,
            @RequestParam(defaultValue = "en") String language) {
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);
        logoService.fetchLogos(snapshot.getCustomers());
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] docx = documentService.generateDocx(snapshot, chartPng);

        String filename = snapshot.getTicker() + "_CompanySnapshot.docx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(docx);
    }
}
