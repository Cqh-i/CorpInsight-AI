package com.corpinsight.adapter.controller;

import com.corpinsight.adapter.controller.dto.GenerateInput;
import com.corpinsight.common.BizCode;
import com.corpinsight.common.BizException;
import com.corpinsight.common.ExportFormat;
import com.corpinsight.model.CompanySnapshot;
import jakarta.validation.Valid;
import com.corpinsight.service.AIService;
import com.corpinsight.service.ChartService;
import com.corpinsight.service.DocumentService;
import com.corpinsight.service.LogoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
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
    public ResponseEntity<byte[]> generate(@Valid @RequestBody GenerateInput request) {
        // Normalize and validate format
        ExportFormat format;
        if (request.getFormat() == null) {
            format = ExportFormat.PDF;
        } else {
            format = ExportFormat.fromString(request.getFormat());
            if (format == null) {
                throw new BizException(BizCode.INVALID_FORMAT,
                        "Invalid format: " + request.getFormat() + ". Must be one of: pdf, docx, pptx");
            }
        }

        // Normalize language
        String language = request.getLanguage() != null ? request.getLanguage().toLowerCase() : "en";
        if (!VALID_LANGUAGES.contains(language)) {
            language = "en";
        }

        String company = request.getCompany().trim();
        log.info("Generating {} for company '{}' (language={})", format.getExtension(), company, language);

        // 1. Fetch company data from AI
        CompanySnapshot snapshot = aiService.fetchCompanyData(company, language);

        // 2. Fetch logos concurrently
        logoService.fetchLogos(snapshot.getCustomers());

        // 3. Generate pie chart (no legend — legend rendered in document)
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());

        // 4. Generate document
        byte[] document = switch (format) {
            case DOCX -> documentService.generateDocx(snapshot, chartPng);
            case PPTX -> documentService.generatePptx(snapshot, chartPng);
            case PDF -> documentService.generatePdf(snapshot, chartPng);
        };

        // 5. Build response
        String ticker = snapshot.getTicker() != null ? snapshot.getTicker() : company;
        String filename = ticker + "_CompanySnapshot." + format.getExtension();

        log.info("Generated {} ({} bytes) for '{}'", format.name(), document.length, company);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(format.getContentType())
                .body(document);
    }
}
