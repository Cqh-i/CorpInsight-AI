package com.corpinsight.service;

import com.corpinsight.common.enums.OutputLanguageEnum;
import com.corpinsight.infra.http.LogoClient;
import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.model.CompanySnapshot.Customer;
import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentServiceTest {

    private DocumentService documentService;
    private ChartService chartService;

    @BeforeEach
    void setUp() {
        documentService = new DocumentService();
        chartService = new ChartService();
    }

    private CompanySnapshot buildSnapshot() {
        CompanySnapshot s = new CompanySnapshot();
        s.setCompanyName("Intel Corporation");
        s.setTicker("INTC");
        s.setEmployeeCount("131,900");
        s.setFoundedYear(1968);
        s.setHeadquarters("Santa Clara, California, United States");

        List<Customer> customers = new ArrayList<>();
        String[] names = {"Microsoft", "Dell", "HP", "Lenovo", "Apple", "AWS"};
        for (String name : names) {
            Customer c = new Customer();
            c.setName(name);
            c.setDomain(name.toLowerCase() + ".com");
            // Use placeholder bytes via LogoService
            LogoService logoService = new LogoService(new LogoClient("", "", 0));
            c.setLogoBytes(logoService.generatePlaceholder(name));
            customers.add(c);
        }
        s.setCustomers(customers);

        List<RevenueSegment> segs = new ArrayList<>();
        segs.add(seg("Client Computing", 52.0));
        segs.add(seg("Data Center & AI", 26.0));
        segs.add(seg("Network & Edge", 12.0));
        segs.add(seg("Mobileye", 4.0));
        segs.add(seg("Foundry Services", 3.0));
        segs.add(seg("Other", 3.0));
        s.setRevenueSegments(segs);

        return s;
    }

    private RevenueSegment seg(String name, double pct) {
        RevenueSegment s = new RevenueSegment();
        s.setName(name);
        s.setPercentage(pct);
        return s;
    }

    @Test
    void generatePdf_returnsValidPdf() {
        CompanySnapshot snapshot = buildSnapshot();
        byte[] chartPng = chartService.generatePieChart(snapshot.getRevenueSegments());
        byte[] pdf = documentService.generatePdf(snapshot, chartPng, OutputLanguageEnum.EN);

        assertNotNull(pdf);
        assertTrue(pdf.length > 1000, "PDF should have reasonable size, got " + pdf.length);
        // PDF magic bytes: %PDF
        String header = new String(pdf, 0, 5);
        assertTrue(header.startsWith("%PDF"), "Should start with PDF header");
    }

    @Test
    void generatePdf_withNoLogos_usesTextFallback() throws IOException {
        CompanySnapshot snapshot = buildSnapshot();
        // Clear logo bytes to test text fallback
        snapshot.getCustomers().forEach(c -> c.setLogoBytes(null));
        byte[] chartPng = chartService.generatePieChart(snapshot.getRevenueSegments());

        byte[] pdf = documentService.generatePdf(snapshot, chartPng, OutputLanguageEnum.EN);

        assertNotNull(pdf);
        assertTrue(pdf.length > 1000);

        // Verify full company names appear as text in PDF
        try (PdfDocument pdfDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(pdf)))) {
            String text = PdfTextExtractor.getTextFromPage(pdfDoc.getPage(1));
            assertTrue(text.contains("Microsoft"),
                    "PDF should contain customer name 'Microsoft' when logo unavailable, got: " + text);
            assertTrue(text.contains("Dell"),
                    "PDF should contain customer name 'Dell' when logo unavailable, got: " + text);
        }
    }

    @Test
    void generatePdf_withNullChart_stillGenerates() {
        CompanySnapshot snapshot = buildSnapshot();
        byte[] pdf = documentService.generatePdf(snapshot, null, OutputLanguageEnum.EN);

        assertNotNull(pdf);
        assertTrue(pdf.length > 500);
    }

    // ============================= PPTX =============================

    @Test
    void generatePptx_returnsValidPptx() throws IOException {
        CompanySnapshot snapshot = buildSnapshot();
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] pptx = documentService.generatePptx(snapshot, chartPng, OutputLanguageEnum.EN);

        assertNotNull(pptx);
        assertTrue(pptx.length > 1000, "PPTX should have reasonable size, got " + pptx.length);

        // Verify it's a valid PPTX (ZIP-based OOXML)
        try (XMLSlideShow show = new XMLSlideShow(new ByteArrayInputStream(pptx))) {
            assertEquals(1, show.getSlides().size(), "Should have exactly 1 slide");
        }
    }

    @Test
    void generatePptx_withNoLogos_usesTextFallback() throws IOException {
        CompanySnapshot snapshot = buildSnapshot();
        snapshot.getCustomers().forEach(c -> c.setLogoBytes(null));
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] pptx = documentService.generatePptx(snapshot, chartPng, OutputLanguageEnum.EN);

        assertNotNull(pptx);
        try (XMLSlideShow show = new XMLSlideShow(new ByteArrayInputStream(pptx))) {
            assertEquals(1, show.getSlides().size());
        }
    }

    @Test
    void generatePptx_withNullChart_stillGenerates() throws IOException {
        CompanySnapshot snapshot = buildSnapshot();
        byte[] pptx = documentService.generatePptx(snapshot, null, OutputLanguageEnum.EN);

        assertNotNull(pptx);
        assertTrue(pptx.length > 500);
        try (XMLSlideShow show = new XMLSlideShow(new ByteArrayInputStream(pptx))) {
            assertEquals(1, show.getSlides().size());
        }
    }

    // ============================= DOCX =============================

    @Test
    void generateDocx_returnsValidDocx() throws IOException {
        CompanySnapshot snapshot = buildSnapshot();
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] docx = documentService.generateDocx(snapshot, chartPng, OutputLanguageEnum.EN);

        assertNotNull(docx);
        assertTrue(docx.length > 1000, "DOCX should have reasonable size, got " + docx.length);

        // Verify it's a valid DOCX (ZIP-based OOXML)
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docx))) {
            assertTrue(doc.getTables().size() >= 1, "Should have at least 1 table");
            // Verify chart image is present (relationship not lost by nested table)
            assertTrue(doc.getAllPictures().size() >= 1,
                    "DOCX should contain at least the chart image, got " + doc.getAllPictures().size());
        }
    }

    @Test
    void generateDocx_withNoLogos_usesTextFallback() throws IOException {
        CompanySnapshot snapshot = buildSnapshot();
        snapshot.getCustomers().forEach(c -> c.setLogoBytes(null));
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] docx = documentService.generateDocx(snapshot, chartPng, OutputLanguageEnum.EN);

        assertNotNull(docx);
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docx))) {
            assertTrue(doc.getTables().size() >= 1);
        }
    }

    @Test
    void generateDocx_withNullChart_stillGenerates() throws IOException {
        CompanySnapshot snapshot = buildSnapshot();
        byte[] docx = documentService.generateDocx(snapshot, null, OutputLanguageEnum.EN);

        assertNotNull(docx);
        assertTrue(docx.length > 500);
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docx))) {
            assertTrue(doc.getTables().size() >= 1);
        }
    }

    // ============================= CJK support =============================

    private CompanySnapshot buildChineseSnapshot() {
        CompanySnapshot s = new CompanySnapshot();
        s.setCompanyName("腾讯控股有限公司");
        s.setTicker("0700.HK");
        s.setEmployeeCount("108,000+");
        s.setFoundedYear(1998);
        s.setHeadquarters("深圳，中国");

        List<Customer> customers = new ArrayList<>();
        String[] names = {"华为", "中国平安", "京东", "美团", "阿里巴巴", "字节跳动"};
        for (String name : names) {
            Customer c = new Customer();
            c.setName(name);
            c.setDomain(name + ".com");
            LogoService logoService = new LogoService(new LogoClient("", "", 0));
            c.setLogoBytes(logoService.generatePlaceholder(name));
            customers.add(c);
        }
        s.setCustomers(customers);

        List<RevenueSegment> segs = new ArrayList<>();
        segs.add(seg("增值服务", 52.0));
        segs.add(seg("网络广告", 15.0));
        segs.add(seg("金融科技及企业服务", 32.0));
        segs.add(seg("其他", 1.0));
        s.setRevenueSegments(segs);

        return s;
    }

    @Test
    void generatePdf_chineseText_rendersCorrectly() throws IOException {
        CompanySnapshot snapshot = buildChineseSnapshot();
        byte[] chartPng = chartService.generatePieChartNoLegend(snapshot.getRevenueSegments());
        byte[] pdf = documentService.generatePdf(snapshot, chartPng, OutputLanguageEnum.ZH);

        assertNotNull(pdf);
        assertTrue(pdf.length > 1000);

        // Extract text from PDF and verify Chinese content is present
        try (PdfDocument pdfDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(pdf)))) {
            String text = PdfTextExtractor.getTextFromPage(pdfDoc.getPage(1));
            assertTrue(text.contains("深圳"), "PDF should contain headquarters '深圳' but got: " + text);
            assertTrue(text.contains("增值服务"), "PDF should contain segment name '增值服务' but got: " + text);
        }
    }
}
