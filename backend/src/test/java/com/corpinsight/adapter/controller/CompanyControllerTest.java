package com.corpinsight.adapter.controller;

import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.model.CompanySnapshot.Customer;
import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import com.corpinsight.service.AIService;
import com.corpinsight.service.AIServiceException;
import com.corpinsight.service.ChartService;
import com.corpinsight.service.DocumentService;
import com.corpinsight.service.LogoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CompanyController.class)
class CompanyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AIService aiService;

    @MockitoBean
    private LogoService logoService;

    @MockitoBean
    private ChartService chartService;

    @MockitoBean
    private DocumentService documentService;

    private CompanySnapshot mockSnapshot;

    @BeforeEach
    void setUp() {
        mockSnapshot = new CompanySnapshot();
        mockSnapshot.setCompanyName("Intel Corporation");
        mockSnapshot.setTicker("INTC");
        mockSnapshot.setEmployeeCount("124,800");
        mockSnapshot.setFoundedYear(1968);
        mockSnapshot.setHeadquarters("Santa Clara, California");

        List<Customer> customers = new ArrayList<>();
        Customer c = new Customer();
        c.setName("Microsoft");
        c.setDomain("microsoft.com");
        customers.add(c);
        mockSnapshot.setCustomers(customers);

        List<RevenueSegment> segs = new ArrayList<>();
        RevenueSegment seg = new RevenueSegment();
        seg.setName("Client Computing");
        seg.setPercentage(52.0);
        segs.add(seg);
        mockSnapshot.setRevenueSegments(segs);
    }

    @Test
    void generate_pdf_returns200WithFile() throws Exception {
        when(aiService.fetchCompanyData(anyString(), anyString())).thenReturn(mockSnapshot);
        when(chartService.generatePieChartNoLegend(any())).thenReturn(new byte[]{1, 2, 3});
        when(documentService.generatePdf(any(), any())).thenReturn(new byte[]{0x25, 0x50, 0x44, 0x46});

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Intel\",\"format\":\"pdf\",\"language\":\"en\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"INTC_CompanySnapshot.pdf\""))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void generate_docx_returns200WithFile() throws Exception {
        when(aiService.fetchCompanyData(anyString(), anyString())).thenReturn(mockSnapshot);
        when(chartService.generatePieChartNoLegend(any())).thenReturn(new byte[]{1});
        when(documentService.generateDocx(any(), any())).thenReturn(new byte[]{0x50, 0x4B});

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Intel\",\"format\":\"docx\",\"language\":\"en\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"INTC_CompanySnapshot.docx\""))
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
    }

    @Test
    void generate_pptx_returns200WithFile() throws Exception {
        when(aiService.fetchCompanyData(anyString(), anyString())).thenReturn(mockSnapshot);
        when(chartService.generatePieChartNoLegend(any())).thenReturn(new byte[]{1});
        when(documentService.generatePptx(any(), any())).thenReturn(new byte[]{0x50, 0x4B});

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Intel\",\"format\":\"pptx\",\"language\":\"en\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"INTC_CompanySnapshot.pptx\""))
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.presentationml.presentation"));
    }

    @Test
    void generate_emptyCompany_returns400() throws Exception {
        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"\",\"format\":\"pdf\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("100001"))
                .andExpect(jsonPath("$.message").value("company is required"));
    }

    @Test
    void generate_nullCompany_returns400() throws Exception {
        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"pdf\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("100001"))
                .andExpect(jsonPath("$.message").value("company is required"));
    }

    @Test
    void generate_invalidFormat_returns400() throws Exception {
        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Intel\",\"format\":\"txt\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("100002"))
                .andExpect(jsonPath("$.message").value("Invalid format: txt. Must be one of: pdf, docx, pptx"));
    }

    @Test
    void generate_aiServiceFailure_returns500() throws Exception {
        when(aiService.fetchCompanyData(anyString(), anyString()))
                .thenThrow(new AIServiceException("DeepSeek API timeout"));

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Intel\",\"format\":\"pdf\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("200001"))
                .andExpect(jsonPath("$.message").value("DeepSeek API timeout"));
    }

    @Test
    void generate_defaultFormatIsPdf() throws Exception {
        when(aiService.fetchCompanyData(anyString(), anyString())).thenReturn(mockSnapshot);
        when(chartService.generatePieChartNoLegend(any())).thenReturn(new byte[]{1});
        when(documentService.generatePdf(any(), any())).thenReturn(new byte[]{0x25, 0x50});

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Intel\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }
}
