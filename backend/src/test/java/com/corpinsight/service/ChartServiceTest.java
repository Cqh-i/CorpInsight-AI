package com.corpinsight.service;

import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChartServiceTest {

    private final ChartService chartService = new ChartService();

    private List<RevenueSegment> buildSampleSegments() {
        List<RevenueSegment> segments = new ArrayList<>();
        segments.add(createSegment("Client Computing", 52.0));
        segments.add(createSegment("Data Center & AI", 26.0));
        segments.add(createSegment("Network & Edge", 12.0));
        segments.add(createSegment("Mobileye", 4.0));
        segments.add(createSegment("Foundry Services", 3.0));
        segments.add(createSegment("Other", 3.0));
        return segments;
    }

    private RevenueSegment createSegment(String name, double percentage) {
        RevenueSegment seg = new RevenueSegment();
        seg.setName(name);
        seg.setPercentage(percentage);
        return seg;
    }

    @Test
    void generatePieChart_returnsNonEmptyPng() {
        byte[] png = chartService.generatePieChart(buildSampleSegments());

        assertNotNull(png);
        assertTrue(png.length > 1000, "PNG should have reasonable size, got " + png.length);
    }

    @Test
    void generatePieChart_isValidPngImage() throws Exception {
        byte[] png = chartService.generatePieChart(buildSampleSegments());

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(image, "Should be a valid PNG image");
        assertEquals(600, image.getWidth());
        assertEquals(450, image.getHeight());
    }

    @Test
    void generatePieChart_customSize() throws Exception {
        byte[] png = chartService.generatePieChart(buildSampleSegments(), 800, 600);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(image);
        assertEquals(800, image.getWidth());
        assertEquals(600, image.getHeight());
    }

    @Test
    void generatePieChart_singleSegment() {
        List<RevenueSegment> segments = new ArrayList<>();
        segments.add(createSegment("Everything", 100.0));

        byte[] png = chartService.generatePieChart(segments);

        assertNotNull(png);
        assertTrue(png.length > 500);
    }

    @Test
    void generatePieChart_manySegments() {
        List<RevenueSegment> segments = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            segments.add(createSegment("Segment " + (i + 1), 12.5));
        }

        byte[] png = chartService.generatePieChart(segments);

        assertNotNull(png);
        assertTrue(png.length > 1000);
    }
}
