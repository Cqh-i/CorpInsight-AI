package com.corpinsight.service;

import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.model.CompanySnapshot.Customer;
import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private static final DeviceRgb TITLE_COLOR = new DeviceRgb(0x1A, 0x56, 0xDB);
    private static final DeviceRgb TEXT_COLOR = new DeviceRgb(0x33, 0x33, 0x33);
    private static final DeviceRgb DIVIDER_COLOR = new DeviceRgb(0xCC, 0xCC, 0xCC);
    private static final float LOGO_CELL_SIZE = 48f;
    private static final float LOGO_IMG_SIZE = 32f;

    // Same palette as ChartService for legend color squares
    private static final DeviceRgb[] PALETTE = {
            new DeviceRgb(0x42, 0x85, 0xF4),
            new DeviceRgb(0xEA, 0x43, 0x35),
            new DeviceRgb(0xFB, 0xBC, 0x05),
            new DeviceRgb(0x34, 0xA8, 0x53),
            new DeviceRgb(0xFF, 0x69, 0x12),
            new DeviceRgb(0x9C, 0x27, 0xB0),
            new DeviceRgb(0x00, 0xBC, 0xD4),
            new DeviceRgb(0x79, 0x55, 0x48),
    };

    public byte[] generatePdf(CompanySnapshot snapshot, byte[] chartPng) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            pdfDoc.setDefaultPageSize(PageSize.A4.rotate());
            Document doc = new Document(pdfDoc, PageSize.A4.rotate(), false);
            float vMargin = 30;
            float hMargin = 50;
            doc.setMargins(vMargin, hMargin, vMargin, hMargin);

            PdfFont font = PdfFontFactory.createFont("Helvetica");
            PdfFont boldFont = PdfFontFactory.createFont("Helvetica-Bold");

            // A4 landscape: 842 x 595
            float availableHeight = PageSize.A4.rotate().getHeight() - vMargin * 2;

            // 2x2 grid table — true diagonal layout, height capped to page
            Table mainTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .useAllAvailableWidth()
                    .setHeight(availableHeight);

            // Row 1, Col 1: Employees + Customers (top-left)
            Cell topLeftCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.TOP);
            addEmployeesSection(topLeftCell, snapshot, font, boldFont);
            addCustomersSection(topLeftCell, snapshot.getCustomers(), font, boldFont);
            mainTable.addCell(topLeftCell);

            // Row 1, Col 2: EMPTY (top-right whitespace)
            mainTable.addCell(createNoBorderCell());

            // Row 2, Col 1: EMPTY (bottom-left whitespace)
            mainTable.addCell(createNoBorderCell());

            // Row 2, Col 2: Revenue Composition (bottom-right)
            Cell bottomRightCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.TOP);
            addRevenueSection(bottomRightCell, snapshot.getRevenueSegments(), chartPng, font, boldFont);
            mainTable.addCell(bottomRightCell);

            doc.add(mainTable);
            doc.close();

            byte[] result = baos.toByteArray();
            log.info("Generated PDF: {} bytes", result.length);
            return result;
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate PDF", e);
        }
    }

    private void addEmployeesSection(Cell container, CompanySnapshot snapshot,
                                     PdfFont font, PdfFont boldFont) {
        container.add(createSectionTitle("Employees & Location", boldFont));
        container.add(createDivider());

        container.add(new Paragraph()
                .add(new Text(snapshot.getEmployeeCount()).setFont(boldFont).setFontSize(18).setFontColor(TEXT_COLOR))
                .add(new Text("  total employees").setFont(font).setFontSize(10).setFontColor(TEXT_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(6));

        container.add(new Paragraph()
                .add(new Text("Founded in year ").setFont(font).setFontSize(11).setFontColor(TEXT_COLOR))
                .add(new Text(String.valueOf(snapshot.getFoundedYear())).setFont(boldFont).setFontSize(11).setFontColor(TEXT_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(2));

        container.add(new Paragraph()
                .add(new Text("Headquartered in ").setFont(font).setFontSize(11).setFontColor(TEXT_COLOR))
                .add(new Text(snapshot.getHeadquarters()).setFont(boldFont).setFontSize(11).setFontColor(TEXT_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(2).setMarginBottom(12));
    }

    private void addCustomersSection(Cell container, List<Customer> customers,
                                     PdfFont font, PdfFont boldFont) {
        container.add(createSectionTitle("Select Customers", boldFont));
        container.add(createDivider());

        int count = Math.min(customers.size(), 6);
        int cols = 3;
        Table logoGrid = new Table(UnitValue.createPercentArray(cols))
                .setWidth(UnitValue.createPercentValue(80))
                .setHorizontalAlignment(HorizontalAlignment.CENTER)
                .setMarginTop(6);

        for (int i = 0; i < count; i++) {
            Customer c = customers.get(i);
            Cell logoCell = createNoBorderCell()
                    .setHeight(LOGO_CELL_SIZE)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setVerticalAlignment(VerticalAlignment.MIDDLE);

            if (c.getLogoBytes() != null && c.getLogoBytes().length > 0) {
                try {
                    Image logoImg = new Image(ImageDataFactory.create(c.getLogoBytes()))
                            .setWidth(LOGO_IMG_SIZE)
                            .setHeight(LOGO_IMG_SIZE)
                            .setHorizontalAlignment(HorizontalAlignment.CENTER);
                    logoCell.add(logoImg);
                } catch (Exception e) {
                    log.warn("Failed to embed logo for {}, using text fallback", c.getName());
                    logoCell.add(new Paragraph(c.getName())
                            .setFont(font).setFontSize(10).setFontColor(TEXT_COLOR)
                            .setTextAlignment(TextAlignment.CENTER));
                }
            } else {
                logoCell.add(new Paragraph(c.getName())
                        .setFont(font).setFontSize(10).setFontColor(TEXT_COLOR)
                        .setTextAlignment(TextAlignment.CENTER));
            }
            logoGrid.addCell(logoCell);
        }

        // Pad remaining cells to complete the row
        int remaining = (cols - (count % cols)) % cols;
        for (int i = 0; i < remaining; i++) {
            logoGrid.addCell(createNoBorderCell().setHeight(LOGO_CELL_SIZE));
        }

        container.add(logoGrid);
    }

    private void addRevenueSection(Cell container, List<RevenueSegment> segments,
                                   byte[] chartPng, PdfFont font, PdfFont boldFont) {
        container.add(createSectionTitle("Revenue Composition", boldFont)
                .setTextAlignment(TextAlignment.CENTER));
        container.add(createDivider());

        if (chartPng != null && chartPng.length > 0) {
            // 2-column sub-table: left = pie chart, right = legend items
            Table chartTable = new Table(UnitValue.createPercentArray(new float[]{55, 45}))
                    .useAllAvailableWidth()
                    .setMarginTop(8);

            // Left: pie chart image
            Cell chartCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.MIDDLE);
            Image chart = new Image(ImageDataFactory.create(chartPng))
                    .setMaxWidth(180)
                    .setMaxHeight(180)
                    .setHorizontalAlignment(HorizontalAlignment.CENTER);
            chartCell.add(chart);
            chartTable.addCell(chartCell);

            // Right: legend text items
            Cell legendCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.MIDDLE)
                    .setPaddingLeft(8);

            for (int i = 0; i < segments.size(); i++) {
                RevenueSegment seg = segments.get(i);
                DeviceRgb color = PALETTE[i % PALETTE.length];

                Paragraph legendItem = new Paragraph();
                // Colored square using a small cell with background — use unicode block char
                legendItem.add(new Text("\u25A0 ").setFontColor(color).setFontSize(10));
                legendItem.add(new Text(seg.getName() + ": ").setFont(font).setFontSize(9).setFontColor(TEXT_COLOR));
                legendItem.add(new Text(String.format("%.1f%%", seg.getPercentage()))
                        .setFont(boldFont).setFontSize(9).setFontColor(TEXT_COLOR));
                legendItem.setMarginBottom(3);
                legendItem.setMultipliedLeading(1.2f);
                legendCell.add(legendItem);
            }
            chartTable.addCell(legendCell);

            container.add(chartTable);
        }
    }

    private Paragraph createSectionTitle(String title, PdfFont boldFont) {
        return new Paragraph(title)
                .setFont(boldFont)
                .setFontSize(14)
                .setFontColor(TITLE_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(2);
    }

    private Paragraph createDivider() {
        return new Paragraph("")
                .setBorderBottom(new SolidBorder(DIVIDER_COLOR, 1))
                .setMarginBottom(4)
                .setWidth(UnitValue.createPercentValue(80))
                .setHorizontalAlignment(HorizontalAlignment.CENTER);
    }

    private Cell createNoBorderCell() {
        return new Cell().setBorder(Border.NO_BORDER).setPadding(2);
    }
}
