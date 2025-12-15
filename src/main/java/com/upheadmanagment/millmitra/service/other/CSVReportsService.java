/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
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
import com.upheadmanagment.millmitra.dto.request_response.dispatch.*;
import com.upheadmanagment.millmitra.dto.request_response.inventory.*;
import com.upheadmanagment.millmitra.dto.request_response.inventory.record.InventoryProductSpec;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InwardWeightDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.UnloadingReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.*;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDetailsDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.BagDetailsDTO;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.dispatch.DispatchDeliveryService;
import com.upheadmanagment.millmitra.service.inventory.InventoryActionService;
import com.upheadmanagment.millmitra.service.inventory.InventoryService;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.service.inward.InboundService;
import com.upheadmanagment.millmitra.service.production.ProductionService;
import com.upheadmanagment.millmitra.service.production.ShootingService;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import com.upheadmanagment.millmitra.service.sauda.transport.TransportSaudaService;
import com.upheadmanagment.millmitra.service.setting.sales.ProductService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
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
    private SaudaService saudaService;
    @Autowired
    private ProductService productService;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private ObjectMapper objectMapper;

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

    /**
     * Helper method to calculate the serial number for the CSV report.
     *
     * @return the calculated serial number
     */
    public byte[] generateInwardSummaryReport(List<Long> millIds) throws JsonProcessingException {
        LocalDateTime fromDate = LocalDateTime.now().minusDays(1).withHour(0).withMinute(0).withSecond(0);
        List<InboundResponseDTO> inboundResponseDTOS = inboundService.getInwardSummery(fromDate, LocalDateTime.now(), millIds);

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(
                        "SL No.", "Date", "Sauda ID", "Purchase Godown", "Party Name", "Vehicle Number", "As per party(BAGS)",
                        "As per party(WEIGHT)", "As per USI(BAGS)", "As per USI(WEIGHT)", "Final Weight",
                        "Freight", "Unloading", "Shortage", "Additional Deduction", "Packets", "Hdpe", "Reza", "Final Gross Weight", "Less", "Net"
                )
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (InboundResponseDTO inbound : inboundResponseDTOS) {
                for (InboundingDTO detail : inbound.getInboundingDetails()) {
                    csvPrinter.printRecord(
                            calculateSLNo(inbound.getInboundingDetails()),
                            Objects.requireNonNullElse(detail.getSauda().getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"),
                            Objects.requireNonNullElse(detail.getSaudaId(), "N/A"),
                            "N/A",
                            Objects.requireNonNullElseGet(detail.getParty(), PartyDto::new).getName(),
                            Objects.requireNonNullElse(detail.getShipment().getTruckNumber(), "N/A"),
                            Objects.requireNonNullElse(detail.getShipment().getBags(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getShipment().getWeight(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getUnloadingReport().getTotalBags(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getFinalWeight(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getShipment().getFreightAmount(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getUnloadingCharge(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getShortage(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getAdditionalDeduction(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getShipment().getBags(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getUnloadingReport().getPlasticBags(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getUnloadingReport().getReza(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getFinalGrossWeight(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getLess(), BigDecimal.ZERO),
                            Objects.requireNonNullElse(detail.getInwardWeight().getNetWeight(), BigDecimal.ZERO)
                    );
                }
//              TODO: Add total Fields
            }
            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Generates CSV for Wheat Stock.
     *
     * @return the generated CSV as a byte array
     * @throws IOException if an I/O error occurs
     */
    public byte[] generateWheatStockCSV(List<Long> millIds) throws IOException {
        WheatStockSummeryDTO wheatStockSummary = wheatStockService.getWheatStockSummery(LocalDateTime.now(), millIds);
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Location", "Opening Stocks", "Receipts", "Total", "Quantity Consumed", "Closing Balance")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            // Adding the main wheat stock summary
            WheatStockEntityDTO wheatStock = Objects.requireNonNullElseGet(wheatStockSummary.getWheatStock(), WheatStockEntityDTO::new);
            csvPrinter.printRecord(
                    "Godown",
                    Objects.requireNonNullElse(wheatStock.getOpening(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(wheatStock.getReceived(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(wheatStock.getTotal(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(wheatStock.getConsumed(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(wheatStock.getClosing(), BigDecimal.ZERO)
            );

            // Adding product stock statements
            List<StockStatementDTO> productStocks = Objects.requireNonNullElse(wheatStockSummary.getProductStocks(), List.of());
            for (StockStatementDTO stock : productStocks) {
                csvPrinter.printRecord(
                        Objects.requireNonNullElseGet(stock.getProductBagMapping(), ProductBagMappingDTO::new).getProduct().getProductName(),
                        Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO),
                        stock.getOpening().add(stock.getProduction()),
                        Objects.requireNonNullElse(stock.getConsumption(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getClosing(), BigDecimal.ZERO)
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        }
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
    public byte[] generateShootingReportCSV(LocalDateTime startDate, LocalDateTime endDate, boolean cron, List<Long> millIds) throws IOException {
        List<ShootingDTO> shootingList = shootingReportService.getShootingReport(startDate, endDate, cron, millIds);
        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Start Date", "Whole meal", "Cleaning", "Light", "Total", "Power Factor", "Dry Wheat Moisture",
                        "Total-Time", "Total Bags", "Bags", "Quantity")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (ShootingDTO shooting : shootingList) {
                csvPrinter.printRecord(
                        Objects.requireNonNullElse(shooting.getConsumptionFrom(), "N/A"),
                        Objects.requireNonNullElse(shooting.getWholeMeal(), "N/A"),
                        Objects.requireNonNullElse(shooting.getCleaning(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(shooting.getLight(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(shooting.getLight().add(shooting.getCleaning()).add(shooting.getWholeMeal()).add(
                                shooting.getMillDetails().stream().map(MillUnitConsumtionDTO::getMillBagsQuantity).reduce(BigDecimal.ZERO, BigDecimal::add)
                        ), BigDecimal.ZERO),
                        Objects.requireNonNullElse(shooting.getPowerFactor(), "N/A"),
                        Objects.requireNonNullElse(shooting.getDryWheatMoisture(), "N/A"),
                        Objects.requireNonNullElse(shooting.getConsumptionTo().minusSeconds(shooting.getConsumptionFrom().getSecond()), "N/A"),
                        shooting.getBagDetails().stream().map(BagDetailsDTO::getBagCount).reduce(BigDecimal.ZERO, BigDecimal::add),
                        shooting.getBagDetails().stream().map(BagDetailsDTO::getBagSize).reduce(BigDecimal.ZERO, BigDecimal::add)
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
        List<InventoryRequestResponseDTO> requisitionList = inventoryActionService.getAllInventoryReportByDateAccept(startDate, endDate, millIds);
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
     * Generates CSV for Sauda Outstanding Report.
     *
     * @return the generated CSV as a byte array
     */
    public byte[] generateSaudaOutStandingReport(List<Long> millIds) {
        LocalDateTime previousDate = LocalDateTime.now().minusDays(1).withHour(0).withMinute(0).withSecond(0);
        List<DispatchDeliveryDTO> dispatchDeliveryDTOS = dispatchDeliveryService.getAllDispatchDeliveriesByDate(previousDate, millIds);
        List<ProductDTO> productList = productService.getAllProductsSKU();

        List<String> headers = new ArrayList<>(List.of(
                "Sauda ID", "Date", "Partial Dispatch", "Party Name", "Broker", "Rate EX-Mill", "Rate FOR"
        ));
        for (ProductDTO product : productList) {
            headers.add(product.getProductSku()); // or getProductName() if needed
        }

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader(headers.toArray(new String[0]))
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            for (DispatchDeliveryDTO dispatch : dispatchDeliveryDTOS) {
                List<Object> row = new ArrayList<>();
                row.add(Objects.requireNonNullElse(dispatch.getProductSaudaResponseDTO().getPurchaseOrderInformation().getSaudaId(), "N/A"));
                row.add(Objects.requireNonNullElse(dispatch.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")), "N/A"));
                row.add(dispatch.getDeliveryLog().get(0).getDispatchProducts().get(0).isPartialDispatch() ? "Yes" : "No");
                row.add(Objects.requireNonNullElseGet(dispatch.getProductSaudaResponseDTO().getCustomer(), CustomerDto::new).getName());
                row.add(Objects.requireNonNullElseGet(dispatch.getProductSaudaResponseDTO().getBroker(), BrokerDTO::new).getName());
                row.add(Objects.requireNonNullElse(dispatch.getProductSaudaResponseDTO().getPurchaseOrderInformation().getTotalAmount(), BigDecimal.ZERO));
                row.add(Objects.requireNonNullElse(dispatch.getProductSaudaResponseDTO().getPurchaseOrderInformation().getTotalAmount(), BigDecimal.ZERO));

                // Fill product quantities
                Map<Long, BigDecimal> productQuantityMap = dispatch.getDeliveryLog().get(0).getDispatchProducts().stream()
                        .collect(Collectors.toMap(
                                DispatchProductsRecordDTO::getProductId,
                                DispatchProductsRecordDTO::getQuantity,
                                BigDecimal::add // in case of duplicate product IDs
                        ));

                for (ProductDTO product : productList) {
                    row.add(productQuantityMap.getOrDefault(product.getId(), BigDecimal.ZERO));
                }

                csvPrinter.printRecord(row);
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public byte[] generateStockSummary(List<Long> millIds) throws JsonProcessingException {
        LocalDateTime previousDate = LocalDateTime.now().minusDays(1).withHour(0).withMinute(0).withSecond(0);
        WheatStockSummeryDTO wheatStockEntityDTOS = wheatStockService.getWheatStockSummery(previousDate, millIds);

        CSVFormat csvFormat = CSVFormat.Builder.create(CSVFormat.DEFAULT)
                .setHeader("Product Name", "Opening", "Production", "Delivery", "Closing")
                .build();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, csvFormat)) {

            // Adding product stock statements
            List<StockStatementDTO> productStocks = Objects.requireNonNullElse(wheatStockEntityDTOS.getProductStocks(), List.of());
            for (StockStatementDTO stock : productStocks) {
                csvPrinter.printRecord(
                        Objects.requireNonNullElseGet(stock.getProductBagMapping(), ProductBagMappingDTO::new).getProduct().getProductSku(),
                        Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO),
                        stock.getOpening().add(stock.getProduction()),
                        Objects.requireNonNullElse(stock.getConsumption(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(stock.getClosing(), BigDecimal.ZERO)
                );
            }

            csvPrinter.flush();
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Generates CSV for Monthly Consumption Report.
     *
     * @param millIds the list of mill IDs to include in the report
     * @return the generated CSV as a byte array
     */
    public byte[] generateMonthlyConsumptionReport(List<Long> millIds) {
        Set<String> allProductSku = inventoryService.getInventoryInformationForProduction().stream().map(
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
                String sku = entry.getKey();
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
     * Generates CSV for Small Packing Report.
     *
     * @param requestTime the request time for the report
     * @param millId      the mill ID to include in the report
     * @return the generated CSV as a byte array
     */
    //    @SneakyThrows
//    public byte[] generateSmallPackingCSV(LocalDateTime requestTime, Long millId) {
//        String type = "Bag";
//        ProductionTableDTO tableDTO = smallPackingService.mergeBothShift(
//                smallPackingService.getSmallPackingReportTable(
//                        requestTime,
//                        Shift.NIGHT_SHIFT,
//                        type,
//                        true,
//                        millId
//                ), smallPackingService.getSmallPackingReportTable(
//                        requestTime,
//                        Shift.DAY_SHIFT,
//                        type,
//                        true,
//                        millId
//                ), requestTime, type, millId
//        );
//        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
//             OutputStreamWriter writer = new OutputStreamWriter(outputStream);
//             CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
//
//            // Generate headers
//            List<String> headers = new ArrayList<>();
//            headers.add("Hour");
//            tableDTO.getHeaderInformation().stream()
//                    .filter(h -> h.getSubHeaders() != null && !h.getSubHeaders().isEmpty())
//                    .forEach(header -> {
//                        for (String subHeader : header.getSubHeaders()) {
//                            headers.add(header.getHeaderName() + " (" + subHeader + ")");
//                        }
//                    });
//            headers.add("Total");
//            csvPrinter.printRecord(headers);
//
//            // Generate rows
//            for (ShiftReportDTO row : tableDTO.getBodyInformation()) {
//                List<String> record = new ArrayList<>();
//                record.add(row.getFirstColumnInfo());
//
//                BigDecimal total = BigDecimal.ZERO;
//                for (ProductDetailsDTO product : row.getProductDetails()) {
//                    List<String> weights = product.getTotalWeight();
//                    record.addAll(weights);
//                    for (String weight : weights) {
//                        total = StringUtils.hasLength(weight) && !weight.equals("--") ? total.add(new BigDecimal(weight)) : total;
//                    }
//                }
//                record.add(BigDecimalFormat.format(total));
//                csvPrinter.printRecord(record);
//            }
//
//            List<String> total = new ArrayList<>();
//            BigDecimal totalWeight = BigDecimal.ZERO;
//            total.add("Total");
//            for (FooterInformation row : tableDTO.getFooterInformation()) {
//                for (BigDecimal product : row.getTotalAmounts()) {
//                    total.add(BigDecimalFormat.format(product));
//                    totalWeight = totalWeight.add(Objects.requireNonNullElse(product, BigDecimal.ZERO));
//                }
//            }
//            total.add(BigDecimalFormat.format(totalWeight));
//            csvPrinter.printRecord(total);
//
//            List<String> adjustment = new ArrayList<>();
//            BigDecimal adjustmentWeight = BigDecimal.ZERO;
//            adjustment.add("Adjustment");
//            int length = 0;
//            for (FooterInformation row : tableDTO.getAdjustmentInformation()) {
//                for (BigDecimal product : row.getTotalAmounts()) {
//                    length++;
//                    adjustment.add(BigDecimalFormat.format(product));
//                    adjustmentWeight = adjustmentWeight.add(Objects.requireNonNullElse(product, BigDecimal.ZERO));
//                }
//            }
//            adjustment.add(BigDecimalFormat.format(adjustmentWeight));
//            csvPrinter.printRecord(adjustment);
//
//            List<String> netTotal = new ArrayList<>(Collections.nCopies(length + 1, ""));
//            netTotal.add(BigDecimalFormat.format(
//                    totalWeight.subtract(
//                            adjustmentWeight
//                    )
//            ));
//            csvPrinter.printRecord(netTotal);
//
//            csvPrinter.flush();
//            return outputStream.toByteArray();
//        }
//    }

    /**
     * Generates CSV for Production Shift Report.
     *
     * @param requestTime the request time for the report
     * @param millId      the mill ID to include in the report
     * @return the generated CSV as a byte array
     */
    @SneakyThrows
    public byte[] generateProductionShiftCSVFromDTO(LocalDateTime requestTime, Long millId) {
        String type = "Bag";
        ProductionTableDTO tableDTO = productionService.mergeBothShift(
                productionService.getShiftReportTable(
                        requestTime,
                        Shift.NIGHT_SHIFT,
                        type,
                        true,
                        millId,
                        null
                ), productionService.getShiftReportTable(
                        requestTime,
                        Shift.DAY_SHIFT,
                        type,
                        true,
                        millId,
                        null
                ), requestTime, type, millId, null
        );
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
