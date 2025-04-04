/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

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
                                if (!StringUtils.hasLength(questionText)){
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
            throw new AppException(massagesUtil.languageProcess("global.pdf.error",null));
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
