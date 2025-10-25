/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.receipt;

import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.entity.ReceiptInformation;
import com.upheadmanagment.millmitra.enums.ReceiptType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.ReceiptInformationRepository;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

@Slf4j
@Service
public class ReceiptGenerated extends BaseService {

    // Page dimensions
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float MARGIN = 40;
    // Font sizes
    private static final int COMPANY_FONT_SIZE = 14;
    private static final int HEADER_FONT_SIZE = 11;
    private static final int NORMAL_FONT_SIZE = 9;
    private static final int SMALL_FONT_SIZE = 8;
    private static final float LINE_HEIGHT = 15;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ReceiptInformationRepository receiptInformationRepository;

    /**
     * generatePaymentAdvicePDF - Generates a Payment Advice PDF matching the exact format
     */
    public byte[] generatePaymentAdvicePDF(InboundingDTO inboundingDTO) throws AppException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            // Load Unicode font for multi-language support
            InputStream fontStream = getClass().getClassLoader().getResourceAsStream("fonts/DejaVuSans.ttf");
            PDType0Font unicodeFont = PDType0Font.load(document, fontStream, true);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                ReceiptInformation receiptInformation = receiptInformationRepository.findTopByReceiptTypeAndDeletedFalseOrderByCreatedAtDesc(ReceiptType.PURCHASE_INVOICE).orElseThrow(
                        () -> new AppException("Receipt information not found for type: " + ReceiptType.PURCHASE_INVOICE)
                );
                float yPosition = PAGE_HEIGHT - MARGIN;

                // Draw company header
                yPosition = drawCompanyHeader(contentStream, unicodeFont, yPosition, receiptInformation);
                yPosition -= 10;

                // Draw payment advice title
                yPosition = drawPaymentAdviceTitle(contentStream, unicodeFont, yPosition, inboundingDTO, receiptInformation);
                yPosition -= 5;

                // Draw broker section
                yPosition = drawBrokerSection(contentStream, unicodeFont, yPosition, inboundingDTO);
//                yPosition -= 5;

                // Draw weight section
                yPosition = drawWeightSection(contentStream, unicodeFont, yPosition, inboundingDTO);
                yPosition -= 5;

                // Draw payment calculations
                yPosition = drawPaymentCalculations(contentStream, unicodeFont, yPosition, inboundingDTO);
                yPosition -= 5;

                // Draw quality claim section
                yPosition = drawQualityClaimSection(contentStream, unicodeFont, yPosition, inboundingDTO);
                yPosition -= 5;

                // Draw deductions section
                yPosition = drawDeductionsSection(contentStream, unicodeFont, yPosition, inboundingDTO);
                yPosition -= 5;

                // Draw final amounts
                yPosition = drawFinalAmounts(contentStream, unicodeFont, yPosition, inboundingDTO);
                yPosition -= 10;

                // Draw summary section
                drawSummarySection(contentStream, unicodeFont, yPosition, inboundingDTO);
            }

            document.save(outputStream);
            return outputStream.toByteArray();

        } catch (Exception e) {
            log.error("Error generating payment advice PDF", e);
            throw new AppException(massagesUtil.languageProcess("global.pdf.error", null));
        }
    }

    /**
     * drawCompanyHeader - Draws company information header with border
     */
    private float drawCompanyHeader(PDPageContentStream contentStream, PDType0Font font, float yPosition, ReceiptInformation receiptInformation) throws Exception {
        yPosition -= 15;

        // Company name - centered and bold
        contentStream.setFont(font, COMPANY_FONT_SIZE);
        String companyName = receiptInformation.getCompanyName();
        float companyWidth = font.getStringWidth(companyName) / 1000 * COMPANY_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - companyWidth) / 2, yPosition);
        contentStream.showText(companyName);
        contentStream.endText();

        yPosition -= 12;
        contentStream.setFont(font, SMALL_FONT_SIZE);

        // Dispatch from
        String dispatch = String.format("Dispatch From : %s", receiptInformation.getDispatchFrom());
        float dispatchWidth = font.getStringWidth(dispatch) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - dispatchWidth) / 2, yPosition);
        contentStream.showText(dispatch);
        contentStream.endText();

        yPosition -= 10;

        // Corp Office
//        String corpOffice = "Corp. Office: 2,O.C.Ganguly Sarani,Kolkata-700020";
        String corpOffice = String.format("Corp Office: %s", receiptInformation.getCorpOffice());
        float corpWidth = font.getStringWidth(corpOffice) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - corpWidth) / 2, yPosition);
        contentStream.showText(corpOffice);
        contentStream.endText();

        yPosition -= 10;

        // FSSAI NO
