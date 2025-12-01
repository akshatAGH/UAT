/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.other;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;


@Service
public class PdfGeneratorService {

    private static final float MARGIN_LEFT = 50;
    private static final float MARGIN_TOP = 750;
    private static final int FONT_SIZE = 12;
    private static final float LINE_SPACING = 20;
    private static final float CELL_PADDING = 5;
    private static final float TABLE_WIDTH = 500;
    private static final float COLUMN_WIDTH = TABLE_WIDTH / 3;
    private static final float BOTTOM_MARGIN = 50;
    private static final Logger log = LoggerFactory.getLogger(PdfGeneratorService.class);
    private final MassagesUtil massagesUtil;

    public PdfGeneratorService(MassagesUtil massagesUtil) {
        this.massagesUtil = massagesUtil;
    }

    /**
     * convertJsonToPdf - Converts JSON data to a PDF document.
     * Logic: Parses JSON data, extracts templates and questions, and generates a PDF with formatted rows and columns.
     *
     * @param jsonData The JSON data containing templates and questions.
     * @return A byte array representing the generated PDF.
     * @throws AppException If an error occurs during PDF generation.
     */
    public byte[] convertJsonToPdf(JsonNode jsonData) throws AppException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);

            InputStream fontStream = getClass().getClassLoader().getResourceAsStream("fonts/DejaVuSans.ttf");
            PDType0Font unicodeFont = PDType0Font.load(document, fontStream, true);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.setFont(unicodeFont, FONT_SIZE);
                float cursorY = MARGIN_TOP;

                // Extract "questionsTemplateDTOS" from the JSON
                JsonNode templatesNode = jsonData.get("questionsTemplateDTOS");
                if (templatesNode != null && templatesNode.isArray()) {
                    for (JsonNode templateNode : templatesNode) {
                        String templateName = templateNode.get("templateName").asText("");

                        if (cursorY - LINE_SPACING < BOTTOM_MARGIN) {
                            cursorY = addNewPage(document, contentStream);
                        }
                        cursorY = drawRow(document, contentStream, templateName, "", cursorY, unicodeFont, true);

                        // Extract "questions" for each template
                        JsonNode questionsNode = templateNode.get("questions");
                        if (questionsNode != null && questionsNode.isArray()) {
                            for (JsonNode questionNode : questionsNode) {
                                if (cursorY - LINE_SPACING < BOTTOM_MARGIN) {
                                    cursorY = addNewPage(document, contentStream);
                                }

                                String questionText = questionNode.get("question").asText("");
                                if (!StringUtils.hasLength(questionText)) {
                                    questionText = questionNode.get("placeHolder").asText("");
                                }
                                String answerText = "";

                                // Extract "questionsAnswersDTOS"
                                JsonNode answersNode = questionNode.get("questionsAnswersDTOS");
                                if (answersNode != null && answersNode.isArray() && !answersNode.isEmpty()) {
                                    answerText = answersNode.get(0).get("answer").asText("");
                                }

                                cursorY = drawRow(document, contentStream, questionText, answerText, cursorY, unicodeFont, false);
                            }
                        }
                    }
                }
            }
            document.save(outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            log.error("Error generating PDF", e);
            throw new AppException(massagesUtil.languageProcess("global.pdf.error", null));
        }
    }

    /**
     * addNewPage - Adds a new page to the PDF document.
     * Logic: Closes the current content stream, creates a new page, and initializes a new content stream.
     *
     * @param document      The PDF document to which the new page is added.
     * @param contentStream The current content stream to be closed.
     * @return The Y-coordinate for the new page's top margin.
     * @throws Exception If an error occurs while adding the new page.
     */
    private float addNewPage(PDDocument document, PDPageContentStream contentStream) throws Exception {
        contentStream.close();
        PDPage newPage = new PDPage();
        document.addPage(newPage);
        try (PDPageContentStream newContentStream = new PDPageContentStream(document, newPage)) {
            newContentStream.setFont(
                    PDType0Font.load(document, getClass().getClassLoader().getResourceAsStream("fonts/DejaVuSans.ttf"), true),
                    FONT_SIZE
            );
            return MARGIN_TOP;
        }
    }

    /**
     * drawRow - Draws a row in the PDF document.
     * Logic: Draws table rows with text, including headers and data rows, and handles cell borders and spacing.
     *
     * @param document      The PDF document being generated.
     * @param contentStream The content stream for writing to the PDF.
     * @param col1          The text for the first column.
     * @param col2          The text for the second column.
     * @param cursorY       The current Y-coordinate for the row.
     * @param unicodeFont   The font used for rendering text.
     * @param isHeaderRow   Indicates if the row is a header row.
     * @return The updated Y-coordinate after drawing the row.
     * @throws Exception If an error occurs while drawing the row.
     */
    private float drawRow(PDDocument document, PDPageContentStream contentStream, String col1, String col2, float cursorY, PDType0Font unicodeFont, boolean isHeaderRow) throws Exception {
        float rowHeight;

        // Right border of the table
        if (isHeaderRow) {
            // Draw header background
            contentStream.setNonStrokingColor(220, 220, 220); // Light gray color
            contentStream.addRect(MARGIN_LEFT, cursorY - LINE_SPACING, TABLE_WIDTH, LINE_SPACING);
            contentStream.fill();
            contentStream.setNonStrokingColor(0, 0, 0); // Reset color to black for text

            // Draw header text
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN_LEFT + CELL_PADDING, cursorY - (LINE_SPACING / 2 + (float) FONT_SIZE / 2));
            contentStream.showText(col1); // Use col1 for the header text
            contentStream.endText();

            // Set row height for the header
            rowHeight = LINE_SPACING;

            // Draw top and bottom border for the header
            contentStream.moveTo(MARGIN_LEFT, cursorY);
            contentStream.lineTo(MARGIN_LEFT + TABLE_WIDTH, cursorY);
            contentStream.stroke();

            contentStream.moveTo(MARGIN_LEFT, cursorY - rowHeight);
            contentStream.lineTo(MARGIN_LEFT + TABLE_WIDTH, cursorY - rowHeight);
            contentStream.stroke();

            // Draw left and right borders for the header
            contentStream.moveTo(MARGIN_LEFT, cursorY); // Left border
            contentStream.lineTo(MARGIN_LEFT, cursorY - rowHeight);

        } else {
            float col1Height = drawCell(contentStream, MARGIN_LEFT, cursorY, col1, unicodeFont);
            float col2Height = drawCell(contentStream, MARGIN_LEFT + COLUMN_WIDTH, cursorY, col2, unicodeFont);

            // Use the maximum height of the columns as the row height
            rowHeight = Math.max(col1Height, col2Height);

            // Draw row dividers (horizontal lines)
            contentStream.moveTo(MARGIN_LEFT, cursorY); // Top border of the row
            contentStream.lineTo(MARGIN_LEFT + TABLE_WIDTH, cursorY);
            contentStream.stroke();

            contentStream.moveTo(MARGIN_LEFT, cursorY - rowHeight); // Bottom border of the row
            contentStream.lineTo(MARGIN_LEFT + TABLE_WIDTH, cursorY - rowHeight);
            contentStream.stroke();

            // Draw vertical dividers (section separators)
            contentStream.moveTo(MARGIN_LEFT, cursorY); // Left border of the table
            contentStream.lineTo(MARGIN_LEFT, cursorY - rowHeight);
            contentStream.stroke();

            contentStream.moveTo(MARGIN_LEFT + COLUMN_WIDTH, cursorY); // Column 1 divider
            contentStream.lineTo(MARGIN_LEFT + COLUMN_WIDTH, cursorY - rowHeight);
            contentStream.stroke();

            contentStream.moveTo(MARGIN_LEFT + 2 * COLUMN_WIDTH, cursorY); // Column 2 divider
            contentStream.lineTo(MARGIN_LEFT + 2 * COLUMN_WIDTH, cursorY - rowHeight);

        }
        contentStream.stroke();
        contentStream.moveTo(MARGIN_LEFT + TABLE_WIDTH, cursorY); // Right border
        contentStream.lineTo(MARGIN_LEFT + TABLE_WIDTH, cursorY - rowHeight);
        contentStream.stroke();

        return cursorY - rowHeight;
    }

    /**
     * drawCell - Draws a cell in the PDF document.
     * Logic: Writes text into a cell, wraps text if necessary, and calculates the cell height.
     *
     * @param contentStream The content stream for writing to the PDF.
     * @param x             The X-coordinate of the cell.
     * @param y             The Y-coordinate of the cell.
     * @param text          The text to be written in the cell.
     * @param unicodeFont   The font used for rendering text.
     * @return The height of the cell after rendering the text.
     * @throws Exception If an error occurs while drawing the cell.
     */
    private float drawCell(PDPageContentStream contentStream, float x, float y, String text, PDType0Font unicodeFont) throws Exception {
        float adjustedY = y - LINE_SPACING + CELL_PADDING;
        contentStream.beginText();
        contentStream.newLineAtOffset(x + CELL_PADDING, adjustedY);

        float maxWidth = COLUMN_WIDTH - (2 * CELL_PADDING);
        float lineHeight = LINE_SPACING / 2;
        int lineCount = 0;

        if (text != null && !text.isEmpty()) {
            String[] words = text.split(" ");
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                String tempLine = line + (!line.isEmpty() ? " " : "") + word;
                if (unicodeFont.getStringWidth(tempLine) / 1000 * FONT_SIZE > maxWidth) {
                    contentStream.showText(line.toString());
                    contentStream.newLineAtOffset(0, -lineHeight);
                    lineCount++;
                    line = new StringBuilder(word);
                } else {
                    line.append(!line.isEmpty() ? " " : "").append(word);
                }
            }
            if (!line.isEmpty()) {
                contentStream.showText(line.toString());
                lineCount++;
            }
        }

        contentStream.endText();

        // Calculate cell height
        return Math.max(lineCount * lineHeight + (2 * CELL_PADDING), LINE_SPACING);
    }

}
