package com.corpinsight.service;

import com.corpinsight.common.enums.OutputLanguageEnum;
import com.corpinsight.model.CompanySnapshot;
import com.corpinsight.model.CompanySnapshot.Customer;
import com.corpinsight.model.CompanySnapshot.RevenueSegment;
import com.corpinsight.model.DocumentLabels;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.PdfFontFactory.EmbeddingStrategy;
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
import org.apache.poi.sl.usermodel.PictureData;
import org.apache.poi.sl.usermodel.TextParagraph;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFPictureData;
import org.apache.poi.xslf.usermodel.XSLFPictureShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextBox;
import org.apache.poi.xslf.usermodel.XSLFTextParagraph;
import org.apache.poi.xslf.usermodel.XSLFTextRun;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTBorder;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPBdr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblBorders;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblWidth;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STBorder;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STPageOrientation;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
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

    // System CJK font paths to try in order of preference
    private static final String[] CJK_FONT_PATHS = {
            "C:/Windows/Fonts/msyh.ttc,0",      // Microsoft YaHei Regular
            "C:/Windows/Fonts/simsun.ttc,0",     // SimSun
            "C:/Windows/Fonts/simhei.ttf",       // SimHei
            "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc,0",
            "/System/Library/Fonts/PingFang.ttc,0",
    };
    private static final String[] CJK_BOLD_FONT_PATHS = {
            "C:/Windows/Fonts/msyhbd.ttc,0",     // Microsoft YaHei Bold
            "C:/Windows/Fonts/simsun.ttc,0",     // SimSun (no bold variant)
            "C:/Windows/Fonts/simhei.ttf",       // SimHei
            "/usr/share/fonts/truetype/noto/NotoSansCJK-Bold.ttc,0",
            "/System/Library/Fonts/PingFang.ttc,0",
    };

    // Resolved font path / fallback name, detected once at construction
    private final String resolvedFontPath;
    private final String resolvedBoldFontPath;

    public DocumentService() {
        this.resolvedFontPath = detectFontPath(CJK_FONT_PATHS, "Helvetica");
        this.resolvedBoldFontPath = detectFontPath(CJK_BOLD_FONT_PATHS, "Helvetica-Bold");
    }

    public byte[] generatePdf(CompanySnapshot snapshot, byte[] chartPng, OutputLanguageEnum language) {
        DocumentLabels labels = DocumentLabels.of(language);
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            pdfDoc.setDefaultPageSize(PageSize.A4.rotate());
            Document doc = new Document(pdfDoc, PageSize.A4.rotate(), false);
            float vMargin = 30;
            float hMargin = 50;
            doc.setMargins(vMargin, hMargin, vMargin, hMargin);

            PdfFont font = PdfFontFactory.createFont(resolvedFontPath,
                    PdfEncodings.IDENTITY_H, EmbeddingStrategy.PREFER_EMBEDDED);
            PdfFont boldFont = PdfFontFactory.createFont(resolvedBoldFontPath,
                    PdfEncodings.IDENTITY_H, EmbeddingStrategy.PREFER_EMBEDDED);

            // A4 landscape: 842 x 595
            float availableHeight = PageSize.A4.rotate().getHeight() - vMargin * 2;

            // 2x2 grid table — true diagonal layout, height capped to page
            Table mainTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .useAllAvailableWidth()
                    .setHeight(availableHeight);

            // Row 1, Col 1: Employees + Customers (top-left)
            Cell topLeftCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.TOP);
            addEmployeesSection(topLeftCell, snapshot, font, boldFont, labels);
            addCustomersSection(topLeftCell, snapshot.getCustomers(), font, boldFont, labels);
            mainTable.addCell(topLeftCell);

            // Row 1, Col 2: EMPTY (top-right whitespace)
            mainTable.addCell(createNoBorderCell());

            // Row 2, Col 1: EMPTY (bottom-left whitespace)
            mainTable.addCell(createNoBorderCell());

            // Row 2, Col 2: Revenue Composition (bottom-right)
            Cell bottomRightCell = createNoBorderCell()
                    .setVerticalAlignment(VerticalAlignment.TOP);
            addRevenueSection(bottomRightCell, snapshot.getRevenueSegments(), chartPng, font, boldFont, labels);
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
                                     PdfFont font, PdfFont boldFont, DocumentLabels labels) {
        container.add(createSectionTitle(labels.employeesAndLocation(), boldFont));
        container.add(createDivider());

        container.add(new Paragraph()
                .add(new Text(snapshot.getEmployeeCount()).setFont(boldFont).setFontSize(18).setFontColor(TEXT_COLOR))
                .add(new Text(labels.totalEmployees()).setFont(font).setFontSize(10).setFontColor(TEXT_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(6));

        container.add(new Paragraph()
                .add(new Text(labels.foundedInYear()).setFont(font).setFontSize(11).setFontColor(TEXT_COLOR))
                .add(new Text(String.valueOf(snapshot.getFoundedYear())).setFont(boldFont).setFontSize(11).setFontColor(TEXT_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(2));

        container.add(new Paragraph()
                .add(new Text(labels.headquarteredIn()).setFont(font).setFontSize(11).setFontColor(TEXT_COLOR))
                .add(new Text(snapshot.getHeadquarters()).setFont(boldFont).setFontSize(11).setFontColor(TEXT_COLOR))
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(2).setMarginBottom(12));
    }

    private void addCustomersSection(Cell container, List<Customer> customers,
                                     PdfFont font, PdfFont boldFont, DocumentLabels labels) {
        container.add(createSectionTitle(labels.selectCustomers(), boldFont));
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
                                   byte[] chartPng, PdfFont font, PdfFont boldFont, DocumentLabels labels) {
        container.add(createSectionTitle(labels.revenueComposition(), boldFont)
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

    // AWT palette for PPTX legend
    private static final Color[] AWT_PALETTE = {
            new Color(0x42, 0x85, 0xF4), new Color(0xEA, 0x43, 0x35),
            new Color(0xFB, 0xBC, 0x05), new Color(0x34, 0xA8, 0x53),
            new Color(0xFF, 0x69, 0x12), new Color(0x9C, 0x27, 0xB0),
            new Color(0x00, 0xBC, 0xD4), new Color(0x79, 0x55, 0x48),
    };
    private static final Color AWT_TITLE = new Color(0x1A, 0x56, 0xDB);
    private static final Color AWT_TEXT = new Color(0x33, 0x33, 0x33);
    private static final Color AWT_DIVIDER = new Color(0xCC, 0xCC, 0xCC);

    // Slide dimensions in EMU (1 inch = 914400 EMU)
    private static final int EMU = 914400;
    private static final int SLIDE_W = (int) (13.333 * EMU);
    private static final int SLIDE_H = (int) (7.5 * EMU);

    // ============================= PPTX =============================

    public byte[] generatePptx(CompanySnapshot snapshot, byte[] chartPng, OutputLanguageEnum language) {
        DocumentLabels labels = DocumentLabels.of(language);
        try (XMLSlideShow pptx = new XMLSlideShow();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            pptx.setPageSize(new Dimension(SLIDE_W / EMU * 72, SLIDE_H / EMU * 72));

            XSLFSlide slide = pptx.createSlide();

            // --- Top-left quadrant: Employees & Location + Select Customers ---
            double leftW = 5.8;  // inches
            double margin = 0.6;

            // Section title: Employees & Location
            double y = 0.4;
            addPptxSectionTitle(slide, labels.employeesAndLocation(), margin, y, leftW);
            y += 0.55;

            // Employee count
            XSLFTextBox empBox = slide.createTextBox();
            empBox.setAnchor(new Rectangle2D.Double(margin * 72, y * 72, leftW * 72, 0.4 * 72));
            XSLFTextParagraph empPara = empBox.addNewTextParagraph();
            empPara.setTextAlign(TextParagraph.TextAlign.CENTER);
            XSLFTextRun empCount = empPara.addNewTextRun();
            empCount.setText(snapshot.getEmployeeCount());
            empCount.setFontSize(20.0);
            empCount.setBold(true);
            empCount.setFontColor(AWT_TEXT);
            XSLFTextRun empLabel = empPara.addNewTextRun();
            empLabel.setText(labels.totalEmployees());
            empLabel.setFontSize(11.0);
            empLabel.setFontColor(AWT_TEXT);
            y += 0.45;

            // Founded year
            XSLFTextBox foundedBox = slide.createTextBox();
            foundedBox.setAnchor(new Rectangle2D.Double(margin * 72, y * 72, leftW * 72, 0.3 * 72));
            XSLFTextParagraph foundedPara = foundedBox.addNewTextParagraph();
            foundedPara.setTextAlign(TextParagraph.TextAlign.CENTER);
            XSLFTextRun foundedPre = foundedPara.addNewTextRun();
            foundedPre.setText(labels.foundedInYear());
            foundedPre.setFontSize(11.0);
            foundedPre.setFontColor(AWT_TEXT);
            XSLFTextRun foundedVal = foundedPara.addNewTextRun();
            foundedVal.setText(String.valueOf(snapshot.getFoundedYear()));
            foundedVal.setFontSize(11.0);
            foundedVal.setBold(true);
            foundedVal.setFontColor(AWT_TEXT);
            y += 0.3;

            // Headquarters
            XSLFTextBox hqBox = slide.createTextBox();
            hqBox.setAnchor(new Rectangle2D.Double(margin * 72, y * 72, leftW * 72, 0.3 * 72));
            XSLFTextParagraph hqPara = hqBox.addNewTextParagraph();
            hqPara.setTextAlign(TextParagraph.TextAlign.CENTER);
            XSLFTextRun hqPre = hqPara.addNewTextRun();
            hqPre.setText(labels.headquarteredIn());
            hqPre.setFontSize(11.0);
            hqPre.setFontColor(AWT_TEXT);
            XSLFTextRun hqVal = hqPara.addNewTextRun();
            hqVal.setText(snapshot.getHeadquarters());
            hqVal.setFontSize(11.0);
            hqVal.setBold(true);
            hqVal.setFontColor(AWT_TEXT);
            y += 0.55;

            // Section title: Select Customers
            addPptxSectionTitle(slide, labels.selectCustomers(), margin, y, leftW);
            y += 0.55;

            // Customer logos in 3-column grid
            addPptxCustomerLogos(pptx, slide, snapshot.getCustomers(), margin, y, leftW);

            // --- Bottom-right quadrant: Revenue Composition ---
            double rightX = 7.0;
            double rightW = 5.8;
            double rightY = 3.8;

            addPptxSectionTitle(slide, labels.revenueComposition(), rightX, rightY, rightW);
            rightY += 0.55;

            // Pie chart + legend side by side
            if (chartPng != null && chartPng.length > 0) {
                double chartSize = 2.6; // inches
                XSLFPictureData picData = pptx.addPicture(chartPng, PictureData.PictureType.PNG);
                XSLFPictureShape pic = slide.createPicture(picData);
                pic.setAnchor(new Rectangle2D.Double(rightX * 72, rightY * 72,
                        chartSize * 72, chartSize * 72));

                // Legend to the right of chart
                double legendX = rightX + chartSize + 0.3;
                double legendW = rightW - chartSize - 0.3;
                addPptxLegend(slide, snapshot.getRevenueSegments(), legendX, rightY + 0.2, legendW);
            }

            pptx.write(baos);
            byte[] result = baos.toByteArray();
            log.info("Generated PPTX: {} bytes", result.length);
            return result;
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate PPTX", e);
        }
    }

    private void addPptxSectionTitle(XSLFSlide slide, String title,
                                     double x, double y, double w) {
        XSLFTextBox box = slide.createTextBox();
        box.setAnchor(new Rectangle2D.Double(x * 72, y * 72, w * 72, 0.35 * 72));
        box.setBottomInset(0);
        XSLFTextParagraph para = box.addNewTextParagraph();
        para.setTextAlign(TextParagraph.TextAlign.CENTER);
        XSLFTextRun run = para.addNewTextRun();
        run.setText(title);
        run.setFontSize(14.0);
        run.setBold(true);
        run.setFontColor(AWT_TITLE);

        // Divider line below title
        XSLFTextBox divider = slide.createTextBox();
        double divY = y + 0.45;
        double pad = w * 0.1;
        divider.setAnchor(new Rectangle2D.Double((x + pad) * 72, divY * 72, (w - 2 * pad) * 72, 0.02 * 72));
        divider.setFillColor(AWT_DIVIDER);
    }

    private void addPptxCustomerLogos(XMLSlideShow pptx, XSLFSlide slide,
                                      List<Customer> customers,
                                      double startX, double startY, double areaW) {
        int count = Math.min(customers.size(), 6);
        int cols = 3;
        double logoSize = 0.55; // inches per logo
        double cellW = areaW / cols;
        double cellH = 0.75;

        for (int i = 0; i < count; i++) {
            int col = i % cols;
            int row = i / cols;
            double cx = startX + col * cellW + (cellW - logoSize) / 2;
            double cy = startY + row * cellH + (cellH - logoSize) / 2;

            Customer c = customers.get(i);
            if (c.getLogoBytes() != null && c.getLogoBytes().length > 0) {
                try {
                    XSLFPictureData picData = pptx.addPicture(c.getLogoBytes(), PictureData.PictureType.PNG);
                    XSLFPictureShape pic = slide.createPicture(picData);
                    pic.setAnchor(new Rectangle2D.Double(cx * 72, cy * 72,
                            logoSize * 72, logoSize * 72));
                    continue;
                } catch (Exception e) {
                    log.warn("Failed to embed PPTX logo for {}, using text", c.getName());
                }
            }
            // Text fallback
            XSLFTextBox fallback = slide.createTextBox();
            fallback.setAnchor(new Rectangle2D.Double(
                    (startX + col * cellW) * 72, cy * 72, cellW * 72, logoSize * 72));
            XSLFTextParagraph p = fallback.addNewTextParagraph();
            p.setTextAlign(TextParagraph.TextAlign.CENTER);
            XSLFTextRun r = p.addNewTextRun();
            r.setText(c.getName());
            r.setFontSize(10.0);
            r.setFontColor(AWT_TEXT);
        }
    }

    private void addPptxLegend(XSLFSlide slide, List<RevenueSegment> segments,
                               double x, double y, double w) {
        XSLFTextBox box = slide.createTextBox();
        box.setAnchor(new Rectangle2D.Double(x * 72, y * 72, w * 72, 2.5 * 72));

        for (int i = 0; i < segments.size(); i++) {
            RevenueSegment seg = segments.get(i);
            XSLFTextParagraph para = box.addNewTextParagraph();
            para.setSpaceBefore(2.0);
            para.setSpaceAfter(2.0);

            // Colored square
            XSLFTextRun square = para.addNewTextRun();
            square.setText("\u25A0 ");
            square.setFontSize(10.0);
            square.setFontColor(AWT_PALETTE[i % AWT_PALETTE.length]);

            // Segment name
            XSLFTextRun name = para.addNewTextRun();
            name.setText(seg.getName() + ": ");
            name.setFontSize(9.0);
            name.setFontColor(AWT_TEXT);

            // Percentage
            XSLFTextRun pct = para.addNewTextRun();
            pct.setText(String.format("%.1f%%", seg.getPercentage()));
            pct.setFontSize(9.0);
            pct.setBold(true);
            pct.setFontColor(AWT_TEXT);
        }
    }

    // ============================= DOCX =============================

    private static final int POI_PICTURE_TYPE_PNG = 6;

    public byte[] generateDocx(CompanySnapshot snapshot, byte[] chartPng, OutputLanguageEnum language) {
        DocumentLabels labels = DocumentLabels.of(language);
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            // Landscape A4 page setup
            CTSectPr sectPr = doc.getDocument().getBody().addNewSectPr();
            CTPageSz pgSz = sectPr.addNewPgSz();
            pgSz.setW(BigInteger.valueOf(16838));
            pgSz.setH(BigInteger.valueOf(11906));
            pgSz.setOrient(STPageOrientation.LANDSCAPE);

            CTPageMar pgMar = sectPr.addNewPgMar();
            pgMar.setTop(BigInteger.valueOf(720));
            pgMar.setBottom(BigInteger.valueOf(720));
            pgMar.setLeft(BigInteger.valueOf(1080));
            pgMar.setRight(BigInteger.valueOf(1080));

            // Remove default empty paragraph before table
            if (!doc.getParagraphs().isEmpty()) {
                doc.removeBodyElement(0);
            }

            // 2×2 table for diagonal layout
            XWPFTable table = doc.createTable(2, 2);
            removeDocxTableBorders(table);
            setDocxColumnWidths(table, 7339);

            // Fix row heights — leave ~20 twips for the mandatory trailing paragraph
            // Available height = (11906 - 720*2) twips = 10466; table = 10446; each row = 5223
            for (XWPFTableRow row : table.getRows()) {
                row.setHeight(5223);
                row.getCtRow().getTrPr().getTrHeightArray(0).setHRule(
                        org.openxmlformats.schemas.wordprocessingml.x2006.main.STHeightRule.EXACT);
            }

            // Top-left: Employees & Location + Select Customers
            XWPFTableCell topLeft = table.getRow(0).getCell(0);
            addDocxEmployeesSection(topLeft, snapshot, labels);
            addDocxCustomersSection(topLeft, snapshot.getCustomers(), labels);

            // Top-right and Bottom-left: empty (default paragraph)

            // Bottom-right: Revenue Composition
            XWPFTableCell bottomRight = table.getRow(1).getCell(1);
            addDocxRevenueSection(bottomRight, snapshot.getRevenueSegments(), chartPng, labels);

            // Minimize the mandatory trailing paragraph to prevent a blank second page
            XWPFParagraph trailing = doc.createParagraph();
            trailing.setSpacingBefore(0);
            trailing.setSpacingAfter(0);
            CTPPr trailingPPr = trailing.getCTP().addNewPPr();
            trailingPPr.addNewSpacing().setLine(BigInteger.valueOf(1));
            trailingPPr.addNewRPr().addNewSz().setVal(BigInteger.valueOf(2));

            doc.write(baos);
            byte[] result = baos.toByteArray();
            log.info("Generated DOCX: {} bytes", result.length);
            return result;
        } catch (IOException | InvalidFormatException e) {
            throw new RuntimeException("Failed to generate DOCX", e);
        }
    }

    private void addDocxEmployeesSection(XWPFTableCell cell, CompanySnapshot snapshot, DocumentLabels labels) {
        styleDocxSectionTitle(cell.getParagraphs().get(0), labels.employeesAndLocation());
        addDocxDivider(cell);

        XWPFParagraph empPara = cell.addParagraph();
        empPara.setAlignment(ParagraphAlignment.CENTER);
        empPara.setSpacingBefore(120);
        empPara.setSpacingAfter(40);
        XWPFRun empCount = empPara.createRun();
        empCount.setText(snapshot.getEmployeeCount());
        empCount.setBold(true);
        empCount.setFontSize(18);
        empCount.setColor("333333");
        XWPFRun empLabel = empPara.createRun();
        empLabel.setText(labels.totalEmployees());
        empLabel.setFontSize(10);
        empLabel.setColor("333333");

        XWPFParagraph foundedPara = cell.addParagraph();
        foundedPara.setAlignment(ParagraphAlignment.CENTER);
        foundedPara.setSpacingAfter(40);
        XWPFRun foundedPre = foundedPara.createRun();
        foundedPre.setText(labels.foundedInYear());
        foundedPre.setFontSize(11);
        foundedPre.setColor("333333");
        XWPFRun foundedVal = foundedPara.createRun();
        foundedVal.setText(String.valueOf(snapshot.getFoundedYear()));
        foundedVal.setFontSize(11);
        foundedVal.setBold(true);
        foundedVal.setColor("333333");

        XWPFParagraph hqPara = cell.addParagraph();
        hqPara.setAlignment(ParagraphAlignment.CENTER);
        hqPara.setSpacingAfter(240);
        XWPFRun hqPre = hqPara.createRun();
        hqPre.setText(labels.headquarteredIn());
        hqPre.setFontSize(11);
        hqPre.setColor("333333");
        XWPFRun hqVal = hqPara.createRun();
        hqVal.setText(snapshot.getHeadquarters());
        hqVal.setFontSize(11);
        hqVal.setBold(true);
        hqVal.setColor("333333");
    }

    private void addDocxCustomersSection(XWPFTableCell cell, List<Customer> customers, DocumentLabels labels) {
        XWPFParagraph title = cell.addParagraph();
        styleDocxSectionTitle(title, labels.selectCustomers());
        addDocxDivider(cell);

        int count = Math.min(customers.size(), 6);
        int cols = 3;
        int logoEmu = Units.toEMU(32);

        for (int row = 0; row < (count + cols - 1) / cols; row++) {
            XWPFParagraph logoPara = cell.addParagraph();
            logoPara.setAlignment(ParagraphAlignment.CENTER);
            logoPara.setSpacingAfter(40);

            for (int col = 0; col < cols; col++) {
                int idx = row * cols + col;
                if (idx >= count) break;

                Customer c = customers.get(idx);
                if (c.getLogoBytes() != null && c.getLogoBytes().length > 0) {
                    try {
                        XWPFRun logoRun = logoPara.createRun();
                        try (ByteArrayInputStream bis = new ByteArrayInputStream(c.getLogoBytes())) {
                            logoRun.addPicture(bis, POI_PICTURE_TYPE_PNG,
                                    c.getName() + ".png", logoEmu, logoEmu);
                        }
                        if (col < cols - 1) {
                            XWPFRun spacer = logoPara.createRun();
                            spacer.setText("      ");
                        }
                        continue;
                    } catch (Exception e) {
                        log.warn("Failed to embed DOCX logo for {}, using text", c.getName());
                    }
                }
                XWPFRun textRun = logoPara.createRun();
                textRun.setText(c.getName());
                textRun.setFontSize(10);
                textRun.setColor("333333");
                if (col < cols - 1) {
                    XWPFRun spacer = logoPara.createRun();
                    spacer.setText("      ");
                }
            }
        }
    }

    private void addDocxRevenueSection(XWPFTableCell cell, List<RevenueSegment> segments,
                                        byte[] chartPng, DocumentLabels labels)
            throws IOException, InvalidFormatException {
        styleDocxSectionTitle(cell.getParagraphs().get(0), labels.revenueComposition());
        addDocxDivider(cell);

        // Insert a nested 1×2 table via insertNewTbl (properly registered in POI)
        XWPFParagraph anchor = cell.addParagraph();
        org.apache.xmlbeans.XmlCursor cursor = anchor.getCTP().newCursor();
        XWPFTable chartTable = cell.insertNewTbl(cursor);
        cursor.dispose();

        // insertNewTbl creates an empty table; createRow() on an empty table
        // produces a row with 0 cells, so we must add cells via createCell()
        XWPFTableRow chartRow = chartTable.createRow();
        XWPFTableCell chartCell = chartRow.createCell();
        XWPFTableCell legendCell = chartRow.createCell();
        removeDocxTableBorders(chartTable);

        // Set column widths: ~55% chart, ~45% legend
        int chartColW = 4000;
        int legendColW = 3339;
        CTTblPr nestedTblPr = chartTable.getCTTbl().getTblPr();
        if (nestedTblPr == null) nestedTblPr = chartTable.getCTTbl().addNewTblPr();
        CTTblWidth nestedTblW = nestedTblPr.isSetTblW() ? nestedTblPr.getTblW() : nestedTblPr.addNewTblW();
        nestedTblW.setW(BigInteger.valueOf(chartColW + legendColW));
        nestedTblW.setType(STTblWidth.DXA);

        CTTcPr chartTcPr = chartCell.getCTTc().isSetTcPr()
                ? chartCell.getCTTc().getTcPr() : chartCell.getCTTc().addNewTcPr();
        CTTblWidth chartW = chartTcPr.isSetTcW() ? chartTcPr.getTcW() : chartTcPr.addNewTcW();
        chartW.setW(BigInteger.valueOf(chartColW));
        chartW.setType(STTblWidth.DXA);
        chartTcPr.addNewVAlign().setVal(
                org.openxmlformats.schemas.wordprocessingml.x2006.main.STVerticalJc.CENTER);

        CTTcPr legendTcPr = legendCell.getCTTc().isSetTcPr()
                ? legendCell.getCTTc().getTcPr() : legendCell.getCTTc().addNewTcPr();
        CTTblWidth legendW = legendTcPr.isSetTcW() ? legendTcPr.getTcW() : legendTcPr.addNewTcW();
        legendW.setW(BigInteger.valueOf(legendColW));
        legendW.setType(STTblWidth.DXA);
        legendTcPr.addNewVAlign().setVal(
                org.openxmlformats.schemas.wordprocessingml.x2006.main.STVerticalJc.CENTER);

        // Left cell: pie chart image
        if (chartPng != null && chartPng.length > 0) {
            XWPFParagraph chartPara = chartCell.getParagraphs().get(0);
            chartPara.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun chartRun = chartPara.createRun();
            int chartEmu = Units.toEMU(140);
            try (ByteArrayInputStream bis = new ByteArrayInputStream(chartPng)) {
                chartRun.addPicture(bis, POI_PICTURE_TYPE_PNG, "chart.png", chartEmu, chartEmu);
            }
        }

        // Right cell: legend items
        for (int i = 0; i < segments.size(); i++) {
            RevenueSegment seg = segments.get(i);
            XWPFParagraph legendPara = (i == 0)
                    ? legendCell.getParagraphs().get(0) : legendCell.addParagraph();
            legendPara.setAlignment(ParagraphAlignment.LEFT);
            legendPara.setSpacingAfter(0);

            XWPFRun square = legendPara.createRun();
            square.setText("\u25A0 ");
            square.setFontSize(10);
            square.setColor(awtColorToHex(AWT_PALETTE[i % AWT_PALETTE.length]));

            XWPFRun name = legendPara.createRun();
            name.setText(seg.getName() + ": ");
            name.setFontSize(9);
            name.setColor("333333");

            XWPFRun pct = legendPara.createRun();
            pct.setText(String.format("%.1f%%", seg.getPercentage()));
            pct.setFontSize(9);
            pct.setBold(true);
            pct.setColor("333333");
        }
    }

    private void styleDocxSectionTitle(XWPFParagraph para, String title) {
        para.setAlignment(ParagraphAlignment.CENTER);
        para.setSpacingAfter(40);
        XWPFRun run = para.createRun();
        run.setText(title);
        run.setFontSize(14);
        run.setBold(true);
        run.setColor("1A56DB");
    }

    private void addDocxDivider(XWPFTableCell cell) {
        XWPFParagraph p = cell.addParagraph();
        p.setSpacingAfter(80);
        CTPPr pPr = p.getCTP().addNewPPr();
        CTPBdr bdr = pPr.addNewPBdr();
        CTBorder bottom = bdr.addNewBottom();
        bottom.setVal(STBorder.SINGLE);
        bottom.setSz(BigInteger.valueOf(4));
        bottom.setColor("CCCCCC");
        bottom.setSpace(BigInteger.valueOf(1));
    }

    private void removeDocxTableBorders(XWPFTable table) {
        CTTblPr tblPr = table.getCTTbl().getTblPr();
        if (tblPr == null) tblPr = table.getCTTbl().addNewTblPr();
        if (tblPr.isSetTblBorders()) tblPr.unsetTblBorders();
        CTTblBorders borders = tblPr.addNewTblBorders();
        borders.addNewTop().setVal(STBorder.NONE);
        borders.addNewBottom().setVal(STBorder.NONE);
        borders.addNewLeft().setVal(STBorder.NONE);
        borders.addNewRight().setVal(STBorder.NONE);
        borders.addNewInsideH().setVal(STBorder.NONE);
        borders.addNewInsideV().setVal(STBorder.NONE);
    }

    private void setDocxColumnWidths(XWPFTable table, int colWidth) {
        CTTblPr tblPr = table.getCTTbl().getTblPr();
        CTTblWidth tblW = tblPr.isSetTblW() ? tblPr.getTblW() : tblPr.addNewTblW();
        tblW.setW(BigInteger.valueOf((long) colWidth * 2));
        tblW.setType(STTblWidth.DXA);

        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                CTTcPr tcPr = cell.getCTTc().isSetTcPr()
                        ? cell.getCTTc().getTcPr() : cell.getCTTc().addNewTcPr();
                CTTblWidth w = tcPr.isSetTcW() ? tcPr.getTcW() : tcPr.addNewTcW();
                w.setW(BigInteger.valueOf(colWidth));
                w.setType(STTblWidth.DXA);
            }
        }
    }

    private String awtColorToHex(Color color) {
        return String.format("%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    // ============================= PDF ==============================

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

    private static String detectFontPath(String[] fontPaths, String fallbackName) {
        for (String path : fontPaths) {
            String filePath = path.contains(",") ? path.substring(0, path.indexOf(',')) : path;
            if (Files.exists(Path.of(filePath))) {
                log.info("Using CJK font: {}", path);
                return path;
            }
        }
        log.warn("No CJK font found, falling back to {}", fallbackName);
        return fallbackName;
    }
}