//        String fssai = "FSSAI NO. 12817008000261";
        String fssai = String.format("FSSAI NO. %s", receiptInformation.getFssaiNumber());
        float fssaiWidth = font.getStringWidth(fssai) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - fssaiWidth) / 2, yPosition);
        contentStream.showText(fssai);
        contentStream.endText();

        yPosition -= 10;

        // GSTIN/UIN
//        String gstin = "GSTIN/UIN: 19AADCS6036N1ZV";
        String gstin = String.format("GSTIN/UIN: %s", receiptInformation.getGstinUin());
        float gstinWidth = font.getStringWidth(gstin) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - gstinWidth) / 2, yPosition);
        contentStream.showText(gstin);
        contentStream.endText();

        yPosition -= 10;

        // State Name
//        String state = "State Name : West Bengal, Code : 19";
        String state = String.format("State Name : %s, Code : %s",
                receiptInformation.getStateName(), receiptInformation.getStateCode());
        float stateWidth = font.getStringWidth(state) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - stateWidth) / 2, yPosition);
        contentStream.showText(state);
        contentStream.endText();

        yPosition -= 10;

        // Email
//        String email = "E-Mail : napl@rameswar.com";
        String email = String.format("Email: %s", receiptInformation.getEmail());
        float emailWidth = font.getStringWidth(email) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - emailWidth) / 2, yPosition);
        contentStream.showText(email);
        contentStream.endText();

        return yPosition - 5;
    }

    /**
     * drawPaymentAdviceTitle - Draws payment advice number
     */
    private float drawPaymentAdviceTitle(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                         InboundingDTO dto, ReceiptInformation receiptInformation) throws Exception {
        String month = dto.getCreatedAt() != null ?
                dto.getCreatedAt().format(DateTimeFormatter.ofPattern("MM")) : "01";
        String presentYear = dto.getCreatedAt() != null ?
                dto.getCreatedAt().format(DateTimeFormatter.ofPattern("yy")) : "00";
        contentStream.setFont(font, HEADER_FONT_SIZE);
//        String title = "PAYMENT ADVICE No . RWP/" + (dto.getId() != null ? dto.getId() : "000") + "/8/25-26";
        String title = String.format(
                "PAYMENT ADVICE No . %s/%04d/%s/%s-%s", receiptInformation.getPaymentSequence(), Objects.requireNonNullElse(dto.getId(), 0L), month, presentYear, Integer.parseInt(presentYear) + 1
        );
        float titleWidth = font.getStringWidth(title) / 1000 * HEADER_FONT_SIZE;

        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - titleWidth) / 2, yPosition);
        contentStream.showText(title);
        contentStream.endText();

        return yPosition - LINE_HEIGHT;
    }

    /**
     * drawBrokerSection - Draws broker and party details in bordered box
     */
    private float drawBrokerSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                    InboundingDTO dto) throws Exception {
        float sectionHeight = 77;

        // Draw main border
        contentStream.setLineWidth(1f);
        contentStream.addRect(MARGIN, yPosition - sectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);
        contentStream.stroke();

        yPosition -= 12;
        contentStream.setFont(font, NORMAL_FONT_SIZE);

        // Broker info - left side
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH / 2 + 20;

        // Broker row
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Broker");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 80, yPosition);
        contentStream.showText(": " + (dto.getBroker() != null ? dto.getBroker().getName() : "N/A"));
        contentStream.endText();

        // Broker Code - right side
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Br Code");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 60, yPosition);
        contentStream.showText(": " + (dto.getBroker() != null && dto.getBroker().getTallyBrokerCode() != null ?
                dto.getBroker().getTallyBrokerCode() : ""));
        contentStream.endText();

        yPosition -= 12;

        // Party Name (S)
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("S");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 80, yPosition);
        contentStream.showText(": " + (dto.getShipment() != null ? dto.getShipment().getSupplier() : "N/A"));
        contentStream.endText();

        yPosition -= 12;

        // Truck Number
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Truck Number");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 80, yPosition);
        contentStream.showText(": " + (dto.getShipment() != null ? dto.getShipment().getTruckNumber() : "N/A"));
        contentStream.endText();

        yPosition -= 12;

        // Bill No & Date
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Bill No. & Date");
        contentStream.endText();

        String billDate = dto.getCreatedAt() != null ?
                dto.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MMM-yy")) : "N/A";
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 80, yPosition);
        contentStream.showText(": " + (dto.getSauda() != null ? dto.getSauda().getId() : "N/A") + " dt : " + billDate);
        contentStream.endText();

        yPosition -= 12;

        // Received On
        String receivedDate = dto.getCreatedAt() != null ?
                dto.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-M-yyyy")) : "N/A";
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Received On");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 80, yPosition);
        contentStream.showText(": " + receivedDate);
        contentStream.endText();

        yPosition -= 12;

        // PAN NO
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("PAN NO");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 80, yPosition);
//        contentStream.showText(": " + ("N/A"));
        contentStream.showText(": " + (dto.getShipment() != null ? (dto.getShipment().getSupplierResponse() != null ? dto.getShipment().getSupplierResponse().getPanNumber() : "N/A") : "N/A"));
        contentStream.endText();

        return yPosition - 5;
    }

    /**
     * drawWeightSection - Draws gross weight and calculations
     */
    private float drawWeightSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                    InboundingDTO dto) throws Exception {

        float sectionHeight = 52;

        // Draw main border
        contentStream.setLineWidth(1f);
        contentStream.addRect(MARGIN, yPosition - sectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);
        contentStream.stroke();
        yPosition -= 12;

        contentStream.setFont(font, NORMAL_FONT_SIZE);
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        // Gross Weight line
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Gross Weight of");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText("WHEAT");
        contentStream.endText();

        BigDecimal grossWeight = dto.getFinalWeight() != null ? dto.getFinalWeight() : BigDecimal.ZERO;
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("kgs.");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(grossWeight));
        contentStream.endText();

        yPosition -= 12;

        // Less: Weight of Bags
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less : Weight of Bags");
        contentStream.endText();

        BigDecimal bagWeight = BigDecimal.valueOf(1.33);

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(formatNumber(bagWeight) + " Kgs. Per Quintal");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("kgs .");
        contentStream.endText();

        BigDecimal deductedWeight = grossWeight.multiply(bagWeight).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(deductedWeight));
        contentStream.endText();

        yPosition -= 12;

        // Net Weight
        BigDecimal netWeight = grossWeight.subtract(deductedWeight);
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Net Weight (Kgs)");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Kgs.");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(netWeight));
        contentStream.endText();

        return yPosition - 8;
    }

    /**
     * drawPaymentCalculations - Draws rate and payment calculations
     */
    private float drawPaymentCalculations(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                          InboundingDTO dto) throws Exception {
        contentStream.setFont(font, NORMAL_FONT_SIZE);
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        BigDecimal grossWeight = dto.getFinalWeight() != null ? dto.getFinalWeight() : BigDecimal.ZERO;
        BigDecimal deductedWeight = BigDecimal.valueOf((grossWeight.doubleValue() * 1.33) / 100);

        BigDecimal netWeight = grossWeight.subtract(deductedWeight);
        BigDecimal rate = (dto.getSauda() != null && dto.getSauda().getBhaav() != null ?
                dto.getSauda().getBhaav().getPrice() : BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

        // Rate calculation line
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(formatNumber(netWeight) + " Kgs. @");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 250, yPosition);
        contentStream.showText(formatNumber(rate));
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        BigDecimal paymentAmt = netWeight.multiply(rate);
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(paymentAmt));
        contentStream.endText();

        yPosition -= 3;

        float sectionHeight = 223;

        // Draw main border
        contentStream.setLineWidth(1f);
        contentStream.addRect(MARGIN, yPosition - sectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);
        contentStream.stroke();
        yPosition -= 11;

        // Less: Advance to Party (-)
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  Advance to Party (-)");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        BigDecimal advanceDeducted = dto.getDeductedPaymentAmount() != null ? dto.getDeductedPaymentAmount() : BigDecimal.ZERO; // TODO : Fetch actual advance amount
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(advanceDeducted));
        contentStream.endText();

        yPosition -= 12;

        // Add: Advance to Party (+)
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Add :   Advance to Party (+)");
        contentStream.endText();

        yPosition -= 12;

        // Less: Discount @
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  Discount @");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText("1 %");
        contentStream.endText();

        BigDecimal discountAmount = paymentAmt.divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(discountAmount));
        contentStream.endText();

        yPosition -= 12;

        // Calculated subtotal
        BigDecimal subtotal = paymentAmt.subtract(discountAmount);
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(subtotal));
        contentStream.endText();

        yPosition -= 12;

        // Add: Brokerage
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Add :   Brokerage");
        contentStream.endText();

        yPosition -= 12;

        // Less: Souda Retention Charges
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  Souda Retention Charges");
        contentStream.endText();

        BigDecimal retentionCharges = dto.getSauda().getSaudaTerm().getSaudaRetention();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 250, yPosition);
        contentStream.showText(formatNumber(retentionCharges));
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        BigDecimal retentionAmount = subtotal.multiply(retentionCharges).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP); // TODO: Retainage percentage from sauda terms

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(retentionAmount));
        contentStream.endText();

        yPosition -= 12;

        BigDecimal afterRetention = subtotal.subtract(retentionAmount);
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(afterRetention));
        contentStream.endText();

        return yPosition - 5;
    }

    /**
     * drawQualityClaimSection - Draws quality claim details
     */
    private float drawQualityClaimSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                          InboundingDTO dto) throws Exception {
        contentStream.setFont(font, NORMAL_FONT_SIZE);
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        // Less: Quality Claim
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  Quality Claim");
        contentStream.endText();

        yPosition -= 12;

        // Quality claim details - smaller font
        contentStream.setFont(font, SMALL_FONT_SIZE);

        if (dto.getInitialQualityCheckReport() != null) {
            // REZA details
            contentStream.beginText();
            contentStream.newLineAtOffset(leftX + 100, yPosition);
            contentStream.showText("REZA 15 No. Of Bags 450.00,DANKI");
            contentStream.endText();

            yPosition -= 10;

            // 10PKT details
            contentStream.beginText();
            contentStream.newLineAtOffset(leftX + 100, yPosition);
            contentStream.showText("10PKT=636KG X 7.53/KG 0 4,789.00,");
            contentStream.endText();

            yPosition -= 10;

            // REF details
            contentStream.beginText();
            contentStream.newLineAtOffset(leftX + 100, yPosition);
            contentStream.showText("REF 29388KG @ 0.25% 0.2,170.00,");
            contentStream.endText();

            yPosition -= 10;

            // MOIST details
            contentStream.beginText();
            contentStream.newLineAtOffset(leftX + 100, yPosition);
            contentStream.showText("MOIST @ 1% 0 8,679.00,,FREIGHT");
            contentStream.endText();

            yPosition -= 10;

            // CLAIM details
            contentStream.beginText();
            contentStream.newLineAtOffset(leftX + 100, yPosition);
            contentStream.showText("CLAIM 0 15,000.00");
            contentStream.endText();
        }

        contentStream.setFont(font, NORMAL_FONT_SIZE);
        BigDecimal qualityClaim = dto.getAdditionalDeduction() != null ? dto.getAdditionalDeduction() : BigDecimal.ZERO;

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(qualityClaim));
        contentStream.endText();

        return yPosition - 8;
    }

    /**
     * drawDeductionsSection - Draws freight and other deductions
     */
    private float drawDeductionsSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                        InboundingDTO dto) throws Exception {
        contentStream.setFont(font, NORMAL_FONT_SIZE);
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        BigDecimal afterClaim = calculateAfterClaim(dto);

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(afterClaim));
        contentStream.endText();

        yPosition -= 12;

        // Less: Freight Paid By Us
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  Freight Paid By Us");
        contentStream.endText();

        yPosition -= 12;

        // Less: Unloading Charges
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  Unloading Charges");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        yPosition -= 12;

        // Less: RTGS & Other Charges
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  RTGS & Other Charges");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        return yPosition - 8;
    }

    /**
     * drawFinalAmounts - Draws TDS and final amounts
     */
    private float drawFinalAmounts(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                   InboundingDTO dto) throws Exception {
        float sectionHeight = 15;
        float shortSectionHeight = 15;
        contentStream.setFont(font, NORMAL_FONT_SIZE);
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        // Less: TDS
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  TDS");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText("0 %");
        contentStream.endText();

        yPosition -= 12;

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText("0.10 %");
        contentStream.endText();

        BigDecimal tdsAmount = BigDecimal.valueOf(847.00);
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(tdsAmount));
        contentStream.endText();

        yPosition -= 4;

        // Draw main border
        contentStream.setLineWidth(1f);
        contentStream.addRect(MARGIN, yPosition - sectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);
        contentStream.stroke();

        yPosition -= 13;

        // Amount Payable
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Amount Payable");
        contentStream.endText();

        BigDecimal amountPayable = calculateNetAmount(dto);
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(amountPayable));
        contentStream.endText();

        yPosition -= 2;


        // Draw main border
        contentStream.setLineWidth(1f);
        contentStream.addRect(MARGIN, yPosition - sectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);
        contentStream.stroke();

        yPosition -= 13;

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText("0 %");
        contentStream.endText();

