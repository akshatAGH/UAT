/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.other;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.inward.*;
import com.upheadmanagment.millmitra.dto.request_response.notification.Attachment;
import com.upheadmanagment.millmitra.dto.request_response.challan.DeliveryChallanDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.*;
import com.upheadmanagment.millmitra.dto.request_response.inventory.*;
import com.upheadmanagment.millmitra.dto.request_response.inventory.record.InventoryProductSpec;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.*;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDetailsDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.BagDetailsDTO;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.enums.sales.DispatchType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.helper.UserForSchedule;
import com.upheadmanagment.millmitra.repository.inventory.GodownRepo;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.dispatch.DispatchDeliveryService;
import com.upheadmanagment.millmitra.service.inventory.InventoryActionService;
import com.upheadmanagment.millmitra.service.inventory.InventoryService;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.service.inward.InboundService;
import com.upheadmanagment.millmitra.service.production.ProductionService;
import com.upheadmanagment.millmitra.service.production.SmallPackingService;
import com.upheadmanagment.millmitra.service.production.ShootingService;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import com.upheadmanagment.millmitra.service.sauda.sales.ProductSaudaService;
import com.upheadmanagment.millmitra.service.sauda.transport.TransportSaudaService;
import com.upheadmanagment.millmitra.service.setting.sales.ProductService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Service for generating various CSV reports.
 */
@Slf4j
@Service
public class CSVReportsService extends BaseService {

    private static final String EXCEL_CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final String[] DAILY_INWARD_REPORT_COLUMNS = {
            "Sr_No", "Date", "Sauda_Id", "Truck_Number", "Broker_Name", "Party_Name", "Rate", "Bags", "Weight",
            "QC_1_Moisture", "QC_1_Hecto_Liter", "QC_1_Refraction", "QC_1_Gluten",
            "QC_2_Moisture", "QC_2_Hecto_Litrer", "QC_2_Refraction", "QC_2_Gluten",
            "QC_3_Moisture", "QC_3_Hecto_Liter", "QC_3_Refraction", "QC_3_Gluten",
            "Avg_Moisture", "Avg_Hecto_Liter", "Avg_Refraction", "Avg_Gluten"
    };
    private static final String[] INWARD_SUMMARY_REPORT_COLUMNS = {
            "SL No.", "Date", "Broker", "Party", "Vehicle Number", "Bilty No", "Invoice/Voucher No",
            "Delivery Destination", "Form 9R", "Form 9R Date", "Form 5R", "Form 5R Date",
            "As Per Party(Bags)", "As Per Party(Weight)", "As Per Us(Bags)", "As Per Us(Weight)",
            "Godown", "Extra Weight", "Final Weight", "Freight", "Unloading", "Additional Deduction",
            "Packets", "HDPE", "Reza", "Final Gross Weight", "Less", "Final Moisture", "Final Refraction",
            "Moisture Deduction", "Reflection Deduction", "Net", "RTGS Amount", "Rate Difference", "",
            "MOISTURE", " ", "HL", "  ", "REF", "   ", "GLUTEN", "    ", "DANKI", "     ", "HDPE ",
            "      ", "REZA", "       ", "WET CLAIM", "        ", "MIX BAG", "         ", "TOTAL CLAIM"
    };
    private static final int[] INWARD_SUMMARY_TOTAL_COLUMN_INDICES = {
            12, 13, 14, 15, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33
    };
    private static final String[] SAUDA_OUTSTANDING_FIXED_COLUMNS = {
            "Sauda Id", "Date", "Party Name", "Broker", "Delivery Type", "Sauda Type",
            "Total Quantity (QUINTAL)", "Dispatched Quantity (QUINTAL)", "Balance Quantity (QUINTAL)"
    };
    private static final String[] DISPATCH_REPORT_FIXED_COLUMNS = {
            "Sr No", "Date", "Sauda Id", "PO Number", "Party Name", "Broker Name",
            "Delivery Type", "Dispatch Type", "Dispatch Status", "Sender Name",
            "Vehicle No", "IN Time", "OUT Time", "Transporter", "Challan No",
            "Loading Charges", "Bill Weight", "Kanta Weight", "Billing Amount",
            "Tally Voucher No", "Bilty No"
    };
    private static final int SAUDA_OUTSTANDING_PAGE_SIZE = 100;

    @Autowired
    private InboundService inboundService;
    @Autowired
    private TransportSaudaService transporterRegisterService;
    @Autowired
    private DispatchDeliveryService dispatchDeliveryService;
    @Autowired
    private ShootingService shootingReportService;
    @Autowired
    private WheatStockService wheatStockService;
    @Autowired
    private InventoryActionService inventoryActionService;
    @Autowired
    private ProductionService productionService;
    @Autowired
    private SmallPackingService smallPackingService;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private ProductService productService;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private GodownRepo godownRepo;
    @Autowired
    private ProductSaudaService productSaudaService;

