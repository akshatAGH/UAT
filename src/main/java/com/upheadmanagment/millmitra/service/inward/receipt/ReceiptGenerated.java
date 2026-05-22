/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.inward.receipt;

import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.claims.Claims;
import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.settings.purchase.ReceiptInformation;
import com.upheadmanagment.millmitra.enums.purchase.ReceiptType;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReceiptGenerated extends BaseService {

    // Page dimensions
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float MARGIN = 40;
    // Font sizes
    private static final int HEADER_FONT_SIZE = 11;
    private static final int NORMAL_FONT_SIZE = 8;
    private static final int SMALL_FONT_SIZE = 7;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ReceiptInformationRepository receiptInformationRepository;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private FeatureSource featureSource;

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
                String prefix = (receiptInformation.getPaymentSequence() != null
                        && !receiptInformation.getPaymentSequence().isBlank())
                        ? receiptInformation.getPaymentSequence()
                        : "SAP/NW/PA";
                String receiptNumber = buildReceiptNumber(inboundingDTO, prefix);

                // ========== ALL CALCULATIONS CENTRALIZED HERE ==========

                // 1. Weight Calculations
                BigDecimal grossWeight = inboundingDTO.getFinalGrossWeight() != null ? inboundingDTO.getFinalGrossWeight() : BigDecimal.ZERO;
                // less value from system property; calc type driven by feature flag
                BigDecimal deductedWeight;
                if (inboundingDTO.getLess() != null) {
                    deductedWeight = inboundingDTO.getLess().setScale(0, RoundingMode.HALF_UP);
                } else if (featureSource.isEnabled("feature.less_calculation.on_weight")) {
                    // Weight-based: grossWeight × less% / 100
                    deductedWeight = grossWeight.multiply(BigDecimal.valueOf(less))
                            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
                } else {
                    // Amount-based: grossWeight × saudaPrice/100 × less/100
                    BigDecimal saudaPrice = inboundingDTO.getSauda() != null && inboundingDTO.getSauda().getPrice() != null
                            ? inboundingDTO.getSauda().getPrice() : BigDecimal.ZERO;
                    deductedWeight = grossWeight.multiply(saudaPrice)
                            .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(less).divide(BigDecimal.valueOf(100), 5, RoundingMode.HALF_UP))
                            .setScale(0, RoundingMode.HALF_UP);
                }
                BigDecimal netWeight = grossWeight.subtract(deductedWeight);

                // Party weight (supplier's declared) and mill weight (our weighed net weight)
                BigDecimal asPerPartyWeight = (inboundingDTO.getShipment() != null && inboundingDTO.getShipment().getWeight() != null)
                        ? inboundingDTO.getShipment().getWeight() : netWeight;
                BigDecimal asPerUsWeight = (inboundingDTO.getInwardWeight() != null && inboundingDTO.getInwardWeight().getNetWeight() != null)
                        ? inboundingDTO.getInwardWeight().getNetWeight() : asPerPartyWeight;
                // displayNetWeight = 1st wheat weight ± 2nd wheat weight = net mill weight
                BigDecimal displayNetWeight = asPerUsWeight;

                // 2. Rate – sauda rate (base) and effective rate (rateDifference when set)
                BigDecimal ratePerKg = (inboundingDTO.getSauda() != null && inboundingDTO.getSauda().getPrice() != null ?
                        inboundingDTO.getSauda().getPrice() : BigDecimal.ZERO)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                // Effective rate: use rateDifference when provided (per 100g → per kg), else fall back to sauda rate
                BigDecimal diffRatePerKg = ratePerKg;
                if (inboundingDTO.getRateDifference() != null && inboundingDTO.getRateDifference().compareTo(BigDecimal.ZERO) > 0) {
                    diffRatePerKg = inboundingDTO.getRateDifference().divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                }

                // Gross amount = 1st wheat (party weight × effective rate) – basis for discount & TDS
                BigDecimal grossAmount = asPerPartyWeight.multiply(diffRatePerKg).setScale(0, RoundingMode.HALF_UP);

                // 3. Advance Deducted
                BigDecimal advanceDeducted = inboundingDTO.getDeductedPaymentAmount() != null ?
                        inboundingDTO.getDeductedPaymentAmount() : BigDecimal.ZERO;

                // 4. Discount Amount – TRN_DAYS 1% CD, THREE_TO_FOUR_DAYS 2% CD
                SaudaTermEnums.PaymentTerm paymentTerm = inboundingDTO.getSauda() != null
                        && inboundingDTO.getSauda().getSaudaTerm() != null
                        ? inboundingDTO.getSauda().getSaudaTerm().getPaymentTerm() : null;
                int cashDiscountPercent = paymentTerm != null ? paymentTerm.getCashDiscountPercent() : 0;
                BigDecimal discountAmount = cashDiscountPercent > 0
                        ? grossAmount.multiply(BigDecimal.valueOf(cashDiscountPercent))
                                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                // 5. Amount after discount (subtotal)
                BigDecimal subtotalAfterDiscount = grossAmount.subtract(discountAmount);

                // 6. Retention Charges
                BigDecimal retentionChargesPercentage = (inboundingDTO.getSauda() != null
                        && inboundingDTO.getSauda().getSaudaTerm() != null
                        && inboundingDTO.getSauda().getSaudaTerm().getSaudaRetention() != null)
                        ? inboundingDTO.getSauda().getSaudaTerm().getSaudaRetention()
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                BigDecimal retentionAmount = Objects.requireNonNullElse(inboundingDTO.getFinalWeight(), BigDecimal.ZERO)
                        .multiply(retentionChargesPercentage).setScale(0, RoundingMode.HALF_UP);

                // 7. Amount after retention
                BigDecimal amountAfterRetention = subtotalAfterDiscount.subtract(retentionAmount);

                // 8. Quality Claim Amount
                BigDecimal qualityClaimAmount = BigDecimal.ZERO;
                if (inboundingDTO.getClaims() != null) {
                    for (Claims claim : inboundingDTO.getClaims()) {
                        if (claim.getClaimType().equalsIgnoreCase("netWeight"))
                            continue;
                        qualityClaimAmount = qualityClaimAmount.add(BigDecimal.valueOf(claim.getClaimAmount()));
                    }
                }

                qualityClaimAmount = qualityClaimAmount.setScale(0, RoundingMode.HALF_UP);

                // 9. Amount after quality claim
                BigDecimal amountAfterQualityClaim = amountAfterRetention.subtract(qualityClaimAmount);

                // 10. Other charges from DTO
                BigDecimal unloadingCharges = Objects.requireNonNullElse(inboundingDTO.getUnloadingCharge(), BigDecimal.ZERO);
                BigDecimal rtgsAndOtherCharges = Objects.requireNonNullElse(inboundingDTO.getRtgsAmount(), BigDecimal.ZERO);

                // Final Summary Amount (Amount after quality claim + Retention Amount)
                BigDecimal finalSummeryAmount = amountAfterQualityClaim.add(retentionAmount);

                // 12. TDS Calculation
                double tdsPercentage = 0D;
                if (inboundingDTO.getShipment() != null
                        && inboundingDTO.getShipment().getSupplierResponse() != null
                        && inboundingDTO.getShipment().getSupplierResponse().getTdsPercentage() != null) {
                    tdsPercentage = inboundingDTO.getShipment().getSupplierResponse().getTdsPercentage();
                }
                BigDecimal tdsAmount = finalSummeryAmount
                        .multiply(BigDecimal.valueOf(tdsPercentage))
                        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);

                // 13. Final Amount Payable calculated internally from line items

                drawPaymentAdviceDocument(contentStream, unicodeFont, inboundingDTO, receiptInformation,
                        receiptNumber, netWeight, displayNetWeight, ratePerKg,
                        advanceDeducted, discountAmount, retentionAmount,
                        unloadingCharges, rtgsAndOtherCharges, tdsPercentage, tdsAmount);
            }

            document.save(outputStream);
            return outputStream.toByteArray();

        } catch (Exception e) {
            log.error("Error generating payment advice PDF", e);
            throw new AppException(massagesUtil.languageProcess("global.pdf.error", null));
        }
    }

    private void drawPaymentAdviceDocument(PDPageContentStream contentStream, PDType0Font font,
                                           InboundingDTO dto, ReceiptInformation receiptInformation,
                                           String receiptNumber,
                                           BigDecimal netWeight,
                                           BigDecimal displayNetWeight,
                                           BigDecimal ratePerKg,
                                           BigDecimal advanceDeducted, BigDecimal discountAmount,
                                           BigDecimal retentionAmount,
                                           BigDecimal unloadingCharges, BigDecimal rtgsAndOtherCharges,
                                           double tdsPercentage, BigDecimal tdsAmount) throws Exception {
        float left = MARGIN;
        float right = PAGE_WIDTH - MARGIN;
        float width = right - left;

        float y = PAGE_HEIGHT - 26;
        drawCenteredText(contentStream, font, HEADER_FONT_SIZE + 1, (left + right) / 2, y, "PAYMENT ADVICE");
        drawText(contentStream, font, SMALL_FONT_SIZE, right - 2, y, "(Original)", true, 70);
        y -= 10;

        float headerHeight = 205;
        float headerTop = y;
        float headerBottom = headerTop - headerHeight;
        float splitX = left + (width * 0.57f);

        contentStream.addRect(left, headerBottom, width, headerHeight);
        contentStream.stroke();
        drawLine(contentStream, splitX, headerBottom, splitX, headerTop);

        drawHeaderLeftBlock(contentStream, font, dto, receiptInformation, left, splitX, headerTop, headerBottom);
        drawHeaderRightBlock(contentStream, font, dto, receiptNumber, splitX, right, headerTop, headerBottom);

        y = headerBottom - 8;

        List<AdviceLineItem> lineItems = buildLineItems(dto, netWeight, ratePerKg,
                advanceDeducted, discountAmount, retentionAmount,
                unloadingCharges, rtgsAndOtherCharges, tdsAmount);

        // Recalculate final amount safely from visual line items
        BigDecimal localFinalAmount = BigDecimal.ZERO;
        for (AdviceLineItem item : lineItems) {
            if (item.amount() != null) {
                localFinalAmount = localFinalAmount.add(item.amount());
            }
        }

        // displayNetWeight = 1st wheat weight ± 2nd wheat weight (net total shown in table)
        float tableBottom = drawItemsTable(contentStream, font, lineItems, displayNetWeight, localFinalAmount,
                left, right, y);

        drawAmountAndFooter(contentStream, font, dto, receiptInformation, tableBottom, left, right,
                localFinalAmount, displayNetWeight, ratePerKg, tdsPercentage);
    }

    private void drawHeaderLeftBlock(PDPageContentStream contentStream, PDType0Font font, InboundingDTO dto,
                                     ReceiptInformation receiptInformation, float left, float splitX,
                                     float top, float bottom) throws Exception {
        float blockHeight = (top - bottom) / 3f;
        float y1 = top - blockHeight;
        float y2 = y1 - blockHeight;

        drawLine(contentStream, left, y1, splitX, y1);
        drawLine(contentStream, left, y2, splitX, y2);

        float textLeft = left + 4;
        float textWidth = splitX - left - 8;
        float y = top - 8;

        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                safe(receiptInformation.getCompanyName()) + " (Unit Shyam Agro Products)", false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "Factory: " + safe(receiptInformation.getDispatchFrom()), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "Corp Office: " + safe(receiptInformation.getCorpOffice()), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "FSSAI NO: " + safe(receiptInformation.getFssaiNumber()), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "GSTIN/UIN: " + safe(receiptInformation.getGstinUin()), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "State Name: " + safe(receiptInformation.getStateName()) + ", Code: " + safe(receiptInformation.getStateCode()), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "Email: " + safe(receiptInformation.getEmail()), false, textWidth);

        y = y1 - 8;
        drawText(contentStream, font, SMALL_FONT_SIZE + 1, textLeft, y, "Consignee (Ship to)", false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                safe(receiptInformation.getCompanyName()) + " (Unit Shyam Agro Products)", false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "Factory: " + safe(receiptInformation.getDispatchFrom()), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "PAN/IT No: " + safe(getPan(dto)), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "State Name: " + safe(receiptInformation.getStateName()) + ", Code: " + safe(receiptInformation.getStateCode()), false, textWidth);

        y = y2 - 8;
        drawText(contentStream, font, SMALL_FONT_SIZE + 1, textLeft, y, "Supplier (Bill from)", false, textWidth);
        y -= 8;
        drawText(contentStream, font, NORMAL_FONT_SIZE, textLeft, y, safe(getSupplierName(dto)), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y, safe(getSupplierAddress(dto)), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "GSTIN/UIN: " + safe(getSupplierGstin(dto)), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "PAN/IT No: " + safe(getPan(dto)), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "State Name: " + safe(getSupplierState(dto)), false, textWidth);
        y -= 8;
        drawText(contentStream, font, SMALL_FONT_SIZE, textLeft, y,
                "Contact: " + safe(getSupplierContact(dto)), false, textWidth);
    }

    private void drawHeaderRightBlock(PDPageContentStream contentStream, PDType0Font font, InboundingDTO dto,
                                      String receiptNumber,
                                      float splitX, float right, float top, float bottom) throws Exception {
        float middleX = splitX + ((right - splitX) * 0.50f);
        drawLine(contentStream, middleX, bottom, middleX, top);

        float rowHeight = 22f;
        float y = top;
        for (int i = 0; i < 7; i++) {
            y -= rowHeight;
            drawLine(contentStream, splitX, y, right, y);
        }
        // Removed lines for Terms of Delivery and Broker


        LocalDateTime invoiceDate = dto.getShipment() != null && dto.getShipment().getInvoiceDate() != null
                ? dto.getShipment().getInvoiceDate() : dto.getCreatedAt();
        String dateStr = formatDate(invoiceDate);
        String supplierInvoice = dto.getShipment() != null ? safe(dto.getShipment().getInvoiceNumber()) : "";
        String supplierInvoiceDate = formatDate(invoiceDate);
        String buyerOrderNo = safe(receiptNumber);
        String truckNumber = dto.getShipment() != null ? safe(dto.getShipment().getTruckNumber()) : "";
        String form9R = safe(dto.getForm9R());
        String form9RDate = formatDate(dto.getForm9RDate());
        String form5R = safe(dto.getForm5R());
        String form5RDate = formatDate(dto.getForm5RDate());
        String biltyNo = safe(dto.getBiltyNo());

        float l = splitX + 3;
        float r = right - 3;

        drawCellLabelValue(contentStream, font, l, middleX - 2, top - 6, "Invoice No.", receiptNumber);
        drawCellLabelValue(contentStream, font, middleX + 2, r, top - 6, "Dated", dateStr);

        drawCellLabelValue(contentStream, font, l, middleX - 2, top - 28, "Mode/Terms of Payment", "21 Days");
        drawCellLabelValue(contentStream, font, middleX + 2, r, top - 28, "Other References", "");

        drawCellLabelValue(contentStream, font, l, middleX - 2, top - 50,
                "Supplier Invoice No. & Date", supplierInvoice + "  dt. " + supplierInvoiceDate);
        drawCellLabelValue(contentStream, font, middleX + 2, r, top - 50, "Dated", supplierInvoiceDate);

        drawCellLabelValue(contentStream, font, l, middleX - 2, top - 72, "Buyer's Order No.", buyerOrderNo);
        drawCellLabelValue(contentStream, font, middleX + 2, r, top - 72, "Dated", dateStr);

        drawCellLabelValue(contentStream, font, l, middleX - 2, top - 94, "9R No.", form9R);
        drawCellLabelValue(contentStream, font, middleX + 2, r, top - 94, "9R Dt.", form9RDate);

        drawCellLabelValue(contentStream, font, l, middleX - 2, top - 116, "5R No.", form5R);
        drawCellLabelValue(contentStream, font, middleX + 2, r, top - 116, "5R Dt.", form5RDate);

        drawCellLabelValue(contentStream, font, l, middleX - 2, top - 138, "Bill of Lading/LR-RR No.", biltyNo);
        drawCellLabelValue(contentStream, font, middleX + 2, r, top - 138, "Motor Vehicle No.", truckNumber);

        // Removed Terms of Delivery and Broker sections to clean up the right block
    }

    private float drawItemsTable(PDPageContentStream contentStream, PDType0Font font,
                                 List<AdviceLineItem> lineItems, BigDecimal netWeight,
                                 BigDecimal finalAmountPayable, float left, float right,
                                 float top) throws Exception {
        float headerHeight = 20;
        int minRows = 9;
        int dataRows = Math.max(minRows, lineItems.size());
        float rowHeight = 18;
        float itemPadding = 10; // extra space below the header line before first item
        float tableHeight = headerHeight + itemPadding + (rowHeight * dataRows) + rowHeight;
        float bottom = top - tableHeight;

        contentStream.addRect(left, bottom, right - left, tableHeight);
        contentStream.stroke();

        float c1 = left + 25;
        float c2 = c1 + 45;
        float c3 = c2 + 180;
        float c4 = c3 + 55;
        float c5 = c4 + 75;
        float c6 = c5 + 65; // Combined Rate per column

        drawLine(contentStream, c1, bottom, c1, top);
        drawLine(contentStream, c2, bottom, c2, top);
        drawLine(contentStream, c3, bottom, c3, top);
        drawLine(contentStream, c4, bottom, c4, top);
        drawLine(contentStream, c5, bottom, c5, top);
        drawLine(contentStream, c6, bottom, c6, top);
        drawLine(contentStream, left, bottom, left, top);   // Left outer border
        drawLine(contentStream, right, bottom, right, top); // Right outer border

        float headerY = top - headerHeight;
        drawLine(contentStream, left, top, right, top);      // Top outer border
        drawLine(contentStream, left, headerY, right, headerY);
        drawLine(contentStream, left, bottom, right, bottom); // Bottom outer border

        // Header labels — centered vertically inside headerHeight
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (left + c1) / 2, top - 13, "Sl");
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (c1 + c2) / 2, top - 8, "No. & Kind");
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (c1 + c2) / 2, top - 15, "of Pkgs.");
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (c2 + c3) / 2, top - 13, "Description of Goods");
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (c3 + c4) / 2, top - 13, "HSN/SAC");
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (c4 + c5) / 2, top - 13, "Quantity");
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (c5 + c6) / 2, top - 13, "Rate per");
        drawCenteredText(contentStream, font, SMALL_FONT_SIZE, (c6 + right) / 2, top - 13, "Amount");

        // Items — start after header + padding
        float y = headerY - itemPadding;
        for (int i = 0; i < dataRows; i++) {
            y -= rowHeight;
            float textY = y + (rowHeight / 2f) - 3; // vertically center text in row

            AdviceLineItem row = i < lineItems.size() ? lineItems.get(i) : null;
            if (row != null) {
                drawText(contentStream, font, SMALL_FONT_SIZE, left + 3, textY, String.valueOf(i + 1), false, c1 - left - 6);
                drawText(contentStream, font, SMALL_FONT_SIZE, c1 + 2, textY, row.kind(), false, c2 - c1 - 4);
                drawText(contentStream, font, NORMAL_FONT_SIZE, c2 + 2, textY, row.description(), false, c3 - c2 - 4);
                drawText(contentStream, font, SMALL_FONT_SIZE, c3 + 2, textY, row.hsn(), false, c4 - c3 - 4);
                drawText(contentStream, font, SMALL_FONT_SIZE, c4 + 2, textY, row.quantity(), false, c5 - c4 - 4);

                String ratePer = !row.rate().isEmpty() ? row.rate() + " / " + row.per() : "";
                drawText(contentStream, font, SMALL_FONT_SIZE, c5 + 2, textY, ratePer, false, c6 - c5 - 4);

                BigDecimal displayAmount = row.amount() != null ? row.amount().abs() : BigDecimal.ZERO;
                drawText(contentStream, font, NORMAL_FONT_SIZE, right - 3, textY, formatNumber(displayAmount), true, right - c6 - 6);
            }
        }

        // Total row — y is now the top of the total row cell
        drawLine(contentStream, left, y, right, y); // separator above total row
        float totalTextY = y - (rowHeight / 2f) - 1; // vertically center in total row
        drawText(contentStream, font, NORMAL_FONT_SIZE, c2 + 2, totalTextY, "Total", false, c3 - c2 - 4);
        drawText(contentStream, font, NORMAL_FONT_SIZE, c4 + 2, totalTextY, formatWeight(netWeight) + " KG", false, c5 - c4 - 4);
        drawText(contentStream, font, HEADER_FONT_SIZE, right - 3, totalTextY, formatNumber(finalAmountPayable), true, right - c6 - 6);

        return bottom;
    }

    private void drawAmountAndFooter(PDPageContentStream contentStream, PDType0Font font, InboundingDTO dto,
                                     ReceiptInformation receiptInformation, float tableBottom,
                                     float left, float right, BigDecimal finalAmountPayable,
                                     BigDecimal netWeight, BigDecimal ratePerKg,
                                     double tdsPercentage) throws Exception {
        float y = tableBottom;

        float wordsTop = y;
        float wordsBottom = wordsTop - 34;
        contentStream.addRect(left, wordsBottom, right - left, wordsTop - wordsBottom);
        contentStream.stroke();
        drawText(contentStream, font, SMALL_FONT_SIZE, left + 3, wordsTop - 10, "Amount Chargeable (in words)", false, 180);
        drawText(contentStream, font, HEADER_FONT_SIZE, left + 3, wordsTop - 24,
                convertAmountToWords(finalAmountPayable), false, right - left - 8);

        y = wordsBottom;

        float taxableTop = y;
        float taxableBottom = taxableTop - 36;
        contentStream.addRect(left, taxableBottom, right - left, taxableTop - taxableBottom);
        contentStream.stroke();
        float taxableSplit = right - 140;
        drawLine(contentStream, taxableSplit, taxableBottom, taxableSplit, taxableTop);
        drawLine(contentStream, taxableSplit, taxableTop - 18, right, taxableTop - 18);
        drawText(contentStream, font, SMALL_FONT_SIZE, taxableSplit + 2, taxableTop - 8, "Taxable", false, 60);
        drawText(contentStream, font, SMALL_FONT_SIZE, taxableSplit + 2, taxableTop - 14, "Value", false, 60);
        drawText(contentStream, font, NORMAL_FONT_SIZE, right - 3, taxableTop - 14, formatNumber(finalAmountPayable), true, 120);
        drawText(contentStream, font, HEADER_FONT_SIZE, taxableSplit + 2, taxableBottom + 8, "Total:", false, 60);
        drawText(contentStream, font, HEADER_FONT_SIZE, right - 3, taxableBottom + 8, formatNumber(finalAmountPayable), true, 120);

        y = taxableBottom;

        float taxWordsTop = y;
        float taxWordsBottom = taxWordsTop - 18;
        contentStream.addRect(left, taxWordsBottom, right - left, taxWordsTop - taxWordsBottom);
        contentStream.stroke();
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 3, taxWordsTop - 12, "Tax Amount (in words): NIL", false, right - left - 8);

        y = taxWordsBottom;

        // Resolve best available QC report (final > intermediate > initial) for dynamic values
        com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckReportDTO bestQcReport =
                dto.getFinalQualityCheckReport() != null ? dto.getFinalQualityCheckReport()
                : dto.getIntermediateQualityCheckReport() != null ? dto.getIntermediateQualityCheckReport()
                : dto.getInitialQualityCheckReport();

        Map<String, String> dynamicQcValues = null;
        if (featureSource.isEnabled("feature.purchase_qc.dynamic_value.enabled")
                && bestQcReport != null
                && bestQcReport.getDynamicValues() != null
                && !bestQcReport.getDynamicValues().isEmpty()) {
            dynamicQcValues = bestQcReport.getDynamicValues().entrySet().stream()
                    .filter(e -> e.getValue() != null)
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                            (a, b) -> a, LinkedHashMap::new));
        }

        int extraDynamicLines = (dynamicQcValues != null) ? dynamicQcValues.size() : 0;
        float remarksHeight = 64 + (extraDynamicLines * 12f);

        float remarksTop = y;
        float remarksBottom = remarksTop - remarksHeight;
        contentStream.addRect(left, remarksBottom, right - left, remarksTop - remarksBottom);
        contentStream.stroke();
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 3, remarksTop - 12, "Remarks:", false, right - left - 8);
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 3, remarksTop - 24,
                "BEING " + formatWeight(netWeight) + " KG. WHEAT PURCHASED @ " + formatNumber(ratePerKg) + "/-", false, right - left - 8);
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 3, remarksTop - 36,
                "Company's GSTIN/UIN : " + safe(receiptInformation.getGstinUin()), false, right - left - 8);
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 3, remarksTop - 48,
                "Buyer's PAN       : " + safe(getPan(dto)) + "   (TDS " + formatNumber(BigDecimal.valueOf(tdsPercentage)) + "%)", false, right - left - 8);

        if (dynamicQcValues != null) {
            float lineY = remarksTop - 60;
            for (Map.Entry<String, String> entry : dynamicQcValues.entrySet()) {
                drawText(contentStream, font, NORMAL_FONT_SIZE, left + 3, lineY,
                        entry.getKey() + " : " + entry.getValue(), false, right - left - 8);
                lineY -= 12;
            }
        }

        y = remarksBottom;

        float signTop = y;
        float signBottom = signTop - 62;
        contentStream.addRect(left + 280, signBottom, right - (left + 280), signTop - signBottom);
        contentStream.stroke();
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 284, signTop - 14,
                "for " + safe(receiptInformation.getCompanyName()) + " (Unit Shyam Agro Products)", false, right - left - 288);
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 288, signBottom + 10, "Prepared by", false, 90);
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 382, signBottom + 10, "Verified by", false, 90);
        drawText(contentStream, font, NORMAL_FONT_SIZE, left + 476, signBottom + 10, "Authorised Signatory", false, 110);

        drawCenteredText(contentStream, font, HEADER_FONT_SIZE, (left + right) / 2, signBottom - 10,
                "SUBJECT TO PRAYAGRAJ JURISDICTION");
    }

    private List<AdviceLineItem> buildLineItems(InboundingDTO dto,
                                                BigDecimal netWeight,
                                                BigDecimal ratePerKg,
                                                BigDecimal advanceDeducted,
                                                BigDecimal discountAmount,
                                                BigDecimal retentionAmount,
                                                BigDecimal unloadingCharges,
                                                BigDecimal rtgsAndOtherCharges,
                                                BigDecimal tdsAmount) {
        List<AdviceLineItem> items = new ArrayList<>();

        String bags = dto.getShipment() != null && dto.getShipment().getBags() != null
                ? dto.getShipment().getBags() + " BAG" : "";

        BigDecimal asPerPartyWeight = dto.getShipment() != null && dto.getShipment().getWeight() != null
                ? dto.getShipment().getWeight() : netWeight;

        BigDecimal asPerUsWeight = dto.getInwardWeight() != null && dto.getInwardWeight().getNetWeight() != null
                ? dto.getInwardWeight().getNetWeight() : asPerPartyWeight;

        // Effective rate for 1st WHEAT: rateDifference (per 100g → per kg) if set, else sauda rate
        BigDecimal diffRatePerKg = ratePerKg;
        if (dto.getRateDifference() != null && dto.getRateDifference().compareTo(BigDecimal.ZERO) > 0) {
            diffRatePerKg = dto.getRateDifference().divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }

        // 1st WHEAT: party weight at effective rate (rateDifference when set, else sauda rate)
        BigDecimal partyWeightAmount = asPerPartyWeight.multiply(diffRatePerKg).setScale(0, RoundingMode.HALF_UP);
        items.add(new AdviceLineItem(
                bags,
                "WHEAT",
                "11010000",
                formatWeight(asPerPartyWeight) + " KG",
                formatNumber(diffRatePerKg),
                "KG",
                partyWeightAmount
        ));


        // 2nd WHEAT: weight difference at sauda rate (ratePerKg)
        // Only display and affect calculation when partyWeight > millWeight (asPerPartyWeight - asPerUsWeight > 0)
        BigDecimal weightDifference = asPerUsWeight.subtract(asPerPartyWeight);
        if (asPerPartyWeight.subtract(asPerUsWeight).compareTo(BigDecimal.ZERO) > 0) {
            // weightDifference is always negative here (mill weighed less than party declared)
            BigDecimal diffAmount = weightDifference.multiply(ratePerKg).setScale(0, RoundingMode.HALF_UP);

            String qtyStr = "(-" + formatWeight(weightDifference.abs()) + " KG)";

            items.add(new AdviceLineItem(
                    "",
                    "WHEAT",
                    "11010000",
                    qtyStr,
                    formatNumber(ratePerKg),
                    "KG",
                    diffAmount
            ));
        }

        if (dto.getLess() != null && dto.getLess().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal lessAmount = dto.getLess().setScale(0, RoundingMode.HALF_UP);
            items.add(new AdviceLineItem(
                    "",
                    "DHALATA WHEAT",
                    "11010000",
                    "",
                    "",
                    "KG",
                    lessAmount.negate()
            ));
        }

        if (dto.getAdditionalDeduction() != null && dto.getAdditionalDeduction().compareTo(BigDecimal.ZERO) > 0) {
            items.add(new AdviceLineItem("", "OTHER DEDUCTION WHEAT", "11010000", "", "", "", dto.getAdditionalDeduction().negate()));
        }

        if (dto.getRateDifference() != null && dto.getRateDifference().compareTo(BigDecimal.ZERO) > 0) {
            // diffRatePerKg > ratePerKg  → rdAmount is negative  → reduces total
            // diffRatePerKg < ratePerKg  → rdAmount is positive  → increases total
            BigDecimal rdAmount = ratePerKg.subtract(diffRatePerKg).multiply(asPerPartyWeight).setScale(0, RoundingMode.HALF_UP);
            if (rdAmount.compareTo(BigDecimal.ZERO) != 0) {
                items.add(new AdviceLineItem("", "RATE DIFFRENCE WHEAT", "11010000", "", "", "", rdAmount));
            }
        }
        if (discountAmount.compareTo(BigDecimal.ZERO) > 0) {
            items.add(new AdviceLineItem("", "DISCOUNT ON WHEAT", "11010000", "", "", "", discountAmount.negate()));
        }
        if (retentionAmount.compareTo(BigDecimal.ZERO) > 0) {
            items.add(new AdviceLineItem("", "SOUDA RETENTION CHARGE", "11010000", "", "", "", retentionAmount.negate()));
        }

        java.util.Map<String, BigDecimal> groupedClaims = new java.util.LinkedHashMap<>();
        if (dto.getClaims() != null) {
            for (Claims claim : dto.getClaims()) {
                if (claim == null || claim.getClaimType() == null || claim.getClaimType().equalsIgnoreCase("netWeight")) {
                    continue;
                }
                BigDecimal amount = BigDecimal.valueOf(claim.getClaimAmount()).setScale(0, RoundingMode.HALF_UP);
                String mappedDesc = mapClaimToTallyLedger(claim.getClaimType());
                groupedClaims.put(mappedDesc, groupedClaims.getOrDefault(mappedDesc, BigDecimal.ZERO).add(amount));
            }
        }

        for (java.util.Map.Entry<String, BigDecimal> entry : groupedClaims.entrySet()) {
            if (entry.getValue().compareTo(BigDecimal.ZERO) > 0) {
                items.add(new AdviceLineItem("", entry.getKey(), "11010000", "", "", "", entry.getValue().negate()));
            }
        }

        if (unloadingCharges.compareTo(BigDecimal.ZERO) > 0) {
            items.add(new AdviceLineItem("", "PALLEDARI WHEAT", "11010000", "", "", "", unloadingCharges.negate()));
        }
        if (rtgsAndOtherCharges.compareTo(BigDecimal.ZERO) > 0) {
            items.add(new AdviceLineItem("", "RTGS ON WHEAT", "11010000", "", "", "", rtgsAndOtherCharges.negate()));
        }
        if (advanceDeducted.compareTo(BigDecimal.ZERO) > 0) {
            items.add(new AdviceLineItem("", "ADVANCE TO PARTY", "11010000", "", "", "", advanceDeducted.negate()));
        }
        if (dto.isTdsApplicable() && tdsAmount.compareTo(BigDecimal.ZERO) > 0) {
            items.add(new AdviceLineItem("", "TDS ON WHEAT", "11010000", "", "", "", tdsAmount.negate()));
        }

        return items;
    }

    private String mapClaimToTallyLedger(String claimType) {
        if (claimType == null) return "";
        String type = claimType.trim();
        List<String> qualityClaims = List.of("Hector Liter", "Moisture", "Refraction", "Gluten", "Sedimentation Value", "WHEAT QC", "WHEAT SEND", "WHEAT WHEAT QC", "Broken", "Dust");
        List<String> damageClaims = List.of("Danki Damage", "Reza", "Mixed Bags", "Wet Bags", "Plastic Bags");
        List<String> wheatClaims = List.of("Weight Shorage", "Weight Shortage");

        for (String q : qualityClaims) {
            if (q.equalsIgnoreCase(type)) return "QUALITY CLAIM OF WHEAT";
        }
        for (String d : damageClaims) {
            if (d.equalsIgnoreCase(type)) return "DAMAGE JUTE WHEAT";
        }
        for (String w : wheatClaims) {
            if (w.equalsIgnoreCase(type)) return "WHEAT";
        }
        return type.toUpperCase();
    }

    private void drawCellLabelValue(PDPageContentStream contentStream, PDType0Font font,
                                    float left, float right, float y,
                                    String label, String value) throws Exception {
        float width = right - left;
        drawText(contentStream, font, SMALL_FONT_SIZE, left, y, label, false, width);
        drawText(contentStream, font, NORMAL_FONT_SIZE, left, y - 9, value, false, width);
    }

    private void drawText(PDPageContentStream contentStream, PDType0Font font, int fontSize,
                          float x, float y, String text, boolean rightAligned,
                          float maxWidth) throws Exception {
        String renderText = fitText(font, fontSize, safe(text), maxWidth);
        float adjustedX = x;
        if (rightAligned) {
            float textWidth = (font.getStringWidth(renderText) / 1000f) * fontSize;
            adjustedX = x - textWidth;
        }
        contentStream.beginText();
        contentStream.setFont(font, fontSize);
        contentStream.newLineAtOffset(adjustedX, y);
        contentStream.showText(renderText);
        contentStream.endText();
    }

    private void drawCenteredText(PDPageContentStream contentStream, PDType0Font font, int fontSize,
                                  float centerX, float y, String text) throws Exception {
        String renderText = safe(text);
        float textWidth = (font.getStringWidth(renderText) / 1000f) * fontSize;
        drawText(contentStream, font, fontSize, centerX - (textWidth / 2f), y, renderText, false, textWidth + 1);
    }

    private void drawLine(PDPageContentStream contentStream, float x1, float y1,
                          float x2, float y2) throws Exception {
        contentStream.moveTo(x1, y1);
        contentStream.lineTo(x2, y2);
        contentStream.stroke();
    }

    private String fitText(PDType0Font font, int fontSize, String text, float maxWidth) throws Exception {
        if (text.isBlank() || maxWidth <= 0) {
            return "";
        }
        float width = (font.getStringWidth(text) / 1000f) * fontSize;
        if (width <= maxWidth) {
            return text;
        }

        String candidate = text;
        while (!candidate.isEmpty()) {
            String withDots = candidate + "...";
            width = (font.getStringWidth(withDots) / 1000f) * fontSize;
            if (width <= maxWidth) {
                return withDots;
            }
            candidate = candidate.substring(0, candidate.length() - 1);
        }
        return "";
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }


    private String formatDate(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DateTimeFormatter.ofPattern("dd-MMM-yy"));
    }

    private String formatWeight(BigDecimal value) {
        if (value == null) {
            return "0.000";
        }
        DecimalFormat format = new DecimalFormat("#,##0.000");
        return format.format(value);
    }

    private String formatNumber(BigDecimal amount) {
        if (amount == null) {
            return "0.00";
        }
        DecimalFormat df = new DecimalFormat("#,##0.00");
        return df.format(amount);
    }

    private String getSupplierName(InboundingDTO dto) {
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            return safe(dto.getShipment().getSupplierResponse().getName());
        }
        if (dto.getShipment() != null) {
            return safe(dto.getShipment().getSupplier());
        }
        return "";
    }

    private String getSupplierAddress(InboundingDTO dto) {
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            return safe(dto.getShipment().getSupplierResponse().getAddress());
        }
        return "";
    }

    private String getSupplierGstin(InboundingDTO dto) {
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            return safe(dto.getShipment().getSupplierResponse().getTallyPartyLedger());
        }
        return "";
    }

    private String getSupplierState(InboundingDTO dto) {
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            return safe(dto.getShipment().getSupplierResponse().getState());
        }
        return "";
    }

    private String getSupplierContact(InboundingDTO dto) {
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            return safe(dto.getShipment().getSupplierResponse().getContactNumber());
        }
        return "";
    }

    private String getPan(InboundingDTO dto) {
        if (dto.getShipment() != null && dto.getShipment().getSupplierResponse() != null) {
            return safe(dto.getShipment().getSupplierResponse().getPanNumber());
        }
        return "";
    }


    private String convertAmountToWords(BigDecimal amount) {
        long value = amount == null ? 0L : amount.abs().setScale(0, RoundingMode.HALF_UP).longValue();
        if (value == 0) {
            return "INR Zero Only";
        }
        return "INR " + numberToIndianWords(value) + " Only";
    }

    private String numberToIndianWords(long number) {
        if (number == 0) {
            return "Zero";
        }

        String[] units = {"", "Thousand", "Lakh", "Crore", "Arab"};
        StringBuilder result = new StringBuilder();

        int unitIndex = 0;
        while (number > 0) {
            int divisor = (unitIndex == 0) ? 1000 : 100;
            int chunk = (int) (number % divisor);
            if (chunk > 0) {
                String words = convertBelowThousand(chunk);
                if (!units[unitIndex].isEmpty()) {
                    words = words + " " + units[unitIndex];
                }
                result.insert(0, words + " ");
            }
            number = number / divisor;
            unitIndex++;
        }

        return result.toString().trim();
    }

    private String convertBelowThousand(int number) {
        String[] ones = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
                "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
        String[] tens = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};

        StringBuilder text = new StringBuilder();
        if (number >= 100) {
            text.append(ones[number / 100]).append(" Hundred");
            number %= 100;
            if (number > 0) {
                text.append(" ");
            }
        }

        if (number >= 20) {
            text.append(tens[number / 10]);
            number %= 10;
            if (number > 0) {
                text.append(" ").append(ones[number]);
            }
        } else if (number > 0) {
            text.append(ones[number]);
        }

        return text.toString().trim();
    }

    /**
     * buildReceiptNumber
     * <p>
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

        long fyCount = countInvoicesForFY(refDate);
        return invoiceIdGenerate(inboundingDTO, fyCount, prefix);
    }

    // ==================== Receipt Number Generation ====================

    /**
     * invoiceIdGenerate
     * <p>
     * Computes the next receipt number in format {@code {prefix}{YY}/{NNNN}}.
     *
     * @param inboundingDTO the current inbound record (used for the reference date)
     * @param fyCount       total number of records already assigned an invoice number in the current FY
     * @param prefix        receipt prefix from {@code ReceiptInformation.paymentSequence}
     *                      (e.g. {@code "SAP/NW/PA"})
     * @return generated receipt number string, e.g. {@code SAP/NW/PA27/0001}
     */
    private String invoiceIdGenerate(InboundingDTO inboundingDTO, long fyCount, String prefix) {
        LocalDateTime dateTime = inboundingDTO.getPaymentCompletionTime() != null
                ? inboundingDTO.getPaymentCompletionTime()
                : (inboundingDTO.getCreatedAt() != null ? inboundingDTO.getCreatedAt() : LocalDateTime.now());

        int year = dateTime.getYear();
        int month = dateTime.getMonthValue();

        // Financial year end year: April onwards → current year + 1; Jan-Mar → current year
        int endYear = (month >= Month.APRIL.getValue()) ? year + 1 : year;
        String fyEndYY = String.format("%02d", endYear % 100);  // e.g. "27" for FY 2026-27

        // Sequence = total entries already assigned an invoice number in this FY + 1
        long sequenceNumber = fyCount + 1;

        // Format: {prefix}{YY}/{NNNN}  e.g.  SAP/NW/PA27/0001
        return String.format("%s%s/%04d", prefix, fyEndYY, sequenceNumber);
    }

    /**
     * countInvoicesForFY
     * <p>
     * Counts ALL {@link InboundDetails} records (not deleted) within the financial year
     * that contains {@code requestDate}, using COALESCE(payment_completion_time, created_at)
     * so that records without a payment date are still included via their creation date.
     * The next sequence number is {@code count + 1}.
     *
     * @param requestDate any date within the target financial year
     * @return total count of all entries in the FY
     */
    private long countInvoicesForFY(LocalDateTime requestDate) {
        int year = requestDate.getYear();
        int month = requestDate.getMonthValue();

        // FY starts in April; determine start year of the FY
        int startYear = (month >= Month.APRIL.getValue()) ? year : year - 1;

        LocalDateTime fromDate = LocalDate.of(startYear, Month.APRIL, 1).atStartOfDay();
        LocalDateTime endDate = LocalDate.of(startYear + 1, Month.MARCH, 31).atTime(LocalTime.MAX);

        return inboundDetailsRepo.countInvoicesInFinancialYear(fromDate, endDate);
    }

    private record AdviceLineItem(String kind, String description, String hsn,
                                  String quantity, String rate, String per,
                                  BigDecimal amount) {
    }
}
