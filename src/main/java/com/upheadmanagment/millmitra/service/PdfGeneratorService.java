/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;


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

    public ResponseEntity<byte[]> convertJsonToPdf(@RequestBody Map<String, Object> jsonData) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);

            InputStream fontStream = getClass().getClassLoader().getResourceAsStream("fonts/DejaVuSans.ttf");
            PDType0Font unicodeFont = PDType0Font.load(document, fontStream, true);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.setFont(unicodeFont, FONT_SIZE);
                float cursorY = MARGIN_TOP;

                Map<String, Object> data = (Map<String, Object>) jsonData.get("data");
                List<Map<String, Object>> templates = (List<Map<String, Object>>) data.get("questionsTemplateDTOS");

                for (Map<String, Object> template : templates) {
                    String templateName = (String) template.get("templateName");

                    // Header row (check if new page is needed before adding header)
                    if (cursorY - LINE_SPACING < BOTTOM_MARGIN) {
                        cursorY = addNewPage(document, contentStream);
                    }
                    cursorY = drawRow(document, contentStream, templateName, "", cursorY, unicodeFont, true);

                    // Table rows
                    List<Map<String, Object>> questions = (List<Map<String, Object>>) template.get("questions");
                    for (Map<String, Object> question : questions) {
                        if (cursorY - LINE_SPACING < BOTTOM_MARGIN) {
                            cursorY = addNewPage(document, contentStream);
                        }

                        String questionText = (String) question.get("question");
                        List<Map<String, Object>> answers = (List<Map<String, Object>>) question.get("questionsAnswersDTOS");

                        String answerText = "";
                        if (answers != null && !answers.isEmpty()) {
                            answerText = (String) answers.get(0).get("answer");
                        }

                        cursorY = drawRow(document, contentStream, questionText, answerText, cursorY, unicodeFont, false);
                    }
                }
            }

            document.save(outputStream);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("filename", "output.pdf");

            return ResponseEntity.ok().headers(headers).body(outputStream.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("Error generating PDF", e);
        }
    }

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

    private float drawRow(PDDocument document, PDPageContentStream contentStream, String col1, String col2, float cursorY, PDType0Font unicodeFont, boolean isHeaderRow) throws Exception {
        float rowHeight;

        if (isHeaderRow) {
            // Draw header background
            contentStream.setNonStrokingColor(220, 220, 220); // Light gray color
            contentStream.addRect(MARGIN_LEFT, cursorY - LINE_SPACING, TABLE_WIDTH, LINE_SPACING);
            contentStream.fill();
            contentStream.setNonStrokingColor(0, 0, 0); // Reset color to black for text

            // Draw header text
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN_LEFT + CELL_PADDING, cursorY - (LINE_SPACING / 2 + FONT_SIZE / 2));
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
            contentStream.stroke();

            contentStream.moveTo(MARGIN_LEFT + TABLE_WIDTH, cursorY); // Right border
            contentStream.lineTo(MARGIN_LEFT + TABLE_WIDTH, cursorY - rowHeight);
            contentStream.stroke();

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
            contentStream.stroke();

            contentStream.moveTo(MARGIN_LEFT + TABLE_WIDTH, cursorY); // Right border of the table
            contentStream.lineTo(MARGIN_LEFT + TABLE_WIDTH, cursorY - rowHeight);
            contentStream.stroke();
        }

        return cursorY - rowHeight;
    }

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