//        float sectionHeight = 77;
        yPosition -= 2;

        // Draw main border
        contentStream.setLineWidth(1f);
//        contentStream.addRect(MARGIN, yPosition - shortSectionHeight, PAGE_WIDTH - 2 * MARGIN, shortSectionHeight);
        contentStream.addRect(MARGIN, yPosition - shortSectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);
        contentStream.stroke();

        yPosition -= 12;

        // Net Amount Payable
        contentStream.setFont(font, HEADER_FONT_SIZE);
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Net Amount Payable");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(amountPayable));
        contentStream.endText();

        return yPosition;
    }

    /**
     * drawSummarySection - Draws the summary section at bottom
     */
    private void drawSummarySection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                    InboundingDTO dto) throws Exception {
        float sectionHeight = 76;

        // Draw border
        contentStream.setLineWidth(1f);
        contentStream.addRect(MARGIN, yPosition - sectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);
        contentStream.stroke();

        yPosition -= 12;
        contentStream.setFont(font, HEADER_FONT_SIZE);

        float leftX = MARGIN + 5;

        // Summary title
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Summary");
        contentStream.endText();

        yPosition -= 12;
        contentStream.setFont(font, NORMAL_FONT_SIZE);

        // Total W.P
        BigDecimal totalWP = dto.getPaymentAmount() != null ? dto.getPaymentAmount() : BigDecimal.ZERO;
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Total W.P");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(formatNumber(totalWP));
        contentStream.endText();

        yPosition -= 12;

        // Freight
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Freight");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText("Rs .");
        contentStream.endText();

        yPosition -= 12;

        // W.P
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("W.P");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(formatNumber(totalWP));
        contentStream.endText();

        yPosition -= 12;

        // Advance To Party
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Advance To Party");
        contentStream.endText();

        yPosition -= 12;

        // DD/Cheque Name
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("DD/Cheque Name");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText((dto.getParty() != null ? dto.getParty().getName() : "N/A"));
        contentStream.endText();

        // RTGS and bank details on right
        float rightX = PAGE_WIDTH / 2 + 20;
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("RTGS -  HDFC0000861");
        contentStream.endText();

        yPosition -= 15;
        contentStream.setFont(font, SMALL_FONT_SIZE);
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText("A/c -5920993613263,ZERO ROAD-BR, ALLAHABAD , HDFC Bank (India)");
        contentStream.endText();
    }

    /**
     * calculateAfterClaim - Calculates amount after quality claim deduction
     */
    private BigDecimal calculateAfterClaim(InboundingDTO dto) {
        BigDecimal paymentAmt = dto.getPaymentAmount() != null ? dto.getPaymentAmount() : BigDecimal.ZERO;
        BigDecimal advanceDeducted = dto.getDeductedPaymentAmount() != null ? dto.getDeductedPaymentAmount() : BigDecimal.ZERO;
        BigDecimal retentionCharges = BigDecimal.valueOf(1522.00);
        BigDecimal qualityClaim = dto.getAdditionalDeduction() != null ? dto.getAdditionalDeduction() : BigDecimal.ZERO;

        return paymentAmt.subtract(advanceDeducted).subtract(retentionCharges).subtract(qualityClaim);
    }

    /**
     * calculateNetAmount - Calculates the net payable amount
     */
    private BigDecimal calculateNetAmount(InboundingDTO dto) {
        BigDecimal afterClaim = calculateAfterClaim(dto);
        BigDecimal tdsAmount = BigDecimal.valueOf(847.00);

        if (dto.getUnloadingCharge() != null) {
            afterClaim = afterClaim.subtract(dto.getUnloadingCharge());
        }

        return afterClaim.subtract(tdsAmount);
    }

    /**
     * formatNumber - Formats BigDecimal to string with comma separators
     */
    private String formatNumber(BigDecimal amount) {
        if (amount == null) {
            return "0.00";
        }
        DecimalFormat df = new DecimalFormat("#,##0.00");
        return df.format(amount);
    }
}