    /**
     * Generates CSV for Inward Report.
     * It is a simple script
     * that generates the CSV report for the Inward details without any parameters or configuration file specified.
     *
     * @return the generated CSV as a byte array
     * @throws JsonProcessingException if an error occurs during JSON processing
     */
    public byte[] generateInwardReport() throws JsonProcessingException {
        LocalDateTime previousDate = LocalDateTime.now().minusDays(1).withHour(0).withMinute(0).withSecond(0);
        List<InboundResponseDTO> inboundResponseDTOS = inboundService.getInboundDetailsByDate(previousDate);
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("SL No.", "Sauda ID", "Vehicle Number", "Broker Name", "Party Name", "Bhaav", "Packets", "Weight", "QC1 Moisture", "QC1 Hectoliter", "QC1 Refraction", "QC1 Gluten", "QC1 Report", "QC2 Moisture", "QC2 Hectoliter", "QC2 Refraction", "QC2 Gluten", "QC2 Report")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (InboundResponseDTO inbound : inboundResponseDTOS) {
                for (InboundingDTO detail : inbound.getInboundingDetails()) {
                    csvPrinter.printRecord(
                            calculateSLNo(inbound.getInboundingDetails()),
                            Objects.requireNonNullElse(detail.getSaudaId(), "N/A"),
                            Objects.requireNonNullElse(detail.getShipment().getTruckNumber(), "N/A"),
                            Objects.requireNonNullElseGet(detail.getBroker(), BrokerDTO::new).getName(),
                            Objects.requireNonNullElseGet(detail.getParty(), PartyDto::new).getName(),
                            Objects.requireNonNullElse(detail.getSauda().getBhaav().getPrice(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getShipment().getBags(), BigDecimal.ZERO),
                            Objects.requireNonNullElseGet(detail.getInwardWeight(), InwardWeightDTO::new).getNetWeight(),
                            Objects.requireNonNullElseGet(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::new).getMoisture(),
                            Objects.requireNonNullElseGet(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::new).getHectorLiter(),
                            Objects.requireNonNullElseGet(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::new).getRefraction(),
                            Objects.requireNonNullElseGet(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::new).getGluten(),
                            detail.getInitialQualityCheckReport() != null ? "Available" : "Not Available",
                            Objects.requireNonNullElseGet(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::new).getMoisture(),
                            Objects.requireNonNullElseGet(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::new).getHectorLiter(),
                            Objects.requireNonNullElseGet(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::new).getRefraction(),
                            Objects.requireNonNullElseGet(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::new).getGluten(),
                            detail.getIntermediateQualityCheckReport() != null ? "Available" : "Not Available"
                    );
                }
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Generates CSV for Pending Purchase Sauda Tracking Report.
     *
     * @return the generated CSV as a byte array
     */
    public byte[] generatePendingSaudaTrackingReport(List<Long> millIds) {
        LocalDateTime previousDate = getFinancialYearStartDate(LocalDateTime.now());
        List<DeliveryTrackingDTO> deliveryTrackingDTOList = saudaService.getAllSauda(previousDate, LocalDateTime.now(), millIds);

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(
                        "Sauda ID", "Price", "Trucks", "Trucks Delivered", "Created At", "Expected Delivery Date",
                        "State", "Bhaav(per quintal)", "Broker", "Validate By"
                )
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (DeliveryTrackingDTO delivery : deliveryTrackingDTOList) {
                csvPrinter.printRecord(
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getSaudaId(), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getPrice(), BigDecimal.ZERO),
                        delivery.getSaudaBookDTO().getTruck(),
                        delivery.getSaudaBookDTO().getTruckDelivered(),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getExpectedDeliveryDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getState().getStateName(), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getBhaav().getPrice(), "N/A"),
                        Objects.requireNonNullElseGet(delivery.getSaudaBookDTO().getBroker(), BrokerDTO::new).getName(),
                        Objects.requireNonNullElseGet(delivery.getSaudaBookDTO().getValidateUser(), UserDTO::new).getFirstName() + " " + Objects.requireNonNullElseGet(delivery.getSaudaBookDTO().getValidateUser(), UserDTO::new).getLastName()
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    /**
     * Generates CSV for Inward Tracking Report.
     *
     * @return the generated CSV as a byte array
     * @throws AppException             if an application error occurs
     * @throws InvalidArgumentException if an invalid argument is provided
     */
    public byte[] generateInwardTrackingReport(List<Long> millIds) throws AppException, InvalidArgumentException {
        LocalDateTime previousDate = LocalDateTime.now().minusDays(1).withHour(0).withMinute(0).withSecond(0);
        List<DeliveryTrackingDTO> deliveryTrackingDTOList = saudaService.getAllSauda(previousDate, LocalDateTime.now(), millIds);

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(
                        "Sauda ID", "Price", "Trucks", "Trucks Delivered", "Created At", "Expected Delivery Date",
                        "State", "Bhaav(per quintal)", "Broker", "User"
                )
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (DeliveryTrackingDTO delivery : deliveryTrackingDTOList) {
                csvPrinter.printRecord(
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getSaudaId(), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getPrice(), BigDecimal.ZERO),
                        delivery.getSaudaBookDTO().getTruckDelivered(),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getExpectedDeliveryDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getState(), "N/A"),
                        Objects.requireNonNullElse(delivery.getSaudaBookDTO().getBhaav().getPrice(), "N/A"),
                        Objects.requireNonNullElseGet(delivery.getSaudaBookDTO().getBroker(), BrokerDTO::new).getName(),
                        Objects.requireNonNullElseGet(delivery.getSaudaBookDTO().getValidateUser(), UserDTO::new).getFirstName() + " " + Objects.requireNonNullElseGet(delivery.getSaudaBookDTO().getValidateUser(), UserDTO::new).getLastName()
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    public byte[] generateInwardSummaryReport(List<Long> millIds) throws JsonProcessingException {
        LocalDateTime startDate = LocalDate.now().atTime(0, 0, 0);
        LocalDateTime endDate = LocalDate.now().atTime(23, 59, 59);
        return generateInwardSummaryReportExcel(startDate, endDate, resolveDailyInwardReportMillIds(millIds));
    }

    public byte[] generateInwardSummaryReportExcel(LocalDateTime startDate, LocalDateTime endDate, List<Long> millIds)
            throws JsonProcessingException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Set<String> usedSheetNames = new HashSet<>();
            for (Long millId : millIds) {
                XSSFSheet sheet = workbook.createSheet(getMillSheetName(millId, usedSheetNames));
                writeInwardSummaryReportSheet(sheet, workbook, startDate, endDate, millId);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Attachment> buildInwardSummaryReportAttachments(LocalDateTime startDate, LocalDateTime endDate,
                                                                  List<Long> millIds) throws JsonProcessingException {
        byte[] excelData = generateInwardSummaryReportExcel(startDate, endDate, millIds);
        String fileName = millIds.size() == 1
                ? inwardSummaryReportFileName(millIds.get(0))
                : "inward_summary_report.xlsx";
        return List.of(new Attachment(fileName, EXCEL_CONTENT_TYPE, excelData));
    }

    private String inwardSummaryReportFileName(Long millId) {
        return millRepo.findById(millId)
                .map(mill -> sanitizeReportFileName(mill.getMillName()) + "_inward_summary.xlsx")
                .orElse("inward_summary_mill_" + millId + ".xlsx");
    }

    private void writeInwardSummaryReportSheet(XSSFSheet sheet, XSSFWorkbook workbook, LocalDateTime startDate,
                                               LocalDateTime endDate, Long millId) throws JsonProcessingException {
        List<InboundingDTO> inboundDetails = flattenInwardSummaryDetails(
                inboundService.getInwardSummery(startDate, endDate, List.of(millId)));
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        XSSFCellStyle headerStyle = workbook.createCellStyle();
        XSSFFont boldFont = workbook.createFont();
        boldFont.setBold(true);
        headerStyle.setFont(boldFont);
        applyExcelBorder(headerStyle);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFCellStyle dataStyle = workbook.createCellStyle();
        applyExcelBorder(dataStyle);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFRow headerRow = sheet.createRow(0);
        headerRow.setHeight((short) 520);
        for (int columnIndex = 0; columnIndex < INWARD_SUMMARY_REPORT_COLUMNS.length; columnIndex++) {
            XSSFCell cell = headerRow.createCell(columnIndex);
            cell.setCellValue(INWARD_SUMMARY_REPORT_COLUMNS[columnIndex]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        int srNo = 1;
        BigDecimal[] totals = new BigDecimal[INWARD_SUMMARY_REPORT_COLUMNS.length];
        Arrays.fill(totals, BigDecimal.ZERO);

        for (InboundingDTO detail : inboundDetails) {
            String[] values = buildInwardSummaryRowValues(detail, dateFormatter, srNo++);
            XSSFRow row = sheet.createRow(rowNum++);
            for (int columnIndex = 0; columnIndex < values.length; columnIndex++) {
                createExcelCell(row, columnIndex, values[columnIndex], dataStyle);
                accumulateInwardSummaryTotal(totals, columnIndex, values[columnIndex]);
            }
        }

        if (!inboundDetails.isEmpty()) {
            String[] totalRow = buildInwardSummaryTotalRow(totals);
            XSSFRow row = sheet.createRow(rowNum);
            for (int columnIndex = 0; columnIndex < totalRow.length; columnIndex++) {
                createExcelCell(row, columnIndex, totalRow[columnIndex], dataStyle);
            }
        }

        for (int columnIndex = 0; columnIndex < INWARD_SUMMARY_REPORT_COLUMNS.length; columnIndex++) {
            sheet.autoSizeColumn(columnIndex);
        }
    }

    private List<InboundingDTO> flattenInwardSummaryDetails(List<InboundResponseDTO> inboundResponses) {
        return inboundResponses.stream()
                .flatMap(response -> response.getInboundingDetails().stream())
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(
                        detail -> Objects.requireNonNullElseGet(detail.getParty(), PartyDto::new).getName(),
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    private String[] buildInwardSummaryRowValues(InboundingDTO detail, DateTimeFormatter dateFormatter, int srNo) {
        UnloadingReportDTO unloadingReport = Objects.requireNonNullElseGet(detail.getUnloadingReport(), UnloadingReportDTO::new);
        InwardWeightDTO inwardWeight = Objects.requireNonNullElseGet(detail.getInwardWeight(), InwardWeightDTO::new);
        ShipmentDTO shipment = Objects.requireNonNullElseGet(detail.getShipment(), ShipmentDTO::new);
        BigDecimal finalGrossWeight = Objects.requireNonNullElse(detail.getFinalGrossWeight(), BigDecimal.ZERO);
        BigDecimal less = detail.getLess() != null ? detail.getLess().setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal net = finalGrossWeight.subtract(less);
        LocalDateTime reportDate = Objects.requireNonNullElse(detail.getPaymentCompletionTime(), detail.getCreatedAt());

        String[] values = new String[INWARD_SUMMARY_REPORT_COLUMNS.length];
        values[0] = String.valueOf(srNo);
        values[1] = reportDate != null ? reportDate.format(dateFormatter) : "";
        values[2] = Objects.requireNonNullElseGet(detail.getBroker(), BrokerDTO::new).getName();
        values[3] = Objects.requireNonNullElseGet(detail.getParty(), PartyDto::new).getName();
        values[4] = Objects.requireNonNullElse(shipment.getTruckNumber(), "");
        values[5] = Objects.requireNonNullElse(detail.getBiltyNo(), "");
        values[6] = resolveInvoiceOrVoucherNumber(detail);
        values[7] = Objects.requireNonNullElse(detail.getDeliveryDestination(), "");
        values[8] = Objects.requireNonNullElse(detail.getForm9R(), "");
        values[9] = detail.getForm9RDate() != null ? detail.getForm9RDate().format(dateFormatter) : "";
        values[10] = Objects.requireNonNullElse(detail.getForm5R(), "");
        values[11] = detail.getForm5RDate() != null ? detail.getForm5RDate().format(dateFormatter) : "";
        values[12] = formatInwardSummaryAmount(toBigDecimal(shipment.getBags()));
        values[13] = formatInwardSummaryAmount(shipment.getWeight());
        values[14] = formatInwardSummaryAmount(toBigDecimal(unloadingReport.getTotalBags()));
        values[15] = formatInwardSummaryAmount(inwardWeight.getNetWeight());
        values[16] = detail.getGodown() != null ? Objects.requireNonNullElse(detail.getGodown().getName(), "") : "";
        values[17] = formatInwardSummaryAmount(inwardWeight.getExtraWeight());
        values[18] = formatInwardSummaryAmount(detail.getFinalWeight());
        values[19] = formatInwardSummaryAmount(shipment.getFreightAmount());
        values[20] = formatInwardSummaryAmount(detail.getUnloadingCharge());
        values[21] = formatInwardSummaryAmount(detail.getAdditionalDeduction());
        values[22] = formatInwardSummaryAmount(toBigDecimal(unloadingReport.getTotalBags()));
        values[23] = formatInwardSummaryAmount(toBigDecimal(unloadingReport.getPlasticBags()));
        values[24] = formatInwardSummaryAmount(toBigDecimal(unloadingReport.getReza()));
        values[25] = formatInwardSummaryAmount(finalGrossWeight);
        values[26] = formatInwardSummaryAmount(less);
        values[27] = formatInwardSummaryAmount(detail.getFinalMoisture());
        values[28] = formatInwardSummaryAmount(detail.getFinalRefraction());
        values[29] = formatInwardSummaryAmount(detail.getMoistureDeduction());
        values[30] = formatInwardSummaryAmount(detail.getReflectionDeduction());
        values[31] = formatInwardSummaryAmount(net);
        values[32] = formatInwardSummaryAmount(detail.getRtgsAmount());
        values[33] = formatInwardSummaryAmount(detail.getRateDifference());
        values[34] = "";
        return values;
    }

    private String[] buildInwardSummaryTotalRow(BigDecimal[] totals) {
        String[] values = new String[INWARD_SUMMARY_REPORT_COLUMNS.length];
        values[0] = "Total";
        for (int columnIndex : INWARD_SUMMARY_TOTAL_COLUMN_INDICES) {
            values[columnIndex] = formatInwardSummaryAmount(totals[columnIndex]);
        }
        return values;
    }

    private void accumulateInwardSummaryTotal(BigDecimal[] totals, int columnIndex, String value) {
        if (columnIndex >= totals.length || !StringUtils.hasLength(value)) {
            return;
        }
        boolean shouldTotal = false;
        for (int totalColumnIndex : INWARD_SUMMARY_TOTAL_COLUMN_INDICES) {
            if (totalColumnIndex == columnIndex) {
                shouldTotal = true;
                break;
            }
        }
        if (!shouldTotal) {
            return;
        }
        try {
            totals[columnIndex] = totals[columnIndex].add(new BigDecimal(value));
        } catch (NumberFormatException ignored) {
            // Keep non-numeric cells out of totals.
        }
    }

    private String resolveInvoiceOrVoucherNumber(InboundingDTO detail) {
        if (StringUtils.hasLength(detail.getTallyVoucherNumber())) {
            return detail.getTallyVoucherNumber();
        }
        if (StringUtils.hasLength(detail.getInvoiceNumber())) {
            return detail.getInvoiceNumber();
        }
        if (detail.getShipment() != null && StringUtils.hasLength(detail.getShipment().getInvoiceNumber())) {
            return detail.getShipment().getInvoiceNumber();
        }
        return "";
    }

    private String formatInwardSummaryAmount(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.setScale(0, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private BigDecimal toBigDecimal(Number value) {
        return value != null ? BigDecimal.valueOf(value.longValue()) : BigDecimal.ZERO;
    }

    /**
     * Generates CSV for Wheat Stock.
     *
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateWheatStockCSV(List<Long> millIds) throws IOException, JsonProcessingException {
        LocalDate reportDate = LocalDate.now();
        return buildWheatStockSummaryReportCsv(millIds, reportDate, reportDate);
    }

    private byte[] buildWheatStockSummaryReportCsv(List<Long> millIds, LocalDate fromDate, LocalDate toDate)
            throws IOException, JsonProcessingException {
        WheatStockRangeReportDTO summary = wheatStockService.getInStockSummaryByDateRange(fromDate, toDate);
        MonthlyWheatStockSummaryDTO monthlySummary = wheatStockService.getMonthlyWheatStockSummary(
                toDate.getYear(), toDate.getMonthValue());
        String location = resolveWheatStockLocation(millIds);

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT)) {

            csvPrinter.printRecord("DAILY WHEAT STOCK SUMMARY");
            csvPrinter.printRecord(
                    "Date", "Location", "Opening Stocks (KG)", "Receipts (KG)", "Total (KG)",
                    "Quantity Consumed (KG)", "Adjustment (KG)", "Closing Balance (KG)"
            );

            for (WheatStockRangeDayDTO day : Objects.requireNonNullElse(
                    summary.getWheatStock(), List.<WheatStockRangeDayDTO>of())) {
                csvPrinter.printRecord(
                        day.getDate() != null ? day.getDate() : fromDate,
                        location,
                        Objects.requireNonNullElse(day.getOpening(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getReceived(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getTotal(), BigDecimal.ZERO),
                        resolveWheatQuantityConsumed(day),
                        Objects.requireNonNullElse(day.getAdjustment(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getClosing(), BigDecimal.ZERO)
                );
            }

            csvPrinter.println();
            csvPrinter.printRecord("MONTHLY WHEAT STOCK SUMMARY");
            csvPrinter.printRecord(
                    "Year", "Month", "Opening Stock (KG)", "Received (KG)", "Total Consumed (KG)",
                    "Adjustment (KG)", "Moisture Deduction (KG)", "Closing Stock (KG)",
                    "Production Consumed (KG)", "Manual Consumed (KG)"
            );
            csvPrinter.printRecord(
                    monthlySummary.getYear(),
                    monthlySummary.getMonthName(),
                    Objects.requireNonNullElse(monthlySummary.getOpeningStock(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(monthlySummary.getReceived(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(monthlySummary.getTotalConsumed(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(monthlySummary.getAdjustment(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(monthlySummary.getMoistureDeductionKg(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(monthlySummary.getClosingStock(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(monthlySummary.getProductionConsumed(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(monthlySummary.getManualConsumed(), BigDecimal.ZERO)
            );

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    private BigDecimal resolveWheatQuantityConsumed(WheatStockRangeDayDTO day) {
        return Objects.requireNonNullElse(day.getConsumed(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(day.getProductionConsumed(), BigDecimal.ZERO));
    }

    private String resolveWheatStockLocation(List<Long> millIds) {
        List<Long> effectiveMillIds = millIds != null && !millIds.isEmpty()
                ? millIds
                : millRepo.findAllMillIds();
        if (effectiveMillIds.isEmpty()) {
            return "Godowns";
        }
        try {
            String millJson = objectMapper.writeValueAsString(effectiveMillIds);
            String godownNames = godownRepo.findAllByDeletedFalseIsActiveTrueAndMillIds(millJson).stream()
                    .map(godown -> godown.getName())
                    .filter(StringUtils::hasLength)
                    .distinct()
                    .collect(Collectors.joining(", "));
            if (StringUtils.hasLength(godownNames)) {
                return godownNames;
            }
        } catch (JsonProcessingException e) {
            log.warn("Unable to resolve godown location for wheat stock report", e);
        }
        String millNames = effectiveMillIds.stream()
                .map(id -> millRepo.findById(id).map(mill -> mill.getMillName()).orElse(null))
                .filter(StringUtils::hasLength)
                .collect(Collectors.joining(", "));
        return StringUtils.hasLength(millNames) ? millNames : "Godowns";
    }

    /**
     * Generates CSV for the in-stock summary report within a date range.
     *
     * @param fromDate the start date for the report
     * @param toDate   the end date for the report
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateWheatStockCSV(LocalDate fromDate, LocalDate toDate) throws IOException, JsonProcessingException {
        WheatStockRangeReportDTO summary = wheatStockService.getInStockSummaryByDateRange(fromDate, toDate);
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(
                        "Section", "Date", "Product Name", "Product SKU",
                        "Opening", "Received", "Consumed", "Production", "Repackaging In",
                        "Dispatch", "Adjustment", "Total", "Closing"
                )
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (WheatStockRangeDayDTO day : Objects.requireNonNullElse(summary.getWheatStock(), List.<WheatStockRangeDayDTO>of())) {
                csvPrinter.printRecord(
                        "WHEAT_STOCK",
                        day.getDate() != null ? day.getDate().toString() : "N/A",
                        "Godown",
                        "Godown",
                        Objects.requireNonNullElse(day.getOpening(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getReceived(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getConsumed(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getProductionConsumed(), BigDecimal.ZERO),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        Objects.requireNonNullElse(day.getAdjustment(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getTotal(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(day.getClosing(), BigDecimal.ZERO)
                );
            }

            for (WheatStockRangeProductDTO product : Objects.requireNonNullElse(summary.getProductStocks(), List.<WheatStockRangeProductDTO>of())) {
                String fallbackName = Objects.requireNonNullElseGet(product.getProductBagMapping(), ProductBagMappingDTO::new).getProductSKU();
                if (product.getProductBagMapping() != null && product.getProductBagMapping().getProduct() != null
                        && product.getProductBagMapping().getProduct().getProductName() != null) {
                    fallbackName = product.getProductBagMapping().getProduct().getProductName();
                }

                for (WheatStockRangeProductRecordDTO stock : Objects.requireNonNullElse(product.getStock(), List.<WheatStockRangeProductRecordDTO>of())) {
                    BigDecimal total = Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO))
                            .add(Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO));

                    csvPrinter.printRecord(
                            "PRODUCT_STOCK",
                            stock.getDate() != null ? stock.getDate().toString() : "N/A",
                            Objects.requireNonNullElse(stock.getProductName(), fallbackName),
                            Objects.requireNonNullElse(stock.getProductSKU(), fallbackName),
                            Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO),
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(stock.getDispatch(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO),
                            total,
                            Objects.requireNonNullElse(stock.getClosing(), BigDecimal.ZERO)
                    );
                }
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    /**
     * Generates CSV for the daily inward report email (matches {@code getInboundDetailsWithoutMill} response).
     *
     * @param startDate the start date for the report
     * @param endDate   the end date for the report
     * @param cron      whether the report is generated by a cron job
     * @param millIds   the list of mill IDs to include in the report
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateDailyInwardReportCSV(LocalDateTime startDate, LocalDateTime endDate, boolean cron, List<Long> millIds) throws IOException {
        List<InboundResponseDTO> inboundList = inboundService.getInboundDetailsByDate(startDate, endDate, cron, millIds);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(
                        "Sr_No", "Date", "Sauda_Id", "Truck_Number", "Broker_Name", "Party_Name", "Rate", "Bags", "Weight",
                        "QC_1_Moisture", "QC_1_Hecto_Liter", "QC_1_Refraction", "QC_1_Gluten",
                        "QC_2_Moisture", "QC_2_Hecto_Litrer", "QC_2_Refraction", "QC_2_Gluten",
                        "QC_3_Moisture", "QC_3_Hecto_Liter", "QC_3_Refraction", "QC_3_Gluten",
                        "Avg_Moisture", "Avg_Hecto_Liter", "Avg_Refraction", "Avg_Gluten"
                )
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            AtomicInteger srNo = new AtomicInteger(1);
            for (InboundResponseDTO inbound : inboundList) {
                for (InboundingDTO detail : inbound.getInboundingDetails()) {
                    csvPrinter.printRecord(
                            srNo.getAndIncrement(),
                            detail.getCreatedAt() != null ? detail.getCreatedAt().format(dateFormatter) : "",
                            Objects.requireNonNullElse(
                                    inbound.getSaudaBookDetails() != null ? inbound.getSaudaBookDetails().getSaudaId() : null,
                                    Objects.requireNonNullElse(detail.getSaudaId(), "")
                            ),
                            Objects.requireNonNullElse(detail.getShipment().getTruckNumber(), ""),
                            Objects.requireNonNullElseGet(detail.getBroker(), BrokerDTO::new).getName(),
                            Objects.requireNonNullElseGet(detail.getParty(), PartyDto::new).getName(),
                            inbound.getSaudaBookDetails() != null && inbound.getSaudaBookDetails().getPrice() != null
                                    ? inbound.getSaudaBookDetails().getPrice().stripTrailingZeros().toPlainString()
                                    : detail.getSauda() != null && detail.getSauda().getPrice() != null
                                    ? detail.getSauda().getPrice().stripTrailingZeros().toPlainString()
                                    : "",
                            formatReportNumber(BigDecimal.valueOf(detail.getShipment().getBags())),
                            formatReportNumber(detail.getShipment().getWeight()),
                            getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                            getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                            getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                            getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getGluten),
                            getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                            getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                            getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                            getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getGluten),
                            getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                            getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                            getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                            getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getGluten),
                            getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                            getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                            getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                            getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getGluten)
                    );
                }
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    public byte[] generateDailyInwardReportExcel(LocalDateTime startDate, LocalDateTime endDate, List<Long> millIds) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Set<String> usedSheetNames = new HashSet<>();
            for (Long millId : millIds) {
                XSSFSheet sheet = workbook.createSheet(getMillSheetName(millId, usedSheetNames));
                writeDailyInwardReportSheet(sheet, workbook, startDate, endDate, millId);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    public List<Attachment> buildDailyInwardReportAttachments(LocalDateTime startDate, LocalDateTime endDate, List<Long> millIds) throws IOException {
        byte[] excelData = generateDailyInwardReportExcel(startDate, endDate, millIds);
        String fileName = millIds.size() == 1
                ? inwardReportFileName(millIds.get(0))
                : "daily_inward_report.xlsx";
        return List.of(new Attachment(fileName, EXCEL_CONTENT_TYPE, excelData));
    }

    public List<Long> resolveDailyInwardReportMillIds(List<Long> millIds) {
        if (millIds != null && !millIds.isEmpty()) {
            return millIds;
        }
        return millRepo.findAllMillIds();
    }

    public List<Long> resolveSchedulerMillIds(UserForSchedule user, Map<String, Set<Roles>> rolesByEmail) {
        Set<Roles> roles = rolesByEmail.getOrDefault(user.email(), Set.of());
        if (roles.contains(Roles.ADMIN)) {
            return millRepo.findAllMillIds();
        }
        return user.millIds().stream().sorted().toList();
    }

    public List<Attachment> buildDailyProductionReportAttachments(LocalDateTime requestTime, List<Long> millIds) throws IOException {
        List<Attachment> attachments = new ArrayList<>();
        attachments.add(new Attachment(
                productionShiftReportFileName(millIds),
                EXCEL_CONTENT_TYPE,
                generateProductionShiftExcel(requestTime, millIds)
        ));
        attachments.add(new Attachment(
                smallPackingProductionReportFileName(millIds),
                EXCEL_CONTENT_TYPE,
                generateSmallPackingProductionExcel(requestTime, millIds)
        ));
        return attachments;
    }

    public byte[] generateProductionShiftExcel(LocalDateTime requestTime, List<Long> millIds) throws IOException {
        return generateProductionReportExcel(requestTime, millIds, true);
    }

    public byte[] generateSmallPackingProductionExcel(LocalDateTime requestTime, List<Long> millIds) throws IOException {
        return generateProductionReportExcel(requestTime, millIds, false);
    }

    private byte[] generateProductionReportExcel(LocalDateTime requestTime, List<Long> millIds, boolean productionShift)
            throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Set<String> usedSheetNames = new HashSet<>();
            for (Long millId : millIds) {
                XSSFSheet sheet = workbook.createSheet(getMillSheetName(millId, usedSheetNames));
                ProductionTableDTO tableDTO = productionShift
                        ? getMergedProductionShiftTable(requestTime, millId)
                        : getMergedSmallPackingTable(requestTime, millId);
                writeProductionReportSheet(sheet, workbook, tableDTO);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    @SneakyThrows
    private ProductionTableDTO getMergedProductionShiftTable(LocalDateTime requestTime, Long millId) {
        String type = "Bag";
        return productionService.mergeBothShift(
                productionService.getShiftReportTable(requestTime, Shift.NIGHT_SHIFT, type, true, millId, null),
                productionService.getShiftReportTable(requestTime, Shift.DAY_SHIFT, type, true, millId, null),
                requestTime, type, millId, null
        );
    }

    @SneakyThrows
    private ProductionTableDTO getMergedSmallPackingTable(LocalDateTime requestTime, Long millId) {
        String type = "Bag";
        return smallPackingService.mergeBothShift(
                smallPackingService.getSmallPackingReportTable(requestTime, Shift.NIGHT_SHIFT, type, true, millId, null),
                smallPackingService.getSmallPackingReportTable(requestTime, Shift.DAY_SHIFT, type, true, millId, null),
                requestTime, type, millId, null
        );
    }

    private String productionShiftReportFileName(List<Long> millIds) {
        if (millIds.size() == 1) {
            return millRepo.findById(millIds.get(0))
                    .map(mill -> sanitizeReportFileName(mill.getMillName()) + "_production_shift_report.xlsx")
                    .orElse("production_shift_report_mill_" + millIds.get(0) + ".xlsx");
        }
        return "daily_production_shift_report.xlsx";
    }

    private String smallPackingProductionReportFileName(List<Long> millIds) {
        if (millIds.size() == 1) {
            return millRepo.findById(millIds.get(0))
                    .map(mill -> sanitizeReportFileName(mill.getMillName()) + "_small_packing_production_report.xlsx")
                    .orElse("small_packing_production_report_mill_" + millIds.get(0) + ".xlsx");
        }
        return "daily_small_packing_production_report.xlsx";
    }

    private void writeProductionReportSheet(XSSFSheet sheet, XSSFWorkbook workbook, ProductionTableDTO tableDTO) {
        List<String> headers = buildProductionReportColumnHeaders(tableDTO);
        int productColumnCount = headers.size() - 2;

        XSSFCellStyle headerStyle = workbook.createCellStyle();
        XSSFFont boldFont = workbook.createFont();
        boldFont.setBold(true);
        headerStyle.setFont(boldFont);
        applyExcelBorder(headerStyle);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFCellStyle dataStyle = workbook.createCellStyle();
        applyExcelBorder(dataStyle);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFRow headerRow = sheet.createRow(0);
        headerRow.setHeight((short) 520);
        for (int columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            XSSFCell cell = headerRow.createCell(columnIndex);
            cell.setCellValue(headers.get(columnIndex));
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        int srNo = 1;
        if (tableDTO.getBodyInformation() != null) {
            for (ShiftReportDTO bodyRow : tableDTO.getBodyInformation()) {
                XSSFRow row = sheet.createRow(rowNum++);
                createExcelCell(row, 0, String.valueOf(srNo++), dataStyle);
                createExcelCell(row, 1, Objects.requireNonNullElse(bodyRow.getFirstColumnInfo(), ""), dataStyle);
                int columnIndex = 2;
                if (bodyRow.getProductDetails() != null) {
                    for (ProductDetailsDTO product : bodyRow.getProductDetails()) {
                        List<String> weights = product.getTotalWeight();
                        if (weights != null) {
                            for (String weight : weights) {
                                createExcelCell(row, columnIndex++, Objects.requireNonNullElse(weight, ""), dataStyle);
                            }
                        }
                    }
                }
                while (columnIndex < 2 + productColumnCount) {
                    createExcelCell(row, columnIndex++, "", dataStyle);
                }
            }
        }

        List<String> totals = extractFooterProductAmounts(tableDTO, tableDTO.getFooterInformation(), false);
        List<String> adjustments = extractFooterProductAmounts(tableDTO, tableDTO.getAdjustmentInformation(), true);
        List<String> netTotals = buildNetTotalProductAmounts(totals, adjustments);

        writeProductionFooterRow(sheet.createRow(rowNum++), "Total", totals, productColumnCount, dataStyle);
        writeProductionFooterRow(sheet.createRow(rowNum++), "Adjustment", adjustments, productColumnCount, dataStyle);
        writeProductionFooterRow(sheet.createRow(rowNum), "Net Total", netTotals, productColumnCount, dataStyle);

        for (int columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            sheet.autoSizeColumn(columnIndex);
        }
    }

    private List<String> buildProductionReportColumnHeaders(ProductionTableDTO tableDTO) {
        List<String> headers = new ArrayList<>();
        headers.add("Sr_No");
        headers.add("Timing");
        if (tableDTO.getHeaderInformation() != null) {
            tableDTO.getHeaderInformation().stream()
                    .filter(header -> header.getSubHeaders() != null && !header.getSubHeaders().isEmpty())
                    .forEach(header -> header.getSubHeaders().forEach(subHeader ->
                            headers.add(header.getHeaderName() + " (" + subHeader + ")")));
        }
        return headers;
    }

    private void writeProductionFooterRow(XSSFRow row, String label, List<String> productValues,
                                        int productColumnCount, XSSFCellStyle style) {
        createExcelCell(row, 0, label, style);
        createExcelCell(row, 1, "", style);
        for (int columnIndex = 0; columnIndex < productColumnCount; columnIndex++) {
            String value = columnIndex < productValues.size() ? productValues.get(columnIndex) : "";
            createExcelCell(row, 2 + columnIndex, value, style);
        }
    }

    private List<String> extractFooterProductAmounts(ProductionTableDTO tableDTO,
                                                     List<FooterInformation> footerInformation,
                                                     boolean useZeroForMissing) {
        int productColumnCount = buildProductionReportColumnHeaders(tableDTO).size() - 2;
        List<String> values = new ArrayList<>(Collections.nCopies(productColumnCount, useZeroForMissing ? "0" : ""));
        if (footerInformation == null || tableDTO.getHeaderInformation() == null) {
            return values;
        }

        Map<String, FooterInformation> footerByProductName = new LinkedHashMap<>();
        for (FooterInformation footerRow : footerInformation) {
            if (footerRow.getTotalAmounts() == null || footerRow.getTotalAmounts().isEmpty()) {
                continue;
            }
            footerByProductName.put(footerRow.getFooterName(), footerRow);
        }

        int columnIndex = 0;
        for (HeaderInformation header : tableDTO.getHeaderInformation()) {
            if (header.getSubHeaders() == null || header.getSubHeaders().isEmpty()) {
                continue;
            }
            FooterInformation footerRow = findMatchingFooterRow(footerByProductName, header.getHeaderName());
            for (int subHeaderIndex = 0; subHeaderIndex < header.getSubHeaders().size(); subHeaderIndex++) {
                if (columnIndex >= productColumnCount) {
                    return values;
                }
                if (footerRow != null && subHeaderIndex < footerRow.getTotalAmounts().size()) {
                    BigDecimal amount = footerRow.getTotalAmounts().get(subHeaderIndex);
                    if (amount != null) {
                        values.set(columnIndex, BigDecimalFormat.format(amount));
                    }
                }
                columnIndex++;
            }
        }
        return values;
    }

    private FooterInformation findMatchingFooterRow(Map<String, FooterInformation> footerByProductName, String headerProductName) {
        FooterInformation exactMatch = footerByProductName.get(headerProductName);
        if (exactMatch != null) {
            return exactMatch;
        }
        return footerByProductName.entrySet().stream()
                .filter(entry -> headerProductName.startsWith(entry.getKey())
                        || entry.getKey().startsWith(headerProductName))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private List<String> buildNetTotalProductAmounts(List<String> totals, List<String> adjustments) {
        int count = Math.max(totals.size(), adjustments.size());
        List<String> netTotals = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            String totalValue = index < totals.size() ? totals.get(index) : "";
            if (!StringUtils.hasLength(totalValue)) {
                netTotals.add("");
                continue;
            }
            BigDecimal total = parseProductionAmount(totalValue);
            BigDecimal adjustment = parseProductionAmount(index < adjustments.size() ? adjustments.get(index) : "");
            netTotals.add(BigDecimalFormat.format(total.subtract(adjustment)));
        }
        return netTotals;
    }

    private BigDecimal parseProductionAmount(String value) {
        if (!StringUtils.hasLength(value) || "--".equals(value)) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value);
    }

    public String getInwardReportFileName(Long millId) {
        return inwardReportFileName(millId);
    }

    private String inwardReportFileName(Long millId) {
        return millRepo.findById(millId)
                .map(mill -> sanitizeReportFileName(mill.getMillName()) + "_inward_report.xlsx")
                .orElse("inward_report_mill_" + millId + ".xlsx");
    }

    private void writeDailyInwardReportSheet(XSSFSheet sheet, XSSFWorkbook workbook, LocalDateTime startDate,
                                             LocalDateTime endDate, Long millId) throws IOException {
        List<InboundResponseDTO> inboundList = inboundService.getInboundDetailsByDate(startDate, endDate, true, List.of(millId));
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        XSSFCellStyle headerStyle = workbook.createCellStyle();
        XSSFFont boldFont = workbook.createFont();
        boldFont.setBold(true);
        headerStyle.setFont(boldFont);
        applyExcelBorder(headerStyle);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFCellStyle dataStyle = workbook.createCellStyle();
        applyExcelBorder(dataStyle);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFRow headerRow = sheet.createRow(0);
        headerRow.setHeight((short) 520);
        for (int columnIndex = 0; columnIndex < DAILY_INWARD_REPORT_COLUMNS.length; columnIndex++) {
            XSSFCell cell = headerRow.createCell(columnIndex);
            cell.setCellValue(DAILY_INWARD_REPORT_COLUMNS[columnIndex]);
            cell.setCellStyle(headerStyle);
        }

        AtomicInteger srNo = new AtomicInteger(1);
        int rowNum = 1;
        for (InboundResponseDTO inbound : inboundList) {
            for (InboundingDTO detail : inbound.getInboundingDetails()) {
                XSSFRow row = sheet.createRow(rowNum++);
                String[] values = buildDailyInwardReportRowValues(inbound, detail, dateFormatter, srNo.getAndIncrement());
                for (int columnIndex = 0; columnIndex < values.length; columnIndex++) {
                    createExcelCell(row, columnIndex, values[columnIndex], dataStyle);
                }
            }
        }

        for (int columnIndex = 0; columnIndex < DAILY_INWARD_REPORT_COLUMNS.length; columnIndex++) {
            sheet.autoSizeColumn(columnIndex);
        }
    }

    private String[] buildDailyInwardReportRowValues(InboundResponseDTO inbound, InboundingDTO detail,
                                                     DateTimeFormatter dateFormatter, int srNo) {
        return new String[]{
                String.valueOf(srNo),
                detail.getCreatedAt() != null ? detail.getCreatedAt().format(dateFormatter) : "",
                (String) Objects.requireNonNullElse(
                        inbound.getSaudaBookDetails() != null ? inbound.getSaudaBookDetails().getSaudaId() : null,
                        Objects.requireNonNullElse(detail.getSaudaId(), "")
                ),
                Objects.requireNonNullElse(detail.getShipment().getTruckNumber(), ""),
                Objects.requireNonNullElseGet(detail.getBroker(), BrokerDTO::new).getName(),
                Objects.requireNonNullElseGet(detail.getParty(), PartyDto::new).getName(),
                inbound.getSaudaBookDetails() != null && inbound.getSaudaBookDetails().getPrice() != null
                        ? inbound.getSaudaBookDetails().getPrice().stripTrailingZeros().toPlainString()
                        : detail.getSauda() != null && detail.getSauda().getPrice() != null
                        ? detail.getSauda().getPrice().stripTrailingZeros().toPlainString()
                        : "",
                formatReportNumber(BigDecimal.valueOf(detail.getShipment().getBags())),
                formatReportNumber(detail.getShipment().getWeight()),
                getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                getQcValue(detail.getInitialQualityCheckReport(), QualityCheckReportDTO::getGluten),
                getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                getQcValue(detail.getIntermediateQualityCheckReport(), QualityCheckReportDTO::getGluten),
                getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                getQcValue(detail.getFinalQualityCheckReport(), QualityCheckReportDTO::getGluten),
                getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getMoisture),
                getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getHectorLiter),
                getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getRefraction),
                getAvgQcValue(detail.getAvgQualityCheckReport(), QualityCheckReportDTO::getGluten)
        };
    }

    private String getMillSheetName(Long millId, Set<String> usedSheetNames) {
        String baseName = millRepo.findById(millId)
                .map(mill -> sanitizeReportFileName(mill.getMillName()))
                .orElse("Mill_" + millId);
        String candidate = baseName.length() > 31 ? baseName.substring(0, 31) : baseName;
        if (!usedSheetNames.contains(candidate)) {
            usedSheetNames.add(candidate);
            return candidate;
        }
        String withId = baseName + "_" + millId;
        candidate = withId.length() > 31 ? withId.substring(withId.length() - 31) : withId;
        usedSheetNames.add(candidate);
        return candidate;
    }

    private void applyExcelBorder(XSSFCellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private void createExcelCell(XSSFRow row, int columnIndex, String value, XSSFCellStyle style) {
        XSSFCell cell = row.createCell(columnIndex);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private String sanitizeReportFileName(String value) {
        if (!StringUtils.hasLength(value)) {
            return "mill";
        }
        return value.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    /**
     * Generates CSV for Inbound Details.
     *
     * @param startDate the start date for the report
     * @param endDate   the end date for the report
     * @param cron      whether the report is generated by a cron job
     * @param millIds   the list of mill IDs to include in the report
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateInboundDetailsCSV(LocalDateTime startDate, LocalDateTime endDate, boolean cron, List<Long> millIds) throws IOException {
        List<InboundResponseDTO> inboundList = inboundService.getInboundDetailsByDate(startDate, endDate, cron, millIds);
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Sauda ID", "Broker", "Party", "Shipment ID", "Sauda Status",
                        "Payment Amount", "Deducted Payment Amount", "Claim Triggered",
                        "Payment Display", "Initial QC Report", "Intermediate QC Report",
                        "Unloading Report", "Net Weight", "Total Bags")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (InboundResponseDTO inbound : inboundList) {
                for (InboundingDTO detail : inbound.getInboundingDetails()) {
                    csvPrinter.printRecord(
                            Objects.requireNonNullElse(detail.getSaudaId(), "N/A"),
                            Objects.requireNonNullElseGet(detail.getBroker(), BrokerDTO::new).getName(),
                            Objects.requireNonNullElseGet(detail.getParty(), PartyDto::new).getName(),
                            Objects.requireNonNullElse(detail.getShipmentId(), "N/A"),
                            Objects.requireNonNullElse(detail.getSaudaStatus(), SaudaStatus.QC_NOT_STARTED).name(),
                            Objects.requireNonNullElse(detail.getPaymentAmount(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getDeductedPaymentAmount(), BigDecimal.ZERO),
                            detail.isClaimTriggered() ? "Yes" : "No",
                            detail.isPaymentDisplay() ? "Yes" : "No",
                            detail.getInitialQualityCheckReport() != null ? "Available" : "Not Available",
                            detail.getIntermediateQualityCheckReport() != null ? "Available" : "Not Available",
                            detail.getUnloadingReport() != null ? "Available" : "Not Available",
                            Objects.requireNonNullElseGet(detail.getInwardWeight(), InwardWeightDTO::new).getNetWeight(),
                            Objects.requireNonNullElseGet(detail.getUnloadingReport(), UnloadingReportDTO::new).getTotalBags()
                    );
                }
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    /**
     * Generates CSV for Transporter Register.
     *
     * @param startDate the start date for the report
     * @param endDate   the end date for the report
     * @param cron      whether the report is generated by a cron job
     * @param millIds   the list of user IDs to include in the report
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateTransporterRegisterCSV(LocalDateTime startDate, LocalDateTime endDate, boolean cron, List<Long> millIds) throws IOException {
        List<TransporterRegisterDTO> transporterList = transporterRegisterService.getTransporterRegister(startDate, endDate, cron, millIds);
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Sl No", "Date", "Vehicle No", "Invoice No", "Transporter Name",
                        "Rates", "Freight", "Advance Date", "Advance Amount",
                        "Balance", "Date of Payment", "Paid to/TDS", "Remarks")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (TransporterRegisterDTO transporter : transporterList) {
                csvPrinter.printRecord(
                        transporter.getSerialNo(),
                        Objects.requireNonNullElse(transporter.getDate(), "N/A"),
                        Objects.requireNonNullElse(transporter.getVehicleNo(), List.of("N/A")),
                        Objects.requireNonNullElse(transporter.getInvoiceNo(), "N/A"),
                        Objects.requireNonNullElse(transporter.getTransporterName(), "N/A"),
                        Objects.requireNonNullElse(transporter.getRate(), "N/A"),
                        Objects.requireNonNullElse(transporter.getFreightAmount(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(transporter.getAdvanceDate(), "N/A"),
                        Objects.requireNonNullElse(transporter.getAdvanceAmount(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(transporter.getBalance(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(transporter.getDateOfPayment(), "N/A"),
                        transporter.isPaidToTDS() ? "Yes" : "No",
                        Objects.requireNonNullElse(transporter.getRemarks(), "N/A")
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    /**
     * Generates CSV for Dispatch Deliveries.
     *
     * @param startDate the start date for the report
     * @param endDate   the end date for the report
     * @param cron      whether the report is generated by a cron job
     * @param millIds   the list of user IDs to include in the report
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateDispatchDeliveriesCSV(LocalDateTime startDate, LocalDateTime endDate, boolean cron, List<Long> millIds) throws IOException {
        List<DispatchDeliveryDTO> dispatchList = dispatchDeliveryService.getAllDispatchDeliveriesByDate(startDate, endDate, cron, millIds);
        List<ProductDTO> productList = productService.getAllProductsSKU();

        List<String> headers = new ArrayList<>(List.of(
                "SL no.", "Date", "IN", "OUT",
                "Vehicle no.", "Party name", "Unloading Charges", "Bill Weight", "Kanta Weight"
        ));
        for (ProductDTO product : productList) {
            headers.add(product.getProductSku());
        }
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(headers.toArray(new String[0]))
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {
            AtomicInteger slNo = new AtomicInteger(1);
            for (DispatchDeliveryDTO dispatch : dispatchList) {
                for (DeliveryLogDTO deliveryLog : dispatch.getDeliveryLog()) {
                    List<Object> row = new ArrayList<>();
                    row.add(slNo.getAndIncrement());
                    row.add(Objects.requireNonNullElse(dispatch.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"));
                    row.add(Objects.requireNonNullElse(deliveryLog.getInTime(), "N/A"));
                    row.add(Objects.requireNonNullElse(deliveryLog.getOutTime(), "N/A"));
                    row.add(Objects.requireNonNullElse(deliveryLog.getTruckName(), "N/A"));
                    row.add(Objects.requireNonNullElse(dispatch.getSenderName(), "N/A"));
                    row.add(Objects.requireNonNullElse(BigDecimalFormat.format(dispatch.getLoadingCharges()), "N/A"));
                    row.add(Objects.requireNonNullElse(BigDecimalFormat.format(dispatch.getBillWeight()), "N/A"));
                    row.add(Objects.requireNonNullElse(BigDecimalFormat.format(dispatch.getKathaWeight()), "N/A"));

                    Map<Long, BigDecimal> productQuantityMap = deliveryLog.getDispatchProducts().stream()
                            .collect(Collectors.toMap(
                                    DispatchProductsRecordDTO::getProductId,
                                    DispatchProductsRecordDTO::getQuantity,
                                    BigDecimal::add
                            ));

                    for (ProductDTO product : productList) {
                        row.add(productQuantityMap.getOrDefault(product.getId(), BigDecimal.ZERO));
                    }
                    csvPrinter.printRecord(row);
                }
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    public byte[] generateDispatchReportExcel(LocalDateTime startDate, LocalDateTime endDate, List<Long> millIds)
            throws IOException {
        List<DispatchDeliveryDTO> allDispatches = fetchDispatchDeliveriesForReport(startDate, endDate, millIds);
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Set<String> usedSheetNames = new HashSet<>();
            for (Long millId : millIds) {
                XSSFSheet sheet = workbook.createSheet(getMillSheetName(millId, usedSheetNames));
                List<DispatchDeliveryDTO> millDispatches = allDispatches.stream()
                        .filter(dispatch -> matchesDispatchReportMill(dispatch, millId))
                        .toList();
                writeDispatchReportSheet(sheet, workbook, millDispatches);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    public List<Attachment> buildDispatchReportAttachments(LocalDateTime startDate, LocalDateTime endDate,
                                                           List<Long> millIds) throws IOException {
        byte[] excelData = generateDispatchReportExcel(startDate, endDate, millIds);
        String fileName = millIds.size() == 1
                ? dispatchReportFileName(millIds.get(0))
                : "dispatch_report.xlsx";
        return List.of(new Attachment(fileName, EXCEL_CONTENT_TYPE, excelData));
    }

    private String dispatchReportFileName(Long millId) {
        return millRepo.findById(millId)
                .map(mill -> sanitizeReportFileName(mill.getMillName()) + "_dispatch_report.xlsx")
                .orElse("dispatch_report_mill_" + millId + ".xlsx");
    }

    private List<DispatchDeliveryDTO> fetchDispatchDeliveriesForReport(LocalDateTime startDate, LocalDateTime endDate,
                                                                     List<Long> millIds) {
        List<DispatchDeliveryDTO> dispatches = dispatchDeliveryService.getAllDispatchDeliveriesByDate(
                startDate, endDate, true, millIds);
        if (!dispatches.isEmpty()) {
            return dispatches;
        }
        if (millIds == null || millIds.isEmpty()) {
            return List.of();
        }
        log.warn("Dispatch report primary query returned no rows for mills {} between {} and {}. Trying DTO-level mill matching.",
                millIds, startDate, endDate);
        return dispatchDeliveryService.getAllDispatchDeliveriesByDateWithoutMillFilter(startDate, endDate).stream()
                .filter(dispatch -> matchesDispatchReportMill(dispatch, millIds))
                .toList();
    }

    private boolean matchesDispatchReportMill(DispatchDeliveryDTO dispatch, Long millId) {
        return matchesDispatchReportMill(dispatch, List.of(millId));
    }

    private boolean matchesDispatchReportMill(DispatchDeliveryDTO dispatch, List<Long> millIds) {
        if (millIds == null || millIds.isEmpty()) {
            return true;
        }
        if (matchesAnyMill(dispatch.getAssociatedMillIds(), millIds)) {
            return true;
        }
        ProductSaudaResponseDTO sauda = dispatch.getProductSaudaResponseDTO();
        if (sauda == null) {
            return false;
        }
        if (matchesAnyMill(sauda.getAssociatedMillIds(), millIds)) {
            return true;
        }
        PurchaseOrderInformationDTO purchaseOrder = sauda.getPurchaseOrderInformation();
        return purchaseOrder != null && matchesAnyMill(purchaseOrder.getAssociatedMillIds(), millIds);
    }

    private void writeDispatchReportSheet(XSSFSheet sheet, XSSFWorkbook workbook, List<DispatchDeliveryDTO> dispatchList)
            throws IOException {
        List<String> productSkus = collectDispatchReportProductSkus(dispatchList);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        XSSFCellStyle headerStyle = workbook.createCellStyle();
        XSSFFont boldFont = workbook.createFont();
        boldFont.setBold(true);
        headerStyle.setFont(boldFont);
        applyExcelBorder(headerStyle);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFCellStyle dataStyle = workbook.createCellStyle();
        applyExcelBorder(dataStyle);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        List<String> headers = new ArrayList<>(Arrays.asList(DISPATCH_REPORT_FIXED_COLUMNS));
        headers.addAll(productSkus);

        XSSFRow headerRow = sheet.createRow(0);
        headerRow.setHeight((short) 520);
        for (int columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            XSSFCell cell = headerRow.createCell(columnIndex);
            cell.setCellValue(headers.get(columnIndex));
            cell.setCellStyle(headerStyle);
        }

        AtomicInteger srNo = new AtomicInteger(1);
        int rowNum = 1;
        for (DispatchDeliveryDTO dispatch : dispatchList) {
            List<DeliveryLogDTO> deliveryLogs = Objects.requireNonNullElse(
                    dispatch.getDeliveryLog(), List.<DeliveryLogDTO>of());
            if (deliveryLogs.isEmpty()) {
                writeDispatchReportRow(sheet, rowNum++, dispatch, null, productSkus, dateFormatter,
                        srNo.getAndIncrement(), dataStyle);
                continue;
            }
            for (DeliveryLogDTO deliveryLog : deliveryLogs) {
                writeDispatchReportRow(sheet, rowNum++, dispatch, deliveryLog, productSkus, dateFormatter,
                        srNo.getAndIncrement(), dataStyle);
            }
        }

        for (int columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            sheet.autoSizeColumn(columnIndex);
        }
    }

    private void writeDispatchReportRow(XSSFSheet sheet, int rowNum, DispatchDeliveryDTO dispatch,
                                        DeliveryLogDTO deliveryLog, List<String> productSkus,
                                        DateTimeFormatter dateFormatter, int srNo, XSSFCellStyle dataStyle) {
        ProductSaudaResponseDTO sauda = dispatch.getProductSaudaResponseDTO();
        PurchaseOrderInformationDTO purchaseOrder = sauda != null ? sauda.getPurchaseOrderInformation() : null;

        XSSFRow row = sheet.createRow(rowNum);
        createExcelCell(row, 0, String.valueOf(srNo), dataStyle);
        createExcelCell(row, 1, dispatch.getCreatedAt() != null ? dispatch.getCreatedAt().format(dateFormatter) : "", dataStyle);
        createExcelCell(row, 2, sauda != null ? Objects.requireNonNullElse(sauda.getProductSaudaId(), "") : "", dataStyle);
        createExcelCell(row, 3, purchaseOrder != null ? Objects.requireNonNullElse(purchaseOrder.getPurchaseOrderNumber(), "") : "", dataStyle);
        createExcelCell(row, 4, resolveDispatchPartyName(dispatch, sauda), dataStyle);
        createExcelCell(row, 5, sauda != null ? Objects.requireNonNullElseGet(sauda.getBroker(), BrokerDTO::new).getName() : "", dataStyle);
        createExcelCell(row, 6, formatDeliveryTypeForReport(
                dispatch.getDeliveryType() != null ? dispatch.getDeliveryType()
                        : sauda != null ? sauda.getDeliveryType() : null), dataStyle);
        createExcelCell(row, 7, formatDispatchTypeForReport(dispatch.getDispatchType()), dataStyle);
        createExcelCell(row, 8, formatDispatchStatusForReport(dispatch.getDispatchStatus()), dataStyle);
        createExcelCell(row, 9, Objects.requireNonNullElse(dispatch.getSenderName(), ""), dataStyle);
        createExcelCell(row, 10, deliveryLog != null ? Objects.requireNonNullElse(deliveryLog.getTruckName(), "") : "", dataStyle);
        createExcelCell(row, 11, deliveryLog != null ? Objects.requireNonNullElse(deliveryLog.getInTime(), "") : "", dataStyle);
        createExcelCell(row, 12, deliveryLog != null ? Objects.requireNonNullElse(deliveryLog.getOutTime(), "") : "", dataStyle);
        createExcelCell(row, 13, deliveryLog != null ? Objects.requireNonNullElse(deliveryLog.getTransporterName(), "") : "", dataStyle);
        createExcelCell(row, 14, resolveDispatchChallanNumbers(dispatch, purchaseOrder), dataStyle);
        createExcelCell(row, 15, formatReportNumber(dispatch.getLoadingCharges()), dataStyle);
        createExcelCell(row, 16, formatReportNumber(dispatch.getBillWeight()), dataStyle);
        createExcelCell(row, 17, formatReportNumber(dispatch.getKathaWeight()), dataStyle);
        createExcelCell(row, 18, purchaseOrder != null ? formatReportNumber(purchaseOrder.getBillingAmount()) : "", dataStyle);
        createExcelCell(row, 19, Objects.requireNonNullElse(dispatch.getTallyVoucherNumber(), ""), dataStyle);
        createExcelCell(row, 20, Objects.requireNonNullElse(dispatch.getBiltyNo(), ""), dataStyle);

        Map<String, BigDecimal> productQuantityMap = deliveryLog != null
                ? Objects.requireNonNullElse(deliveryLog.getDispatchProducts(), List.<DispatchProductsRecordDTO>of()).stream()
                .collect(Collectors.toMap(
                        this::resolveDispatchProductSku,
                        DispatchProductsRecordDTO::getQuantity,
                        BigDecimal::add,
                        LinkedHashMap::new
                ))
                : Map.of();

        for (int productIndex = 0; productIndex < productSkus.size(); productIndex++) {
            String sku = productSkus.get(productIndex);
            BigDecimal quantity = productQuantityMap.getOrDefault(sku, BigDecimal.ZERO);
            createExcelCell(row, DISPATCH_REPORT_FIXED_COLUMNS.length + productIndex,
                    quantity.compareTo(BigDecimal.ZERO) > 0 ? formatReportNumber(quantity) : "", dataStyle);
        }
    }

    private List<String> collectDispatchReportProductSkus(List<DispatchDeliveryDTO> dispatchList) {
        Set<String> productSkus = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (DispatchDeliveryDTO dispatch : dispatchList) {
            for (DeliveryLogDTO deliveryLog : Objects.requireNonNullElse(
                    dispatch.getDeliveryLog(), List.<DeliveryLogDTO>of())) {
                for (DispatchProductsRecordDTO product : Objects.requireNonNullElse(
                        deliveryLog.getDispatchProducts(), List.<DispatchProductsRecordDTO>of())) {
                    String sku = resolveDispatchProductSku(product);
                    if (StringUtils.hasLength(sku)) {
                        productSkus.add(sku);
                    }
                }
            }
        }
        return new ArrayList<>(productSkus);
    }

    private String resolveDispatchPartyName(DispatchDeliveryDTO dispatch, ProductSaudaResponseDTO sauda) {
        if (sauda != null && sauda.getCustomer() != null && StringUtils.hasLength(sauda.getCustomer().getName())) {
            return sauda.getCustomer().getName();
        }
        return Objects.requireNonNullElse(dispatch.getSenderName(), "");
    }

    private String resolveDispatchChallanNumbers(DispatchDeliveryDTO dispatch, PurchaseOrderInformationDTO purchaseOrder) {
        if (purchaseOrder != null && purchaseOrder.getChallans() != null && !purchaseOrder.getChallans().isEmpty()) {
            return purchaseOrder.getChallans().stream()
                    .map(DeliveryChallanDTO::getChallanNumber)
                    .filter(StringUtils::hasLength)
                    .distinct()
                    .collect(Collectors.joining(", "));
        }
        return dispatch.getChallanId() != null ? String.valueOf(dispatch.getChallanId()) : "";
    }

    private String resolveDispatchProductSku(DispatchProductsRecordDTO product) {
        if (product.getProduct() != null) {
            String sku = resolveProductSku(product.getProduct());
            if (StringUtils.hasLength(sku)) {
                return sku;
            }
        }
        return Objects.requireNonNullElse(product.getProductName(), "");
    }

    private String formatDispatchTypeForReport(DispatchType dispatchType) {
        if (dispatchType == null) {
            return "";
        }
        return switch (dispatchType) {
            case CASH -> "Cash";
            case CREDIT -> "Credit";
        };
    }

    private String formatDispatchStatusForReport(DispatchStatus dispatchStatus) {
        if (dispatchStatus == null) {
            return "";
        }
        return dispatchStatus.name().replace('_', ' ');
    }

    /**
     * Generates CSV for Shooting Reports.
     *
     * @param startDate the start date for the report
     * @param endDate   the end date for the report
     * @param cron      whether the report is generated by a cron job
     * @param millIds   the list of user IDs to include in the report
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateShootingReportCSV(LocalDateTime startDate, LocalDateTime endDate, boolean cron, List<Long> millIds,
                                            String shiftId, String shift) throws IOException {
        List<ShootingDTO> shootingList = shootingReportService.getShootingReport(startDate, endDate, cron, millIds, shiftId, shift);
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Shift Name", "Shift ID", "Start Date", "Whole meal", "Cleaning", "Light", "Total", "Power Factor", "Dry Wheat Moisture",
                        "Total-Time", "Total Bags", "Bags", "Quantity")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (ShootingDTO shooting : shootingList) {
                BigDecimal wholeMeal = Objects.requireNonNullElse(shooting.getWholeMeal(), BigDecimal.ZERO);
                BigDecimal cleaning = Objects.requireNonNullElse(shooting.getCleaning(), BigDecimal.ZERO);
                BigDecimal light = Objects.requireNonNullElse(shooting.getLight(), BigDecimal.ZERO);
                BigDecimal millUnits = Objects.requireNonNullElse(shooting.getMillDetails(), List.<MillUnitConsumtionDTO>of())
                        .stream()
                        .map(MillUnitConsumtionDTO::getMillBagsQuantity)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                csvPrinter.printRecord(
                        Objects.requireNonNullElse(shooting.getShiftName(), "N/A"),
                        Objects.requireNonNullElse(shooting.getShiftId(), "N/A"),
                        Objects.requireNonNullElse(shooting.getConsumptionFrom(), "N/A"),
                        wholeMeal,
                        cleaning,
                        light,
                        wholeMeal.add(cleaning).add(light).add(millUnits),
                        Objects.requireNonNullElse(shooting.getPowerFactor(), "N/A"),
                        Objects.requireNonNullElse(shooting.getDryWheatMoisture(), "N/A"),
                        Objects.nonNull(shooting.getConsumptionFrom()) && Objects.nonNull(shooting.getConsumptionTo())
                                ? shooting.getConsumptionTo().minusSeconds(shooting.getConsumptionFrom().getSecond())
                                : "N/A",
                        Objects.requireNonNullElse(shooting.getBagDetails(), List.<BagDetailsDTO>of()).stream()
                                .map(BagDetailsDTO::getBagCount)
                                .filter(Objects::nonNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add),
                        Objects.requireNonNullElse(shooting.getBagDetails(), List.<BagDetailsDTO>of()).stream()
                                .map(BagDetailsDTO::getBagSize)
                                .filter(Objects::nonNull)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)
                        // Quantity calculation logic
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    /**
     * Generates CSV for Requisition.
     *
     * @param startDate the start date for the report
     * @param endDate   the end date for the report
     * @param millIds   the list of user IDs to include in the report
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateRequisitionCSV(LocalDateTime startDate, LocalDateTime endDate, List<Long> millIds) throws IOException {
        List<InventoryRequestResponseDTO> requisitionList = inventoryActionService.getAllInventoryReportByDateAccept(startDate, endDate, millIds, null);
        long slNo = 1L;
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Sl NO.", "Requisition Id", "Date", "Purpose", "Status", "Type", "Urgent", "Item", "Mill")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (InventoryRequestResponseDTO requisition : requisitionList) {
                String inventoryNames = requisition.getInventoryList().stream()
                        .map(InventoryRequestDTO::getInventory)
                        .filter(Objects::nonNull)
                        .map(InventoryDTO::getName)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.joining(", "));
                csvPrinter.printRecord(
                        slNo++,
                        Objects.requireNonNullElse(requisition.getRequisitionID(), "N/A"),
                        Objects.requireNonNullElse(requisition.getLatestTimeStamp(), "N/A"),
                        Objects.requireNonNullElse(requisition.getPurpose(), "N/A"),
                        Objects.requireNonNullElse(requisition.getRequestStatus(), "N/A"),
                        Objects.requireNonNullElse(requisition.getType(), "N/A"),
                        requisition.isUrgent() ? "Yes" : "No",
                        inventoryNames,
                        requisition.getMills() != null ? requisition.getMills().stream().map(MillDTO::getMillName).collect(Collectors.joining(", ")) : "N/A"
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    /**
     * Generates CSV for Sauda Outstanding Report.
     *
     * @return the generated CSV as a byte array
     */
    @SneakyThrows
    public byte[] pendingSaudaReportForSales(List<Long> millIds) {
        List<ProductSaudaResponseDTO> orderInformationDTOS;
        LocalDateTime finantialYearStartDate = getFinancialYearStartDate(LocalDateTime.now());
        LocalDateTime currentDate = LocalDateTime.now();
        if (!millIds.isEmpty()) {
            orderInformationDTOS = productSaudaResponseRepo.findAllPendingSaudaWithMillBetweenFinancialYear(ProductResponse.SCHEDULED.name(), finantialYearStartDate, LocalDateTime.now(), objectMapper.writeValueAsString(millIds)).stream().map(this::mapFromProductSaudaResponseEntity).toList();
        } else {
            orderInformationDTOS = productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(ProductResponse.SCHEDULED, finantialYearStartDate, currentDate).stream().map(this::mapFromProductSaudaResponseEntity).toList();
        }
        List<ProductDTO> productNames = productService.getAllProductsSKU();
        List<String> headers = new ArrayList<>();
        headers.add("Sauda ID");
        headers.add("Date");
        headers.add("Party");
        headers.add("Broker");
        headers.add("Delivery Type");
        for (ProductDTO productDTO : productNames) {
            headers.add(productDTO.getProductSku());
        }

        String[] headerList = new String[headers.size()];
        for (int i = 0; i < headers.size(); i++) {
            headerList[i] = headers.get(i);
        }

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(headerList)
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (ProductSaudaResponseDTO productSaudaResponse : orderInformationDTOS) {
                List<Object> row = new ArrayList<>();

                row.add(Objects.requireNonNullElse(productSaudaResponse.getProductSaudaId(), "N/A"));
                row.add(Objects.requireNonNullElse(productSaudaResponse.getPurchaseOrderInformation().getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"));
                row.add(Objects.requireNonNullElseGet(productSaudaResponse.getCustomer(), CustomerDto::new).getName());
                row.add(Objects.requireNonNullElseGet(productSaudaResponse.getBroker(), BrokerDTO::new).getName());
                row.add(Objects.requireNonNullElse(productSaudaResponse.getDeliveryType(), DeliveryType.EX_MILL));
                for (ProductDTO productDTO : productNames) {
                    row.add(returnProductQuantity(productSaudaResponse.getPurchaseOrderInformation().getProduct(), productDTO.getId()));
                }
                csvPrinter.printRecord(row);
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Generates Excel for Sauda Outstanding Report using pending-sauda API data.
     */
    public byte[] generateSaudaOutStandingReport(List<Long> millIds) throws JsonProcessingException {
        LocalDateTime startDate = LocalDate.now().atTime(0, 0, 0);
        LocalDateTime endDate = LocalDate.now().atTime(23, 59, 59);
        return generateSaudaOutstandingReportExcel(startDate, endDate, resolveDailyInwardReportMillIds(millIds));
    }

    public byte[] generateSaudaOutstandingReportExcel(LocalDateTime startDate, LocalDateTime endDate, List<Long> millIds)
            throws JsonProcessingException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Set<String> usedSheetNames = new HashSet<>();
            for (Long millId : millIds) {
                XSSFSheet sheet = workbook.createSheet(getMillSheetName(millId, usedSheetNames));
                writeSaudaOutstandingReportSheet(sheet, workbook, startDate, endDate, millId);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Attachment> buildSaudaOutstandingReportAttachments(LocalDateTime startDate, LocalDateTime endDate,
                                                                   List<Long> millIds) throws JsonProcessingException {
        byte[] excelData = generateSaudaOutstandingReportExcel(startDate, endDate, millIds);
        String fileName = millIds.size() == 1
                ? saudaOutstandingReportFileName(millIds.get(0))
                : "sauda_outstanding_report.xlsx";
        return List.of(new Attachment(fileName, EXCEL_CONTENT_TYPE, excelData));
    }

    private String saudaOutstandingReportFileName(Long millId) {
        return millRepo.findById(millId)
                .map(mill -> sanitizeReportFileName(mill.getMillName()) + "_sauda_outstanding.xlsx")
                .orElse("sauda_outstanding_mill_" + millId + ".xlsx");
    }

    private void writeSaudaOutstandingReportSheet(XSSFSheet sheet, XSSFWorkbook workbook, LocalDateTime startDate,
                                                  LocalDateTime endDate, Long millId) throws JsonProcessingException {
        List<ProductSaudaResponseDTO> pendingSaudas = fetchAllPendingSaudaForReport(startDate, endDate, List.of(millId));
        List<String> productSkus = collectOutstandingProductSkus(pendingSaudas);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        XSSFCellStyle headerStyle = workbook.createCellStyle();
        XSSFFont boldFont = workbook.createFont();
        boldFont.setBold(true);
        headerStyle.setFont(boldFont);
        applyExcelBorder(headerStyle);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFCellStyle dataStyle = workbook.createCellStyle();
        applyExcelBorder(dataStyle);
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        List<String> headers = new ArrayList<>(Arrays.asList(SAUDA_OUTSTANDING_FIXED_COLUMNS));
        headers.addAll(productSkus);

        XSSFRow headerRow = sheet.createRow(0);
        headerRow.setHeight((short) 520);
        for (int columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            XSSFCell cell = headerRow.createCell(columnIndex);
            cell.setCellValue(headers.get(columnIndex));
            cell.setCellStyle(headerStyle);
        }

        Map<String, BigDecimal> productQuantityTotals = new LinkedHashMap<>();
        productSkus.forEach(sku -> productQuantityTotals.put(sku, BigDecimal.ZERO));

        int rowNum = 1;
        for (ProductSaudaResponseDTO sauda : pendingSaudas) {
            Map<String, ProductBagMappingDTO> productsBySku = mapProductsBySku(
                    sauda.getPurchaseOrderInformation() != null
                            ? sauda.getPurchaseOrderInformation().getProduct()
                            : List.of());

            XSSFRow row = sheet.createRow(rowNum++);
            createExcelCell(row, 0, Objects.requireNonNullElse(sauda.getProductSaudaId(), ""), dataStyle);
            createExcelCell(row, 1, sauda.getCreatedAt() != null ? sauda.getCreatedAt().format(dateFormatter) : "", dataStyle);
            createExcelCell(row, 2, Objects.requireNonNullElseGet(sauda.getCustomer(), CustomerDto::new).getName(), dataStyle);
            createExcelCell(row, 3, Objects.requireNonNullElseGet(sauda.getBroker(), BrokerDTO::new).getName(), dataStyle);
            createExcelCell(row, 4, formatDeliveryTypeForReport(sauda.getDeliveryType()), dataStyle);
            createExcelCell(row, 5, resolveSaudaTypeForReport(sauda), dataStyle);
            createExcelNumericCell(row, 6, resolveSaudaTotalQuantityInQuintals(sauda), dataStyle);
            createExcelNumericCell(row, 7, resolveSaudaDispatchedQuantityInQuintals(sauda), dataStyle);
            createExcelNumericCell(row, 8, resolveSaudaBalanceQuantityInQuintals(sauda), dataStyle);

            for (int productIndex = 0; productIndex < productSkus.size(); productIndex++) {
                String sku = productSkus.get(productIndex);
                ProductBagMappingDTO product = productsBySku.get(sku);
                BigDecimal outstandingQuantity = getOutstandingProductQuantity(product);
                createExcelCell(row, SAUDA_OUTSTANDING_FIXED_COLUMNS.length + productIndex,
                        formatSaudaOutstandingProductCell(product), dataStyle);
                if (outstandingQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    productQuantityTotals.merge(sku, outstandingQuantity, BigDecimal::add);
                }
            }
        }

        if (!pendingSaudas.isEmpty()) {
            XSSFRow totalRow = sheet.createRow(rowNum);
            createExcelCell(totalRow, 0, "Total", dataStyle);
            for (int columnIndex = 1; columnIndex < SAUDA_OUTSTANDING_FIXED_COLUMNS.length; columnIndex++) {
                createExcelCell(totalRow, columnIndex, "", dataStyle);
            }
            for (int productIndex = 0; productIndex < productSkus.size(); productIndex++) {
                String sku = productSkus.get(productIndex);
                BigDecimal totalQuantity = productQuantityTotals.getOrDefault(sku, BigDecimal.ZERO);
                String footerValue = totalQuantity.compareTo(BigDecimal.ZERO) > 0
                        ? formatSaudaOutstandingQuantity(totalQuantity) + " / ₹ 0 per Bag"
                        : "";
                createExcelCell(totalRow, SAUDA_OUTSTANDING_FIXED_COLUMNS.length + productIndex, footerValue, dataStyle);
            }
        }

        for (int columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            sheet.autoSizeColumn(columnIndex);
        }
    }

    private List<ProductSaudaResponseDTO> fetchAllPendingSaudaForReport(LocalDateTime startDate, LocalDateTime endDate,
                                                                        List<Long> millIds) throws JsonProcessingException {
        List<ProductSaudaResponseDTO> pendingSaudas = new ArrayList<>();
        int page = 0;
        while (true) {
            ContainWithPageInformation result = productSaudaService.getSalesPendingSauda(
                    millIds,
                    LocalDateTime.now(),
                    startDate,
                    endDate,
                    null,
                    page,
                    SAUDA_OUTSTANDING_PAGE_SIZE,
                    null
            );
            if (result.Content() instanceof List<?> content) {
                content.stream()
                        .filter(ProductSaudaResponseDTO.class::isInstance)
                        .map(ProductSaudaResponseDTO.class::cast)
                        .forEach(pendingSaudas::add);
            }
            if (page + 1 >= result.pagination().totalPages()) {
                break;
            }
            page++;
        }
        return pendingSaudas;
    }

    private List<String> collectOutstandingProductSkus(List<ProductSaudaResponseDTO> pendingSaudas) {
        Set<String> productSkus = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (ProductSaudaResponseDTO sauda : pendingSaudas) {
            if (sauda.getPurchaseOrderInformation() == null || sauda.getPurchaseOrderInformation().getProduct() == null) {
                continue;
            }
            for (ProductBagMappingDTO product : sauda.getPurchaseOrderInformation().getProduct()) {
                if (getOutstandingProductQuantity(product).compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                String sku = resolveProductSku(product);
                if (StringUtils.hasLength(sku)) {
                    productSkus.add(sku);
                }
            }
        }
        return new ArrayList<>(productSkus);
    }

    private Map<String, ProductBagMappingDTO> mapProductsBySku(List<ProductBagMappingDTO> products) {
        Map<String, ProductBagMappingDTO> productsBySku = new HashMap<>();
        if (products == null) {
            return productsBySku;
        }
        for (ProductBagMappingDTO product : products) {
            String sku = resolveProductSku(product);
            if (StringUtils.hasLength(sku)) {
                productsBySku.putIfAbsent(sku, product);
            }
        }
        return productsBySku;
    }

    private String resolveProductSku(ProductBagMappingDTO product) {
        if (product == null) {
            return "";
        }
        if (StringUtils.hasLength(product.getProductSKU())) {
            return product.getProductSKU();
        }
        if (product.getProduct() != null && StringUtils.hasLength(product.getProduct().getProductSku())) {
            return product.getProduct().getProductSku();
        }
        return "";
    }

    private BigDecimal getOutstandingProductQuantity(ProductBagMappingDTO product) {
        if (product == null || product.getProduct() == null) {
            return BigDecimal.ZERO;
        }
        ProductDTO productDetails = product.getProduct();
        if ("BAG".equalsIgnoreCase(productDetails.getType())) {
            return Objects.requireNonNullElse(productDetails.getQuantityPerBag(), BigDecimal.ZERO);
        }
        return Objects.requireNonNullElse(productDetails.getQuantityPerUnit(), BigDecimal.ZERO);
    }

    private String formatSaudaOutstandingProductCell(ProductBagMappingDTO product) {
        BigDecimal outstandingQuantity = getOutstandingProductQuantity(product);
        if (outstandingQuantity.compareTo(BigDecimal.ZERO) <= 0) {
            return "";
        }
        BigDecimal price = product.getProduct() != null
                ? Objects.requireNonNullElse(product.getProduct().getSaudaAmount(), BigDecimal.ZERO)
                : BigDecimal.ZERO;
        return formatSaudaOutstandingQuantity(outstandingQuantity)
                + " Bag / ₹ "
                + formatSaudaOutstandingPrice(price)
                + " per Bag";
    }

    private String formatSaudaOutstandingQuantity(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private String formatSaudaOutstandingPrice(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private String formatDeliveryTypeForReport(DeliveryType deliveryType) {
        if (deliveryType == null) {
            return "";
        }
        return switch (deliveryType) {
            case EX_MILL -> "Ex Mill";
            case FOR -> "FOR";
        };
    }

    private String resolveSaudaTypeForReport(ProductSaudaResponseDTO sauda) {
        boolean openSauda = sauda.isOpenSauda();
        if (!openSauda && sauda.getPurchaseOrderInformation() != null) {
            openSauda = sauda.getPurchaseOrderInformation().isOpenSauda();
        }
        return openSauda ? "Open" : "Direct";
    }

    private BigDecimal resolveSaudaTotalQuantityInQuintals(ProductSaudaResponseDTO sauda) {
        if (sauda.getTotalQuantityInQuintals() != null) {
            return sauda.getTotalQuantityInQuintals();
        }
        if (sauda.getPurchaseOrderInformation() != null
                && sauda.getPurchaseOrderInformation().getTotalQuantityInQuintals() != null) {
            return sauda.getPurchaseOrderInformation().getTotalQuantityInQuintals();
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal resolveSaudaDispatchedQuantityInQuintals(ProductSaudaResponseDTO sauda) {
        if (sauda.getDispatchedQuantityInQuintals() != null) {
            return sauda.getDispatchedQuantityInQuintals();
        }
        if (sauda.getPurchaseOrderInformation() != null
                && sauda.getPurchaseOrderInformation().getDispatchedQuantityInQuintals() != null) {
            return sauda.getPurchaseOrderInformation().getDispatchedQuantityInQuintals();
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal resolveSaudaBalanceQuantityInQuintals(ProductSaudaResponseDTO sauda) {
        if (sauda.getBalanceQuantityInQuintals() != null) {
            return sauda.getBalanceQuantityInQuintals();
        }
        if (sauda.getPurchaseOrderInformation() != null
                && sauda.getPurchaseOrderInformation().getBalanceQuantityInQuintals() != null) {
            return sauda.getPurchaseOrderInformation().getBalanceQuantityInQuintals();
        }
        return BigDecimal.ZERO;
    }

    private void createExcelNumericCell(XSSFRow row, int columnIndex, BigDecimal value, XSSFCellStyle style) {
        XSSFCell cell = row.createCell(columnIndex);
        if (value != null) {
            cell.setCellValue(value.doubleValue());
        } else {
            cell.setBlank();
        }
        cell.setCellStyle(style);
    }

    public byte[] generateStockSummary(List<Long> millIds) throws JsonProcessingException {
        WheatStockRangeSummaryDTO wheatStockSummary = getStockSummaryForDate(LocalDate.now());

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Product Name", "Opening", "Production", "Repackaging", "Dispatch", "Adjustment", "Closing")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (ProductStockRangeDTO productStock : Objects.requireNonNullElse(
                    wheatStockSummary.getProductStocks(), List.<ProductStockRangeDTO>of())) {
                StockStatementDTO stock = getLastStockEntry(productStock);
                if (stock == null) {
                    continue;
                }
                csvPrinter.printRecord(
                        resolveProductDisplayName(productStock, stock),
                        Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getDispatch(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getClosing(), BigDecimal.ZERO)
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private WheatStockRangeSummaryDTO getStockSummaryForDate(LocalDate reportDate) throws JsonProcessingException {
        return wheatStockService.getWheatStockSummeryByDateRange(reportDate, reportDate);
    }

    private StockStatementDTO getLastStockEntry(ProductStockRangeDTO productStock) {
        List<StockStatementDTO> stock = Objects.requireNonNullElse(productStock.getStock(), List.of());
        return stock.isEmpty() ? null : stock.get(stock.size() - 1);
    }

    private String resolveProductDisplayName(ProductStockRangeDTO productStock, StockStatementDTO stock) {
        if (stock.getProductSKU() != null) {
            return stock.getProductSKU();
        }
        ProductBagMappingDTO mapping = productStock.getProductBagMapping();
        if (mapping != null && mapping.getProductSKU() != null) {
            return mapping.getProductSKU();
        }
        if (mapping != null && mapping.getProduct() != null && mapping.getProduct().getProductSku() != null) {
            return mapping.getProduct().getProductSku();
        }
        return "N/A";
    }

    /**
     * Generates CSV for Monthly Consumption Report.
     *
     * @param millIds the list of mill IDs to include in the report
     * @return the generated CSV as a byte array
     */
    public byte[] generateMonthlyConsumptionReport(List<Long> millIds) {
        Set<String> allProductSku = inventoryService.getInventoryInformationForProduction(millIds.get(0)).stream().map(
                inventory -> inventory.products().stream().map(
                        products -> products.productSpecs().stream().map(
                                InventoryProductSpec::stockKeepingUnit
                        ).toList()
                ).flatMap(Collection::stream).toList()
        ).flatMap(Collection::stream).collect(Collectors.toSet());

        LocalDateTime fromDate = LocalDateTime.now().minusMonths(4);
        Map<String, List<Map<String, JsonNode>>> reportData = allProductSku.stream().map(
                productSku -> Map.of(productSku, inventoryService.getInventoryMonthlyConsumptionReport(fromDate.toLocalDate(), LocalDate.now(), productSku, millIds))
        ).collect(Collectors.toMap(
                data -> data.keySet().iterator().next(),
                data -> data.values().iterator().next()
        ));

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Month", "Product", "Opening", "Received", "Issue", "Palti", "Production", "Unused", "Shortage", "Excess", "Closing")
                .build();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             CSVPrinter csvPrinter = new CSVPrinter(new OutputStreamWriter(out), csvFormat)) {

            for (Map.Entry<String, List<Map<String, JsonNode>>> entry : reportData.entrySet()) {
                List<Map<String, JsonNode>> monthlyDataList = entry.getValue();

                for (Map<String, JsonNode> data : monthlyDataList) {
                    csvPrinter.printRecord(
                            getJsonValue(data, "month", null),
                            getJsonValue(data, "inventory", "name") + " " + getJsonValue(data, "inventory", "productSpecs"),
                            getJsonValue(data, "information", "openingStock"),
                            getJsonValue(data, "information", "receivedStock"),
                            getJsonValue(data, "information", "issuedStock"),
                            getJsonValue(data, "information", "paltiStock"),
                            getJsonValue(data, "information", "productionStock"),
                            getJsonValue(data, "information", "unusedStock"),
                            getJsonValue(data, "information", "shortageStock"),
                            getJsonValue(data, "information", "excessStock"),
                            getJsonValue(data, "information", "closingStock")
                    );
                }
            }
            csvPrinter.flush();
            return out.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException("Error generating CSV report", e);
        }
    }

    /**
     * Generates CSV for Production Shift Report.
     *
     * @param requestTime the request time for the report
     * @param millId      the mill ID to include in the report
     * @return the generated CSV as a byte array
     */
    @SneakyThrows
    public byte[] generateProductionShiftCSVFromDTO(LocalDateTime requestTime, Long millId) {
        ProductionTableDTO tableDTO = getMergedProductionShiftTable(requestTime, millId);
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT)) {

            // Generate headers
            List<String> headers = new ArrayList<>();
            headers.add("Hour");
            tableDTO.getHeaderInformation().stream()
                    .filter(h -> h.getSubHeaders() != null && !h.getSubHeaders().isEmpty())
                    .forEach(header -> {
                        for (String subHeader : header.getSubHeaders()) {
                            headers.add(header.getHeaderName() + " (" + subHeader + ")");
                        }
                    });
            headers.add("Total");
            csvPrinter.printRecord(headers);

            // Generate rows
            for (ShiftReportDTO row : tableDTO.getBodyInformation()) {
                List<String> record = new ArrayList<>();
                record.add(row.getFirstColumnInfo());

                BigDecimal total = BigDecimal.ZERO;
                for (ProductDetailsDTO product : row.getProductDetails()) {
                    List<String> weights = product.getTotalWeight();
                    record.addAll(weights);
                    for (String weight : weights) {
                        total = StringUtils.hasLength(weight) && !weight.equals("--") ? total.add(new BigDecimal(weight)) : total;
                    }
                }
                record.add(BigDecimalFormat.format(total));
                csvPrinter.printRecord(record);
            }

            List<String> total = new ArrayList<>();
            BigDecimal totalWeight = BigDecimal.ZERO;
            total.add("Total");
            for (FooterInformation row : tableDTO.getFooterInformation()) {
                for (BigDecimal product : row.getTotalAmounts()) {
                    total.add(BigDecimalFormat.format(product));
                    totalWeight = totalWeight.add(Objects.requireNonNullElse(product, BigDecimal.ZERO));
                }
            }
            total.add(BigDecimalFormat.format(totalWeight));
            csvPrinter.printRecord(total);

            List<String> adjustment = new ArrayList<>();
            BigDecimal adjustmentWeight = BigDecimal.ZERO;
            adjustment.add("Adjustment");
            int length = 0;
            for (FooterInformation row : tableDTO.getAdjustmentInformation()) {
                for (BigDecimal product : row.getTotalAmounts()) {
                    length++;
                    adjustment.add(BigDecimalFormat.format(product));
                    adjustmentWeight = adjustmentWeight.add(Objects.requireNonNullElse(product, BigDecimal.ZERO));
                }
            }
            adjustment.add(BigDecimalFormat.format(adjustmentWeight));
            csvPrinter.printRecord(adjustment);

            List<String> netTotal = new ArrayList<>(Collections.nCopies(length + 1, ""));
            netTotal.add(BigDecimalFormat.format(
                    totalWeight.subtract(
                            adjustmentWeight
                    )
            ));
            csvPrinter.printRecord(netTotal);

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
    }

    private String formatReportNumber(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    private String getQcValue(QualityCheckReportDTO report, java.util.function.Function<QualityCheckReportDTO, String> extractor) {
        if (!isValidQcReport(report)) {
            return "";
        }
        return Objects.requireNonNullElse(extractor.apply(report), "");
    }

    private String getAvgQcValue(QualityCheckReportDTO report, java.util.function.Function<QualityCheckReportDTO, String> extractor) {
        if (!isValidAvgQcReport(report)) {
            return "";
        }
        return Objects.requireNonNullElse(extractor.apply(report), "");
    }

    private boolean isValidAvgQcReport(QualityCheckReportDTO report) {
        if (report == null) {
            return false;
        }
        return StringUtils.hasLength(report.getMoisture())
                || StringUtils.hasLength(report.getHectorLiter())
                || StringUtils.hasLength(report.getRefraction())
                || StringUtils.hasLength(report.getGluten());
    }

    private boolean isValidQcReport(QualityCheckReportDTO report) {
        if (report == null || report.getId() == null || report.getId() <= 0) {
            return false;
        }
        return !"QC_NOT_STARTED".equalsIgnoreCase(report.getStatus());
    }

    /**
     * Calculates the serial number (SL No.) for a given list.
     * <p>
     * Logic:
     * - Iterates through the list and increments a counter for each element.
     * - Returns the total count as the serial number.
     *
     * @param array The list for which the serial number is calculated.
     * @return The calculated serial number.
     */
    private int calculateSLNo(List<?> array) {
        int slNo = 0;
        for (int i = 0; i < array.size(); i++) {
            slNo++;
        }
        return slNo;
    }

    /**
     * Extracts a value from a JSON node based on the provided key and subKey.
     * <p>
     * Logic:
     * - If the key is "month", it retrieves the "month" node and returns its text value.
     * - If the key is "inventory", it navigates to the "inventory" node under "information" and retrieves the subKey's value.
     * If the value is null or empty, it returns "--".
     * - For other keys, it navigates to the "information" node and retrieves the subKey's value.
     * If the value is null, it returns "0".
     * - Ensures that null or invalid values are handled gracefully.
     *
     * @param data   The map containing JSON nodes.
     * @param key    The primary key to locate the JSON node.
     * @param subKey The subKey to extract the value from the node.
     * @return The extracted value as a string.
     */
    private String getJsonValue(Map<String, JsonNode> data, String key, String subKey) {
        JsonNode node;
        if (key.equalsIgnoreCase("month")) {
            node = data.get("month");
            return node.asText();
        } else if (key.equalsIgnoreCase("inventory")) {
            node = data.get("information").get("inventory");
            return Objects.nonNull(node) ? StringUtils.hasLength(node.get(subKey).asText()) ? node.get(subKey).asText() : "--" : "--";
        } else {
            node = data.get("information");
            if (Objects.isNull(node))
                return "0";

        }
        return StringUtils.hasLength(node.get(subKey).asText()) ? node.get(subKey).asText().equalsIgnoreCase("null") ? "0" : node.get(subKey).asText() : "0";
    }

    /**
     * Gets the start date of the financial year based on the provided date.
     * <p>
     * Logic:
     * - If the month of the date is less than April, it subtracts one year from the current year.
     * - Returns the start date of the financial year as March 31st of that year.
     *
     * @param date The date for which the financial year start date is calculated.
     * @return The start date of the financial year.
     */
    private LocalDateTime getFinancialYearStartDate(LocalDateTime date) {
        int year = date.getYear();
        if (date.getMonthValue() < 4) {
            year--;
        }
        return LocalDateTime.of(year, 3, 31, 0, 0);
    }

    private double returnProductQuantity(List<ProductBagMappingDTO> productList, Long productId) {
        for (ProductBagMappingDTO product : productList) {
            if (product.getId().equals(productId)) {
                if (product.getProduct().getType().equalsIgnoreCase("Bag")) {
                    return Objects.requireNonNullElse(product.getProduct().getQuantityPerBag(), BigDecimal.ZERO).doubleValue();
                } else {
                    return Objects.requireNonNullElse(product.getProduct().getQuantityPerUnit(), BigDecimal.ZERO).doubleValue();
                }
            }
        }
        return 0.0;
    }
}
