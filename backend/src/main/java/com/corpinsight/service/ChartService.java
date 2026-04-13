package com.corpinsight.service;

import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.data.general.DefaultPieDataset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.List;

@Service
public class ChartService {

    private static final Logger log = LoggerFactory.getLogger(ChartService.class);
    private static final int DEFAULT_WIDTH = 600;
    private static final int DEFAULT_HEIGHT = 450;

    private static final Color[] PALETTE = {
            new Color(0x42, 0x85, 0xF4),  // Blue
            new Color(0xEA, 0x43, 0x35),  // Red
            new Color(0xFB, 0xBC, 0x05),  // Yellow
            new Color(0x34, 0xA8, 0x53),  // Green
            new Color(0xFF, 0x69, 0x12),  // Orange
            new Color(0x9C, 0x27, 0xB0),  // Purple
            new Color(0x00, 0xBC, 0xD4),  // Cyan
            new Color(0x79, 0x55, 0x48),  // Brown
    };

    // CJK-capable font family names to try in order
    private static final String[] CJK_FONT_FAMILIES = {
            "Microsoft YaHei UI", "Microsoft YaHei", "SimHei", "SimSun",
            "Noto Sans SC", "Noto Sans CJK SC", "PingFang SC", "WenQuanYi Micro Hei"
    };
    private final String chartFontName;

    public ChartService() {
        this.chartFontName = detectCjkFont();
        log.info("Chart font: {}", chartFontName);
    }

    private String detectCjkFont() {
        var availableFonts = java.util.Set.of(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String name : CJK_FONT_FAMILIES) {
            if (availableFonts.contains(name)) {
                return name;
            }
        }
        return Font.SANS_SERIF;
    }

    public byte[] generatePieChart(List<RevenueSegment> segments) {
        return generatePieChart(segments, DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    public byte[] generatePieChart(List<RevenueSegment> segments, int width, int height) {
        return doGeneratePieChart(segments, width, height, true);
    }

    public byte[] generatePieChartNoLegend(List<RevenueSegment> segments) {
        return generatePieChartNoLegend(segments, 360, 360);
    }

    public byte[] generatePieChartNoLegend(List<RevenueSegment> segments, int width, int height) {
        return doGeneratePieChart(segments, width, height, false);
    }

    private byte[] doGeneratePieChart(List<RevenueSegment> segments, int width,
                                      int height, boolean showLegend) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        for (RevenueSegment seg : segments) {
            dataset.setValue(seg.getName(), seg.getPercentage());
        }

        JFreeChart chart = ChartFactory.createPieChart(
                null,    // no title (will be added in document layout)
                dataset,
                showLegend,
                true,    // tooltips
                false    // urls
        );

        chart.setBackgroundPaint(Color.WHITE);

        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);

        // Apply color palette
        for (int i = 0; i < segments.size(); i++) {
            plot.setSectionPaint(segments.get(i).getName(), PALETTE[i % PALETTE.length]);
        }

        // Pie label: integer percentage only (e.g. "46%")
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator(
                "{2}", new DecimalFormat("0"), new DecimalFormat("0%")));
        plot.setLabelFont(new Font(chartFontName, Font.PLAIN, 12));
        plot.setLabelBackgroundPaint(new Color(255, 255, 255, 200));

        if (showLegend && chart.getLegend() != null) {
            // Legend: "Name: 45.7%" with one decimal
            plot.setLegendLabelGenerator(new StandardPieSectionLabelGenerator(
                    "{0}: {2}", new DecimalFormat("0"), new DecimalFormat("0.0%")));
            chart.getLegend().setItemFont(new Font(chartFontName, Font.PLAIN, 12));
        }

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, width, height);
            byte[] result = baos.toByteArray();
            log.info("Generated pie chart PNG: {} bytes ({}x{})", result.length, width, height);
            return result;
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate pie chart PNG", e);
        }
    }

    public Color[] getPalette() {
        return PALETTE.clone();
    }
}
