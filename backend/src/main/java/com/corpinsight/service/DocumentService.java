package com.corpinsight.service;

import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.model.CompanySnapshot.Customer;
import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private static final DeviceRgb TITLE_COLOR = new DeviceRgb(0x33, 0x33, 0x33);
    private static final DeviceRgb TEXT_COLOR = new DeviceRgb(0x55, 0x55, 0x55);
    private static final DeviceRgb DIVIDER_COLOR = new DeviceRgb(0x42, 0x85, 0xF4);
    private static final float LOGO_CELL_SIZE = 80f;
    private static final float LOGO_IMG_SIZE = 48f;

    public byte[] generatePdf(CompanySnapshot snapshot, byte[] chartPng) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            pdfDoc.setDefaultPageSize(PageSize.A4.rotate());
            Document doc = new Document(pdfDoc, PageSize.A4.rotate(), false);
            doc.setMargins(30, 40, 30, 40);

            PdfFont font = PdfFontFactory.createFont("Helvetica");
            PdfFont boldFont = PdfFontFactory.createFont("Helvetica-Bold");

            // Main 2-column table
            Table mainTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .useAllAvailableWidth();

            // LEFT column: Employees + Customers (top-left)
            Cell leftCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.TOP);
            addEmployeesSection(leftCell, snapshot, font, boldFont);
            addCustomersSection(leftCell, snapshot.getCustomers(), font, boldFont);
            mainTable.addCell(leftCell);

            // RIGHT column: Revenue Composition (bottom-right)
            Cell rightCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.BOTTOM);
            addRevenueSection(rightCell, snapshot.getRevenueSegments(), chartPng, font, boldFont);
            mainTable.addCell(rightCell);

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
                .add(new Text(snapshot.getEmployeeCount()).setFont(boldFont).setFontSize(22).setFontColor(TITLE_COLOR))
                .add(new Text("  total employees").setFont(font).setFontSize(12).setFontColor(TEXT_COLOR))
                .setMarginTop(8));

        container.add(new Paragraph()
                .add(new Text("Founded in year ").setFont(font).setFontSize(12).setFontColor(TEXT_COLOR))
                .add(new Text(String.valueOf(snapshot.getFoundedYear())).setFont(boldFont).setFontSize(12).setFontColor(TITLE_COLOR))
                .setMarginTop(4));

        container.add(new Paragraph()
                .add(new Text("Headquartered in ").setFont(font).setFontSize(12).setFontColor(TEXT_COLOR))
                .add(new Text(snapshot.getHeadquarters()).setFont(boldFont).setFontSize(12).setFontColor(TITLE_COLOR))
                .setMarginTop(4).setMarginBottom(16));
    }

    private void addCustomersSection(Cell container, List<Customer> customers,
                                     PdfFont font, PdfFont boldFont) {
        container.add(createSectionTitle("Select Customers", boldFont));
        container.add(createDivider());

        int count = Math.min(customers.size(), 6);
        int cols = 3;
        Table logoGrid = new Table(UnitValue.createPercentArray(cols))
                .setWidth(UnitValue.createPercentValue(90))
                .setMarginTop(8);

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
                            .setFont(font).setFontSize(9).setFontColor(TEXT_COLOR));
                }
            } else {
                logoCell.add(new Paragraph(c.getName())
                        .setFont(font).setFontSize(9).setFontColor(TEXT_COLOR));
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
        // Top padding to push content to bottom-right
        container.add(new Paragraph("\u00a0").setFontSize(60).setMarginBottom(0));

        container.add(createSectionTitle("Revenue Composition", boldFont)
                .setTextAlignment(TextAlignment.LEFT));
        container.add(createDivider());

        if (chartPng != null && chartPng.length > 0) {
            Image chart = new Image(ImageDataFactory.create(chartPng))
                    .setWidth(UnitValue.createPercentValue(95))
                    .setHorizontalAlignment(HorizontalAlignment.CENTER)
                    .setMarginTop(8);
            container.add(chart);
        }
    }

    private Paragraph createSectionTitle(String title, PdfFont boldFont) {
        return new Paragraph(title)
                .setFont(boldFont)
                .setFontSize(14)
                .setFontColor(TITLE_COLOR)
                .setMarginBottom(2);
    }

    private Paragraph createDivider() {
        // A colored line as section divider
        return new Paragraph("━━━━━━━━━━━━━━━━━━━━")
                .setFontSize(6)
                .setFontColor(DIVIDER_COLOR)
                .setMarginBottom(4);
    }

    private Cell createNoBorderCell() {
        return new Cell().setBorder(Border.NO_BORDER).setPadding(4);
    }
}
