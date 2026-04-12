package com.corpinsight.adapter.controller;

import com.corpinsight.adapter.controller.dto.GenerateInput;
import com.corpinsight.common.BizCode;
import com.corpinsight.common.BizException;
import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.service.AIService;
import com.corpinsight.service.ChartService;
import com.corpinsight.service.DocumentService;
import com.corpinsight.service.LogoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api")
public class CompanyController {

    private static final Logger log = LoggerFactory.getLogger(CompanyController.class);
    private static final Set<String> VALID_FORMATS = Set.of("pdf", "docx", "pptx");
    private static final Set<String> VALID_LANGUAGES = Set.of("en", "zh");

    private final AIService aiService;
    private final LogoService logoService;
    private final ChartService chartService;
    private final DocumentService documentService;

    public CompanyController(AIService aiService, LogoService logoService,
                             ChartService chartService, DocumentService documentService) {
        this.aiService = aiService;
        this.logoService = logoService;
        this.chartService = chartService;
        this.documentService = documentService;
    }

    @PostMapping("/generate")
    public ResponseEntity<byte[]> generate(@RequestBody GenerateInput request) {
        // Validate company
        if (request.getCompany() == null || request.getCompany().isBlank()) {
            throw new BizException(BizCode.COMPANY_REQUIRED, "company is required");
        }

        // Normalize and validate format
        String format = request.getFormat() != null ? request.getFormat().toLowerCase() : "pdf";
        if (!VALID_FORMATS.contains(format)) {
            throw new BizException(BizCode.INVALID_FORMAT, "Invalid format: " + format + ". Must be one of: pdf, docx, pptx");
        }

        // Normalize language
        String language = request.getLanguage() != null ? request.getLanguage().toLowerCase() : "en";
        if (!VALID_LANGUAGES.contains(language)) {
            language = "en";
        }

        String company = request.getCompany().trim();
        log.info("Generating {} for company '{}' (language={})", format, company, language);

        // 1. Fetch company data from AI
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);

        // 2. Fetch logos concurrently
        logoService.fetchLogos(snapshot.getCustomers());

        // 3. Generate pie chart (no legend — legend rendered in document)
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());

        // 4. Generate document
        byte[] document = switch (format) {
            case "docx" -> documentService.generateDocx(snapshot, chartPng);
            case "pptx" -> documentService.generatePptx(snapshot, chartPng);
            default -> documentService.generatePdf(snapshot, chartPng);
        };

        // 5. Build response
        String ticker = snapshot.getTicker() != null ? snapshot.getTicker() : company;
        String filename = ticker + "_CompanySnapshot." + format;
        MediaType contentType = switch (format) {
            case "docx" -> MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            case "pptx" -> MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation");
            default -> MediaType.APPLICATION_PDF;
        };

        log.info("Generated {} ({} bytes) for '{}'", format.toUpperCase(), document.length, company);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(contentType)
                .body(document);
    }
}
