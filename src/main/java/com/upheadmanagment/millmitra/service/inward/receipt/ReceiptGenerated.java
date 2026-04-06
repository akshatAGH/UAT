/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.inward.receipt;

import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.claims.Claims;
import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.settings.purchase.ReceiptInformation;
import com.upheadmanagment.millmitra.enums.purchase.ReceiptType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.inward.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.inward.ReceiptInformationRepository;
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

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    private static final int HEADER_TWO_FONT_SIZE = 10;
    private static final int NORMAL_FONT_SIZE = 9;
    private static final int SMALL_FONT_SIZE = 8;
    private static final float LINE_HEIGHT = 15;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ReceiptInformationRepository receiptInformationRepository;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;

    /**
     * generatePaymentAdvicePDF - Generates a Payment Advice PDF matching the exact format
     * All calculations are performed here and passed to individual draw methods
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

                // ========== RECEIPT NUMBER (auto-generate once, then persist) ==========
                // prefix is driven by ReceiptInformation.paymentSequence (e.g. "SAP/NW/PA")
                String prefix = (receiptInformation.getPaymentSequence() != null
                        && !receiptInformation.getPaymentSequence().isBlank())
                        ? receiptInformation.getPaymentSequence()
                        : "SAP/NW/PA";
                String receiptNumber = buildReceiptNumber(inboundingDTO, prefix);

                // ========== ALL CALCULATIONS CENTRALIZED HERE ==========

                // 1. Weight Calculations
                BigDecimal grossWeight = inboundingDTO.getFinalGrossWeight() != null ? inboundingDTO.getFinalGrossWeight() : BigDecimal.ZERO;
                BigDecimal bagWeight = BigDecimal.valueOf(1.33);
                BigDecimal deductedWeight = Objects.requireNonNullElse(inboundingDTO.getLess(),
                        grossWeight.multiply(BigDecimal.valueOf(1.33)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                );
                BigDecimal netWeight = grossWeight.subtract(deductedWeight);

                // 2. Rate and Gross Amount
                BigDecimal ratePerKg = (inboundingDTO.getSauda() != null && inboundingDTO.getSauda().getPrice() != null ?
                        inboundingDTO.getSauda().getPrice() : BigDecimal.ZERO)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal grossAmount = netWeight.multiply(ratePerKg).setScale(0, RoundingMode.HALF_UP);

                // 3. Advance Deducted
                BigDecimal advanceDeducted = inboundingDTO.getDeductedPaymentAmount() != null ?
                        inboundingDTO.getDeductedPaymentAmount() : BigDecimal.ZERO;

                // 4. Discount Amount (1%)
                BigDecimal discountAmount = grossAmount.divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

                // 5. Amount after discount (subtotal)
                BigDecimal subtotalAfterDiscount = grossAmount.subtract(discountAmount);

                // 6. Retention Charges
                BigDecimal retentionChargesPercentage = (inboundingDTO.getSauda() != null
                        && inboundingDTO.getSauda().getSaudaTerm() != null
                        && inboundingDTO.getSauda().getSaudaTerm().getSaudaRetention() != null)
                        ? inboundingDTO.getSauda().getSaudaTerm().getSaudaRetention()
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

//                BigDecimal retentionAmount = Objects.requireNonNullElse(inboundingDTO.getFinalWeight(), BigDecimal.ZERO)
//                        .multiply(retentionChargesPercentage)
//                        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

                BigDecimal retentionAmount = Objects.requireNonNullElse(inboundingDTO.getFinalWeight(), BigDecimal.ZERO)
                        .multiply(retentionChargesPercentage).setScale(0, RoundingMode.HALF_UP);

                // 7. Amount after retention
                BigDecimal amountAfterRetention = subtotalAfterDiscount.subtract(retentionAmount);

                // 8. Quality Claim Amount
                BigDecimal qualityClaimAmount = BigDecimal.ZERO;
                int numberOfClaims = 0;
                if (inboundingDTO.getClaims() != null) {
                    numberOfClaims = inboundingDTO.getClaims().size();
                    for (Claims claim : inboundingDTO.getClaims()) {
                        if (claim.getClaimType().equalsIgnoreCase("netWeight"))
                            continue;
                        qualityClaimAmount = qualityClaimAmount.add(BigDecimal.valueOf(claim.getClaimAmount()));
                    }
                } // Calculate dynamic height for quality claim section (base 22 + 10 per claim)

                qualityClaimAmount = qualityClaimAmount.setScale(0, RoundingMode.HALF_UP);

                // 9. Amount after quality claim
                BigDecimal amountAfterQualityClaim = amountAfterRetention.subtract(qualityClaimAmount);

                // 10. Deductions
                BigDecimal freightPaidByUs = BigDecimal.ZERO;
                BigDecimal unloadingCharges = Objects.requireNonNullElse(inboundingDTO.getUnloadingCharge(), BigDecimal.ZERO);
                BigDecimal rtgsAndOtherCharges = BigDecimal.ZERO;

                // 11. Amount after all deductions
                BigDecimal amountAfterDeductions = amountAfterQualityClaim
                        .subtract(freightPaidByUs)
                        .subtract(unloadingCharges)
                        .subtract(rtgsAndOtherCharges);

                // Final Summery Amount (Amount after quality claim + Retention Amount)
                BigDecimal finalSummeryAmount = amountAfterQualityClaim.add(retentionAmount);

                // 12. TDS Calculation
                double tdsPercentage = inboundingDTO.getShipment().getSupplierResponse().getTdsPercentage();
                BigDecimal tdsAmount = finalSummeryAmount
                        .multiply(BigDecimal.valueOf(tdsPercentage))
                        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

                // 13. Final Amount Payable
                BigDecimal finalAmountPayable = amountAfterDeductions.subtract(tdsAmount);


                // ========== DRAW PDF SECTIONS ==========

                float yPosition = PAGE_HEIGHT - MARGIN;

                // Draw company header
                yPosition = drawCompanyHeader(contentStream, unicodeFont, yPosition, receiptInformation);
                yPosition -= 10;

                // Draw payment advice title
                yPosition = drawPaymentAdviceTitle(contentStream, unicodeFont, yPosition, receiptNumber);
                yPosition -= 5;

                // Draw broker section
                yPosition = drawBrokerSection(contentStream, unicodeFont, yPosition, inboundingDTO, receiptNumber);

                // Draw weight section
                yPosition = drawWeightSection(contentStream, unicodeFont, yPosition, inboundingDTO,
                        grossWeight, bagWeight, deductedWeight, netWeight);
                yPosition -= 5;

                // Draw payment calculations
                yPosition = drawPaymentCalculations(contentStream, unicodeFont, yPosition, inboundingDTO,
                        netWeight, ratePerKg, grossAmount, advanceDeducted, discountAmount,
                        subtotalAfterDiscount, retentionChargesPercentage, retentionAmount, amountAfterRetention, numberOfClaims);
                yPosition -= 5;

                // Draw quality claim section
                yPosition = drawQualityClaimSection(contentStream, unicodeFont, yPosition, inboundingDTO, qualityClaimAmount);
                yPosition -= 5;

                // Draw deductions section
                yPosition = drawDeductionsSection(contentStream, unicodeFont, yPosition, inboundingDTO,
                        amountAfterQualityClaim, freightPaidByUs, unloadingCharges, rtgsAndOtherCharges);
                yPosition -= 5;

                // Draw final amounts
                yPosition = drawFinalAmounts(contentStream, unicodeFont, yPosition, inboundingDTO,
                        tdsPercentage, tdsAmount, amountAfterDeductions, finalAmountPayable);
                yPosition -= 10;

                // Draw summary section
                drawSummarySection(contentStream, unicodeFont, yPosition, inboundingDTO, finalSummeryAmount);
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
        String corpOffice = String.format("Corp Office: %s", receiptInformation.getCorpOffice());
        float corpWidth = font.getStringWidth(corpOffice) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - corpWidth) / 2, yPosition);
        contentStream.showText(corpOffice);
        contentStream.endText();

        yPosition -= 10;

        // FSSAI NO
        String fssai = String.format("FSSAI NO. %s", receiptInformation.getFssaiNumber());
        float fssaiWidth = font.getStringWidth(fssai) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - fssaiWidth) / 2, yPosition);
        contentStream.showText(fssai);
        contentStream.endText();

        yPosition -= 10;

        // GSTIN/UIN
        String gstin = String.format("GSTIN/UIN: %s", receiptInformation.getGstinUin());
        float gstinWidth = font.getStringWidth(gstin) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - gstinWidth) / 2, yPosition);
        contentStream.showText(gstin);
        contentStream.endText();

        yPosition -= 10;

        // State Name
        String state = String.format("State Name : %s, Code : %s",
                receiptInformation.getStateName(), receiptInformation.getStateCode());
        float stateWidth = font.getStringWidth(state) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - stateWidth) / 2, yPosition);
        contentStream.showText(state);
        contentStream.endText();

        yPosition -= 10;

        // Email
        String email = String.format("Email: %s", receiptInformation.getEmail());
        float emailWidth = font.getStringWidth(email) / 1000 * SMALL_FONT_SIZE;
        contentStream.beginText();
        contentStream.newLineAtOffset((PAGE_WIDTH - emailWidth) / 2, yPosition);
        contentStream.showText(email);
        contentStream.endText();

        return yPosition - 5;
    }

    /**
     * drawPaymentAdviceTitle - Draws payment advice header line.
     * Left side  : "PAYMENT ADVICE No. {receiptNumber}"
     * Right side : formatted date of the inbound record
     */
    private float drawPaymentAdviceTitle(PDPageContentStream contentStream, PDType0Font font,
                                         float yPosition, String receiptNumber) throws Exception {
        contentStream.setFont(font, HEADER_FONT_SIZE);

        // Left: PAYMENT ADVICE label + receipt number
        String leftText = "PAYMENT ADVICE No. " + receiptNumber;
        contentStream.beginText();
        contentStream.newLineAtOffset(MARGIN + 5, yPosition);
        contentStream.showText(leftText);
        contentStream.endText();

        return yPosition - LINE_HEIGHT;
    }

    /**
     * drawBrokerSection - Draws broker and party details in bordered box
     */
    private float drawBrokerSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                    InboundingDTO dto, String receiptNumber) throws Exception {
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
        // Show the auto-generated receipt number as the Bill No., followed by the date
        contentStream.showText(": " + receiptNumber + "  dt : " + billDate);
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
        contentStream.showText(": " + (dto.getShipment() != null ? (dto.getShipment().getSupplierResponse() != null ? dto.getShipment().getSupplierResponse().getPanNumber() : "N/A") : "N/A"));
        contentStream.endText();

        return yPosition - 5;
    }

    /**
     * drawWeightSection - Draws gross weight and calculations
     */
    private float drawWeightSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                    InboundingDTO dto, BigDecimal grossWeight, BigDecimal bagWeight,
                                    BigDecimal deductedWeight, BigDecimal netWeight) throws Exception {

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

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(formatNumber(bagWeight) + " Kgs. Per Quintal");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("kgs .");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(String.valueOf(deductedWeight));
        contentStream.endText();

        yPosition -= 12;

        // Net Weight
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
                                          InboundingDTO dto, BigDecimal netWeight, BigDecimal ratePerKg,
                                          BigDecimal grossAmount, BigDecimal advanceDeducted, BigDecimal discountAmount,
                                          BigDecimal subtotalAfterDiscount, BigDecimal retentionChargesPercentage,
                                          BigDecimal retentionAmount, BigDecimal amountAfterRetention, int claimCount) throws Exception {
        contentStream.setFont(font, NORMAL_FONT_SIZE);
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        // Rate calculation line
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(formatNumber(netWeight) + " Kgs. @");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 250, yPosition);
        contentStream.showText(formatNumber(ratePerKg));
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(grossAmount));
        contentStream.endText();

        yPosition -= 3;

        float sectionHeight = 213 + claimCount * 10;

        // Draw main border
        contentStream.setLineWidth(1f);
        contentStream.addRect(MARGIN, yPosition - sectionHeight, (PAGE_WIDTH - 2 * MARGIN) + 5, sectionHeight);  // Make Dynamic base on quality claims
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

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(discountAmount));
        contentStream.endText();

        yPosition -= 12;

        // Calculated subtotal
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(subtotalAfterDiscount));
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

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 250, yPosition);
        contentStream.showText(formatNumber(retentionChargesPercentage));
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(retentionAmount));
        contentStream.endText();

        yPosition -= 12;

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(amountAfterRetention));
        contentStream.endText();

        return yPosition - 5;
    }

    /**
     * drawQualityClaimSection - Draws quality claim details
     */
    private float drawQualityClaimSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                          InboundingDTO dto, BigDecimal qualityClaimAmount) throws Exception {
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

        // Available width for claim text: from (leftX + 100) to rightX
        float claimTextMaxWidth = rightX - (leftX + 100); // ~310 points

        if (dto.getClaims() != null) {
            for (Claims claim : dto.getClaims()) {
                if (claim.getClaimType().equalsIgnoreCase("netWeight"))
                    continue;
                String claimText = claim.getClaimType() + " " + claim.getClaimDescription() + " " + claim.getClaimAmount();

                // Calculate actual text width
                float textWidth = font.getStringWidth(claimText) / 1000 * SMALL_FONT_SIZE;

                // Truncate if text is too long
                if (textWidth > claimTextMaxWidth) {
                    // Truncate and add ellipsis
                    while (textWidth > claimTextMaxWidth - 20 && claimText.length() > 3) {
                        claimText = claimText.substring(0, claimText.length() - 1);
                        textWidth = font.getStringWidth(claimText + "...") / 1000 * SMALL_FONT_SIZE;
                    }
                    claimText = claimText + "...";
                }

                contentStream.beginText();
                contentStream.newLineAtOffset(leftX + 100, yPosition);
                contentStream.showText(claimText);
                contentStream.endText();

                yPosition -= 10;
            }
        }

        contentStream.setFont(font, NORMAL_FONT_SIZE);

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(qualityClaimAmount));
        contentStream.endText();

        return yPosition - 8;
    }

    /**
     * drawDeductionsSection - Draws freight and other deductions
     */
    private float drawDeductionsSection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                        InboundingDTO dto, BigDecimal amountAfterQualityClaim,
                                        BigDecimal freightPaidByUs, BigDecimal unloadingCharges,
                                        BigDecimal rtgsAndOtherCharges) throws Exception {
        contentStream.setFont(font, NORMAL_FONT_SIZE);
        float leftX = MARGIN + 5;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(amountAfterQualityClaim));
        contentStream.endText();

        yPosition -= 12;

        // Less: Freight Paid By Us
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Less :  Freight Paid By Us");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs.");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(freightPaidByUs));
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

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(unloadingCharges));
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

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(rtgsAndOtherCharges));
        contentStream.endText();

        return yPosition - 8;
    }

    /**
     * drawFinalAmounts - Draws TDS and final amounts
     */
    private float drawFinalAmounts(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                   InboundingDTO dto, double tdsPercentage, BigDecimal tdsAmount,
                                   BigDecimal amountAfterDeductions, BigDecimal finalAmountPayable) throws Exception {
        float sectionHeight = 15;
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
        contentStream.showText("");
        contentStream.endText();

        yPosition -= 12;

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(tdsPercentage + " %");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        if (dto.isTdsApplicable())
            contentStream.showText(formatNumber(tdsAmount));
        else
            contentStream.showText("");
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

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        contentStream.showText("Rs");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX + 40, yPosition);
        contentStream.showText(formatNumber(amountAfterDeductions));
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

        yPosition -= 2;

        yPosition -= 14;

        // Net Amount Payable
        contentStream.setFont(font, HEADER_TWO_FONT_SIZE);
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
        contentStream.showText(formatNumber(finalAmountPayable));
        contentStream.endText();

        return yPosition;
    }

    /**
     * drawSummarySection - Draws the summary section at bottom
     */
    private void drawSummarySection(PDPageContentStream contentStream, PDType0Font font, float yPosition,
                                    InboundingDTO dto, BigDecimal grossAmount) throws Exception {
        float sectionHeight = 76;
        float rightX = PAGE_WIDTH - MARGIN - 100;

        // Draw border
        contentStream.setStrokingColor(Color.BLACK);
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
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Total W.P");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        contentStream.showText(formatNumber(grossAmount));
        contentStream.endText();

        yPosition -= 12;

        // Freight
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX, yPosition);
        contentStream.showText("Freight");
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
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
        contentStream.showText(formatNumber(grossAmount));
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
        rightX = PAGE_WIDTH / 2 + 20;
        contentStream.beginText();
        contentStream.newLineAtOffset(rightX, yPosition);
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            contentStream.showText("RTGS -  " + Objects.requireNonNullElse(dto.getShipment().getSupplierResponse().getIfscCode(), "N/A"));
        } else {
            contentStream.showText("RTGS -  ");
        }
        contentStream.endText();

        yPosition -= 15;
        contentStream.setFont(font, SMALL_FONT_SIZE);
        contentStream.beginText();
        contentStream.newLineAtOffset(leftX + 150, yPosition);
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            String AccountInfo = "A/c -" + Objects.requireNonNullElse(dto.getShipment().getSupplierResponse().getAccountNumber(), "N/A") + "," +
                    Objects.requireNonNullElse(dto.getShipment().getSupplierResponse().getBankBranch(), "N/A") + ", " +
                    Objects.requireNonNullElse(dto.getShipment().getSupplierResponse().getBankAddress(), "N/A") + " , " +
                    Objects.requireNonNullElse(dto.getShipment().getSupplierResponse().getBankName(), "N/A") + " (India)";
            contentStream.showText(AccountInfo);
        } else {
            contentStream.showText("A/c -");
//            contentStream.showText("A/c -5920993613263,ZERO ROAD-BR, ALLAHABAD , HDFC Bank (India)");
        }
        contentStream.endText();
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

    // ==================== Receipt Number Generation ====================

    /**
     * buildReceiptNumber
     *
     * Returns the receipt number for the given inbound record.
     * <ul>
     *   <li>If the entity already has an {@code invoiceNumber} stored, that value is returned unchanged
     *       (idempotent – re-printing the same PDF never advances the counter).</li>
     *   <li>Otherwise, the next sequential number is computed from the latest existing invoice number
     *       in the current financial year, persisted on the entity, and returned.</li>
     * </ul>
     *
     * <b>Format:</b> {@code {prefix}{YY}/{NNNN}}
     * <ul>
     *   <li>{@code prefix} – configurable via {@code ReceiptInformation.paymentSequence}
     *                         (e.g. {@code "SAP/NW/PA"}); falls back to {@code "SAP/NW/PA"}</li>
     *   <li>{@code YY}     – 2-digit <em>end</em> year of the financial year (Apr–Mar);
     *                         e.g. {@code 27} for FY 2026-27</li>
     *   <li>{@code NNNN}   – 4-digit zero-padded sequence, resets to {@code 0001} each FY</li>
     * </ul>
     *
     * @param inboundingDTO the current inbound record
     * @param prefix        receipt number prefix from {@code ReceiptInformation.paymentSequence}
     */
    private String buildReceiptNumber(InboundingDTO inboundingDTO, String prefix) {
        // Use already-persisted number if present (idempotent re-print)
        if (inboundingDTO.invoiceNumber != null && !inboundingDTO.invoiceNumber.isBlank()) {
            return inboundingDTO.invoiceNumber;
        }

        // Reference date: prefer payment completion time, then creation time
        LocalDateTime refDate = inboundingDTO.getPaymentCompletionTime() != null
                ? inboundingDTO.getPaymentCompletionTime()
                : (inboundingDTO.getCreatedAt() != null ? inboundingDTO.getCreatedAt() : LocalDateTime.now());

        InboundDetails latestInvoice = getLatestInvoiceNumberForFY(refDate);
        String receiptNumber = invoiceIdGenerate(inboundingDTO, latestInvoice, prefix);

        // Persist on the entity (only if not yet assigned to avoid race-condition overwrites)
        if (inboundingDTO.getId() != null) {
            inboundDetailsRepo.findById(inboundingDTO.getId()).ifPresent(detail -> {
                if (detail.getInvoiceNumber() == null || detail.getInvoiceNumber().isBlank()) {
                    detail.setInvoiceNumber(receiptNumber);
                    inboundDetailsRepo.save(detail);
                }
            });
        }

        return receiptNumber;
    }

    /**
     * invoiceIdGenerate
     *
     * Computes the next receipt number in format {@code {prefix}{YY}/{NNNN}}.
     *
     * @param inboundingDTO  the current inbound record (used for the reference date)
     * @param latestInvoice  the most-recently-numbered record in the same FY, or {@code null}
     * @param prefix         receipt prefix from {@code ReceiptInformation.paymentSequence}
     *                       (e.g. {@code "SAP/NW/PA"})
     * @return generated receipt number string, e.g. {@code SAP/NW/PA27/0001}
     */
    private String invoiceIdGenerate(InboundingDTO inboundingDTO, InboundDetails latestInvoice, String prefix) {
        LocalDateTime dateTime = inboundingDTO.getPaymentCompletionTime() != null
                ? inboundingDTO.getPaymentCompletionTime()
                : (inboundingDTO.getCreatedAt() != null ? inboundingDTO.getCreatedAt() : LocalDateTime.now());

        int year = dateTime.getYear();
        int month = dateTime.getMonthValue();

        // Financial year end year: April onwards → current year + 1; Jan-Mar → current year
        int endYear = (month >= Month.APRIL.getValue()) ? year + 1 : year;
        String fyEndYY = String.format("%02d", endYear % 100);  // e.g. "27" for FY 2026-27

        long sequenceNumber;
        if (latestInvoice == null
                || latestInvoice.getInvoiceNumber() == null
                || latestInvoice.getInvoiceNumber().isBlank()) {
            sequenceNumber = 1;
        } else {
            // Extract the trailing 4-digit sequence regardless of prefix, e.g. ".../0005" → 5
            Matcher matcher = Pattern.compile("/(\\d{1,9})$").matcher(latestInvoice.getInvoiceNumber());
            sequenceNumber = matcher.find() ? Long.parseLong(matcher.group(1)) + 1 : 1;
        }

        // Format: {prefix}{YY}/{NNNN}  e.g.  SAP/NW/PA27/0001
        return String.format("%s%s/%04d", prefix, fyEndYY, sequenceNumber);
    }

    /**
     * getLatestInvoiceNumberForFY
     *
     * Fetches the {@link InboundDetails} record that carries the highest (latest) invoice number
     * within the financial year that contains {@code requestDate}.
     *
     * @param requestDate  any date within the target financial year
     * @return the record with the highest invoice number, or {@code null} if none exists yet
     */
    private InboundDetails getLatestInvoiceNumberForFY(LocalDateTime requestDate) {
        int year = requestDate.getYear();
        int month = requestDate.getMonthValue();

        // FY starts in April; determine start year of the FY
        int startYear = (month >= Month.APRIL.getValue()) ? year : year - 1;

        LocalDateTime fromDate = LocalDate.of(startYear, Month.APRIL, 1).atStartOfDay();
        LocalDateTime endDate = LocalDate.of(startYear + 1, Month.MARCH, 31).atTime(LocalTime.MAX);

        return inboundDetailsRepo.findLatestInvoiceNumberByFinancialYear(fromDate, endDate).orElse(null);
    }
}
