/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.*;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchWeightDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.*;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InwardWeightDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.ShipmentDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.UnloadingReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.receipt.ReceiptInformationDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.AdditionalExpensesDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.ExMillPriceBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.RealizationDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.*;
import com.upheadmanagment.millmitra.dto.request_response.production.record.AdjustmentReport;
import com.upheadmanagment.millmitra.dto.request_response.production.record.SmallPackingRecord;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaTermDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.SaudaSummery;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaTermDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.transport.TransportRequestDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.transport.TransportSaudaDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.SchedulerPropertiesDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.OutsourceMainProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductCatalogue;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.BagDetailsDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.ShortageMarginDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.sales.RegionDTO;
import com.upheadmanagment.millmitra.dto.request_response.tally.BrokerCodeDTO;
import com.upheadmanagment.millmitra.dto.request_response.tally.CollectionDTO;
import com.upheadmanagment.millmitra.dto.request_response.tally.StockItemDTO;
import com.upheadmanagment.millmitra.dto.request_response.tally.TemporaryLeaderDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.contactmanagement.*;
import com.upheadmanagment.millmitra.entity.dispatch.DeliveryLog;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchDelivery;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import com.upheadmanagment.millmitra.entity.helper.QCDynamicField;
import com.upheadmanagment.millmitra.entity.inventory.Inventory;
import com.upheadmanagment.millmitra.entity.inventory.InventoryLog;
import com.upheadmanagment.millmitra.entity.inventory.InventoryRequest;
import com.upheadmanagment.millmitra.entity.inventory.InventoryStockReport;
import com.upheadmanagment.millmitra.entity.inward.*;
import com.upheadmanagment.millmitra.entity.inward.qc.QCClaim;
import com.upheadmanagment.millmitra.entity.inward.qc.QualityCheckReport;
import com.upheadmanagment.millmitra.entity.prices.AdditionalExpenses;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.prices.Freight;
import com.upheadmanagment.millmitra.entity.prices.Realization;
import com.upheadmanagment.millmitra.entity.production.Adjustment;
import com.upheadmanagment.millmitra.entity.production.Repackaging;
import com.upheadmanagment.millmitra.entity.production.Shooting;
import com.upheadmanagment.millmitra.entity.production.SmallPacking;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavResponse;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaTerm;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProduct;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaTerm;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransportRequest;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransporterSauda;
import com.upheadmanagment.millmitra.entity.settings.*;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.entity.settings.purchase.*;
import com.upheadmanagment.millmitra.entity.settings.sales.Region;
import com.upheadmanagment.millmitra.entity.tally.BrokerCode;
import com.upheadmanagment.millmitra.entity.tally.Collection;
import com.upheadmanagment.millmitra.entity.tally.StockItem;
import com.upheadmanagment.millmitra.entity.tally.TemporaryLeader;
import com.upheadmanagment.millmitra.enums.TallyStatus;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.auth.RoleRepo;
import com.upheadmanagment.millmitra.repository.auth.UserMillRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRolesRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.*;
import com.upheadmanagment.millmitra.repository.dispatch.DeliveryLogRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchProductsRecordRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchWeightRepo;
import com.upheadmanagment.millmitra.repository.challan.DeliveryChallanRepo;
import com.upheadmanagment.millmitra.repository.challan.ChallanItemRepo;
import com.upheadmanagment.millmitra.dto.request_response.challan.DeliveryChallanDTO;
import com.upheadmanagment.millmitra.entity.challan.DeliveryChallan;
import com.upheadmanagment.millmitra.entity.challan.ChallanItem;
import com.upheadmanagment.millmitra.repository.inventory.GodownRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventoryLogRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventoryRequestRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventoryStockReportRepo;
import com.upheadmanagment.millmitra.repository.inward.*;
import com.upheadmanagment.millmitra.repository.prices.AdditionalExpensesRepo;
import com.upheadmanagment.millmitra.repository.prices.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.prices.FreightRepo;
import com.upheadmanagment.millmitra.repository.production.ProductionLineRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.BhaavBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaTermRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.*;
import com.upheadmanagment.millmitra.repository.sauda.transport.TransportRequestRepo;
import com.upheadmanagment.millmitra.repository.sauda.transport.TransportSaudaRepo;
import com.upheadmanagment.millmitra.repository.setting.*;
import com.upheadmanagment.millmitra.repository.setting.purchase.QualityCardViewRepo;
import com.upheadmanagment.millmitra.repository.sync.WeightSyncRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.StateInformationFromCache;
import com.upheadmanagment.millmitra.utils.sauda.sales.ProductHelper;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * BaseService class provides common functionalities and mappings for various entities and DTOs.
 * It uses ModelMapper for object mapping and interacts with multiple repositories to fetch related data.
 */
@Slf4j
@Lazy
@Component
public class BaseService {
    @Value("${system.less.value:1.33}")
    protected double less;

    @Autowired
    @Lazy
    protected ShipmentRepo shipmentRepo;
    @Autowired
    @Lazy
    protected ModelMapper modelMapper;
    @Autowired
    @Lazy
    protected WeightAndBagMarginPriceRepo weightAndBagMarginPriceRepo;
    @Autowired
    @Lazy
    protected RegionRepo regionRepo;
    @Autowired
    @Lazy
    protected ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    @Lazy
    protected MillRepo millRepo;
    @Autowired
    @Lazy
    protected SaudaBookRepo saudaBookRepo;
    @Autowired
    @Lazy
    protected PartyRepo partyRepo;
    @Autowired
    @Lazy
    protected BrokerRepo brokerRepo;
    @Autowired
    @Lazy
    protected DeliveryLogRepo deliveryLogRepo;
    @Autowired
    @Lazy
    protected DispatchProductsRecordRepo dispatchProductsRecordRepo;
    @Autowired
    @Lazy
    protected DeliveryChallanRepo deliveryChallanRepo;
    @Autowired
    @Lazy
    protected ChallanItemRepo challanItemRepo;
    @Autowired
    @Lazy
    protected DispatchDeliveryRepo dispatchDeliveryRepo;
    @Autowired
    @Lazy
    protected DispatchWeightRepo dispatchWeightRepo;
    @Autowired
    @Lazy
    protected QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    @Lazy
    protected InwardWeightRepo inwardWeightRepo;
    @Autowired
    @Lazy
    protected UnloadingReportRepo unloadingReportRepo;
    @Autowired
    @Lazy
    protected InventoryLogRepo inventoryLogRepo;
    @Autowired
    @Lazy
    protected InventoryRequestRepo inventoryRequestRepo;
    @Autowired
    @Lazy
    protected ProductionLineRepo productionLineRepo;
    @Autowired
    @Lazy
    protected ProductBhaavBookRepo productBhaavBookRepo;
    @Autowired
    @Lazy
    protected FreightRepo freightRepo;
    @Autowired
    @Lazy
    protected AdditionalExpensesRepo additionalExpensesRepo;
    @Autowired
    @Lazy
    protected CustomerRepo customerRepo;
    @Autowired
    @Lazy
    protected CustomerSalesManagerRepo customerSalesManagerRepo;
    @Autowired
    @Lazy
    protected UserRepo userRepo;
    @Autowired
    @Lazy
    protected PurchaseOrderInformationRepo purchaseOrderInformationRepo;
    @Autowired
    @Lazy
    protected ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    @Lazy
    protected DirectSaudaProductRepo directSaudaProductRepo;
    @Autowired
    @Lazy
    protected MassagesUtil massagesUtil;
    @Autowired
    @Lazy
    protected ExMillPriceRepo exMillPriceRepo;
    @Autowired
    protected UserAuthProvider userAuthProvider;
    @Autowired
    @Lazy
    protected QCClaimRepo qcClaimRepo;
    @Autowired
    @Lazy
    protected QualityCheckMarginValuesRepo qualityCheckMarginValuesRepo;
    @Autowired
    @Lazy
    protected QualityCardViewRepo qualityCardViewRepo;
    @Autowired
    @Lazy
    protected BhaavBookRepo bhaavBookRepo;
    @Autowired
    @Lazy
    protected StateRepo stateRepo;
    @Autowired
    @Lazy
    protected SaudaTermRepo saudaTermRepo;
    @Autowired
    @Lazy
    protected TransporterRepo transporterRepo;
    @Autowired
    @Lazy
    protected TransportRequestRepo transportRequestRepo;
    @Autowired
    @Lazy
    protected TransportSaudaRepo transportSaudaRepo;
    @Autowired
    @Lazy
    protected UserMillRepo userMillRepo;
    @Autowired
    @Lazy
    protected UserRolesRepo userRolesRepo;
    @Autowired
    @Lazy
    protected RoleRepo roleRepo;
    @Autowired
    @Lazy
    protected ProductSaudaTermRepo productSaudaTermRepo;
    @Autowired
    @Lazy
    protected StateInformationFromCache stateInformationFromCache;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    @Lazy
    protected ProductHelper productHelper;
    @Autowired
    private InventoryStockReportRepo inventoryStockReportRepo;
    @Autowired
    private GodownRepo godownRepo;
    @Autowired
    private WeightSyncRepo weightSyncRepo;
    @Autowired
    private FeatureSource featureSource;
    @Autowired
    @Lazy
    protected InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    protected SalesSaudaHelper salesSaudaHelper;

    public CollectionDTO mapFromCollectionEntity(Collection collection) {
        if (collection == null) {
            return null;
        }
        return modelMapper.map(collection, CollectionDTO.class);
    }

    /**
     * Maps an `AdditionalExpenses` entity to an `AdditionalExpensesDTO`.
     * Collects information from region, ProductBagMapping, and Mill repositories then map them to DTO as well.
     *
     * @param additionalExpenses The `AdditionalExpenses` entity to map.
     * @return The mapped `AdditionalExpensesDTO` object.
     */
    public AdditionalExpensesDTO mapFromAdditionalExpensesEntity(AdditionalExpenses additionalExpenses) {
        AdditionalExpensesDTO response = modelMapper.map(additionalExpenses, AdditionalExpensesDTO.class);

        if (additionalExpenses.getRegionId() != null) {
            response.setRegion(this.mapFromRegionEntity(regionRepo.findById(additionalExpenses.getRegionId()).orElse(Region.builder().build())));
        }
        if (additionalExpenses.getProductId() != null) {
            response.setProduct(this.mapFromProductBagMapping(productBagMappingRepo.findById(additionalExpenses.getProductId()).orElse(ProductBagMapping.builder().build())));
        }
        if (additionalExpenses.getMillId() != null) {
            response.setMill(this.mapFromMillEntity(millRepo.findById(additionalExpenses.getMillId()).orElse(Mill.builder().build())));
        }
        return response;
    }

    /**
     * Maps an `Adjustment` entity to an `AdjustmentDTO`.
     * Collects information from ProductBagMapping and Mill repositories then map them to DTO as well.
     *
     * @param adjustmentList The `Adjustment` entity List to map.
     * @return The mapped `AdjustmentDTO` List.
     */
    protected List<AdjustmentReport> mapFromAdjustmentReport(List<Adjustment> adjustmentList) {
        if (adjustmentList.isEmpty()) {
            return new ArrayList<>();
        }

        List<AdjustmentReport> adjustmentReports = new ArrayList<>();

        for (Adjustment adjustment : adjustmentList) {
            String productKey = adjustment.getProduct().getProduct().getProductName() + " " + adjustment.getProduct().getBagWeight();

            AdjustmentReport adjustmentReport = adjustmentReports.stream().filter(report -> report.productName().equals(productKey)).findFirst().orElse(null);

            AdjustmentDTO adjustmentDTO = modelMapper.map(adjustment, AdjustmentDTO.class);
            adjustmentDTO.setQuantity(adjustment.getQuantity());
            adjustmentDTO.setProduct(this.mapFromProductBagMapping(adjustment.getProduct()));
            adjustmentDTO.setMill(this.mapFromMillEntity(adjustment.getMill()));

            if (adjustmentReport != null) {
                // Convert to a mutable list before adding
                adjustmentReport.adjustmentDetails().add(adjustmentDTO);
            } else {
                List<AdjustmentDTO> newAdjustmentList = new ArrayList<>();
                newAdjustmentList.add(adjustmentDTO);
                adjustmentReports.add(new AdjustmentReport(productKey, newAdjustmentList)); // Now using a mutable list
            }
        }

        List<AdjustmentReport> removeInformation = new ArrayList<>();
        for (AdjustmentReport adjustmentReport : adjustmentReports) {
            List<AdjustmentDTO> removeContent = new ArrayList<>();
            for (AdjustmentDTO adjustmentRequestDTO : adjustmentReport.adjustmentDetails()) {
                if (adjustmentRequestDTO.getId() == null) {
                    removeContent.add(adjustmentRequestDTO);
                }
            }
            adjustmentReport.adjustmentDetails().removeAll(removeContent);
            removeContent.clear();
            if (adjustmentReport.adjustmentDetails().isEmpty()) removeInformation.add(adjustmentReport);
        }

        adjustmentReports.removeAll(removeInformation);

        return adjustmentReports;
    }

    /**
     * Maps a `Party` entity to a `PartyDto` for purchase-related operations.
     * This method retrieves and maps additional details such as state information,
     * Sauda summary, and localized field values for the `Party` entity.
     *
     * @param party The `Party` entity to map.
     * @return The mapped `PartyDto` object with additional purchase-related details.
     */
    public PartyDto mapFromPartyEntity(Party party) {
        if (party == null) {
            return null;
        }
        PartyDto response = modelMapper.map(party, PartyDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setState(LanguageDetect.getFieldValue(response, "state"));
        response.setAssociatedStateName(Objects.nonNull(party.getAssociatedState()) ? this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(party.getAssociatedState())) : null);
        response.setAssociatedPriceMill(Objects.nonNull(party.getAssociatedPriceMillForPurchase()) ? this.mapFromMillEntity(millRepo.findById(party.getAssociatedPriceMillForPurchase()).orElse(null)) : null);
        SaudaSummery saudaReport = getSaudaReportForPurchase(party.getId(), false);
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        response.setTotalSauda((long) saudaReport.saudaCount());
        response.setTallyPartyLedger(Objects.requireNonNullElse(party.getTallyPartyLedger(), party.getName().toUpperCase()));
        response.setTdsPercentage(party.getTdsPercentage() != null ? party.getTdsPercentage() : 0.0);
        return response;
    }

    /**
     * Maps a `Broker` entity to a `BrokerDTO` for purchase-related operations.
     * This method retrieves and maps additional details such as state information,
     * Sauda summary, and localized field values for the `Broker` entity.
     *
     * @param broker The `Broker` entity to map.
     * @return The mapped `BrokerDTO` object with additional purchase-related details.
     */
    public BrokerDTO mapFromBrokerEntityForPurchase(Broker broker) {
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        response.setTallyBrokerCode(broker.getTallyBrokerCodePurchase());
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setState(LanguageDetect.getFieldValue(response, "state"));
        response.setAssociatedStateName(Objects.nonNull(broker.getAssociatedState()) ? this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(broker.getAssociatedState())) : null);
        response.setAssociatedPriceMill(Objects.nonNull(broker.getAssociatedPriceMillForPurchase()) ? this.mapFromMillEntity(millRepo.findById(broker.getAssociatedPriceMillForPurchase()).orElse(null)) : null);
        SaudaSummery saudaReport = getSaudaReportForPurchase(broker.getId(), true);
        response.setAssociatedRegionName(Objects.nonNull(broker.getAssociatedRegion()) ? this.mapFromRegionEntity(regionRepo.findById(broker.getAssociatedRegion()).orElse(null)) : null);
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        response.setTotalSauda((long) saudaReport.saudaCount());
        return response;
    }

    /**
     * Retrieves a summary of Sauda (trade agreements) for purchase operations.
     * This method fetches SaudaBook entities based on the merchant type (broker or party),
     * calculates the total amount and count of Sauda agreements, and returns a summary.
     *
     * @param merchantId The ID of the merchant (broker or party) for whom the Sauda summary is retrieved.
     * @param isBroker   A boolean indicating whether the merchant is a broker (true) or a party (false).
     * @return A `SaudaSummery` object containing the total count and total number of Sauda agreements.
     */
    protected SaudaSummery getSaudaReportForPurchase(Long merchantId, boolean isBroker) {
        List<SaudaBook> saudaBooks;
        if (isBroker) {
            saudaBooks = Stream.concat(saudaBookRepo.findAllByBrokerIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.CLOSED).stream(), saudaBookRepo.findAllByBrokerIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.OPEN).stream()).distinct().toList();
        } else {
            saudaBooks = Stream.concat(saudaBookRepo.findAllByPartyIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.CLOSED).stream(), saudaBookRepo.findAllByPartyIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.OPEN).stream()).distinct().toList();
        }
        BigDecimal totalAmount = saudaBooks.stream().map(e -> Objects.requireNonNullElse(e.getPrice(), BigDecimal.ZERO).multiply(e.getQuantity()).multiply(BigDecimal.valueOf(100))).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SaudaSummery(saudaBooks.size(), totalAmount);
    }

    /**
     * Maps a `Segmentation` entity to a `SegmentationDTO` for purchase-related operations.
     * This method retrieves and maps additional details such as party and broker information,
     * and localized field values for the `Segmentation` entity.
     *
     * @param segmentation The `Segmentation` entity to map.
     * @return The mapped `SegmentationDTO` object with additional purchase-related details.
     */
    public SegmentationDTO mapFromSegmentEntityForPurchase(Segmentation segmentation) {
        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
        if (segmentationDTO.isPartyId()) {
            List<PartyDto> partyList = partyRepo.findAllByIdAndPurchaseSupplierTrue(segmentationDTO.getIds()).stream().map(party -> {
                PartyDto partyDto = mapFromPartyEntity(party);
                List<BrokerDTO> brokers = brokerRepo.findAllByIdAndPurchaseSupplierTrue(party.getBrokerIds()).stream().map(this::mapFromBrokerEntityForPurchase).toList();
                partyDto.setBrokers(brokers);
                return partyDto;
            }).toList();
            segmentationDTO.setParty(partyList);
        } else if (segmentationDTO.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllByIdAndPurchaseSupplierTrue(segmentationDTO.getIds()).stream().map(this::mapFromBrokerEntityForPurchase).toList();
            segmentationDTO.setBroker(brokerList);
        }
        return segmentationDTO;
    }

    /**
     * Maps an `InwardWeight` entity to an `InwardWeightDTO`.
     * This method retrieves additional information from the shipment and weight and bag margin price repositories.
     *
     * @param inwardWeight The `InwardWeight` entity to map.
     * @return The mapped `InwardWeightDTO` object with additional details.
     */
    public InwardWeightDTO mapToInwardEntity(InwardWeight inwardWeight) {
        Shipment shipment = inwardWeight.getShipmentId() != null ? shipmentRepo.findById(inwardWeight.getShipmentId()).orElse(Shipment.builder().weight(BigDecimal.ZERO).build()) : Shipment.builder().weight(BigDecimal.ZERO).build();
        WeightAndBagMarginPrice weightAndBagMarginPrice = weightAndBagMarginPriceRepo.findAll().stream().findFirst().orElse(WeightAndBagMarginPrice.builder().weightMarginPrice(BigDecimal.ZERO).bagMarginPrice(BigDecimal.ZERO).build());
        InwardWeightDTO response = modelMapper.map(inwardWeight, InwardWeightDTO.class);

        if (shipment.getWeight() == null || inwardWeight.getNetWeight() == null) {
            response.setIsClaimed(false);
            response.setWeightDifference(null);
        } else {
            if (shipment.getWeight().compareTo(inwardWeight.getNetWeight()) > 0) {
                response.setIsClaimed(true);
                if (Objects.nonNull(inwardWeight.getSaudaId())) {
                    Optional<SaudaTerm> saudaTermInfo = saudaTermRepo.getSaudaTermBySaudaId(inwardWeight.getSaudaId()).stream().findFirst();
                    if (saudaTermInfo.isPresent()) {
                        SaudaTerm saudaTerm = saudaTermInfo.get();
                        if (saudaTerm.getWeightment().equals(SaudaTermEnums.Weightment.GROSS)) {
                            response.setWeightDifference(shipment.getWeight().subtract(inwardWeight.getGrossWeight()));
                        } else {
                            response.setWeightDifference(shipment.getWeight().subtract(inwardWeight.getNetWeight()));
                        }
                    } else {
                        response.setWeightDifference(shipment.getWeight().subtract(inwardWeight.getNetWeight()));
                    }
                } else {
                    response.setWeightDifference(shipment.getWeight().subtract(inwardWeight.getNetWeight()));
                }
                response.setSuggestedAmount(response.getWeightDifference().multiply(weightAndBagMarginPrice.getWeightMarginPrice()));
            } else {
                response.setIsClaimed(false);
                response.setWeightDifference(BigDecimal.ZERO);
            }
        }
        return response;
    }

    /**
     * Maps a `DispatchDelivery` entity to a `DispatchDeliveryDTO`.
     * This method retrieves additional information from the delivery log and dispatch products record repositories.
     *
     * @param entity The `DispatchDelivery` entity to map.
     * @return The mapped `DispatchDeliveryDTO` object with additional details.
     */
    public DispatchDeliveryDTO mapFromDispatchDeliveryEntity(DispatchDelivery entity) {
        List<DeliveryLog> deliveryLog = deliveryLogRepo.findAllByDispatchDeliveryId(entity.getId());
        List<DispatchProductsRecord> dispatchProductsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdIn(deliveryLog.stream().map(DeliveryLog::getId).toList());

        DispatchDeliveryDTO dto = modelMapper.map(entity, DispatchDeliveryDTO.class);
        if (Objects.nonNull(entity.getProductSaudaResponseId())) {
            ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(entity.getProductSaudaResponseId()).orElse(null);
            dto.setProductSaudaResponseDTO(this.mapFromProductSaudaResponseEntity(productSaudaResponse));
        }
        dto.setDeliveryLog(deliveryLog.stream().map(log -> {
            DeliveryLogDTO logDTO = modelMapper.map(log, DeliveryLogDTO.class);
            logDTO.setDispatchProducts(dispatchProductsRecords.stream().filter(record -> record.getDeliveryLogId().equals(log.getId())).map(record -> {
                Optional<ProductBagMapping> productBagMapping = productBagMappingRepo.findById(record.getProductId());
                ProductBagMappingDTO productBagMappingDTO = null;
                if (Objects.nonNull(dto.getProductSaudaResponseDTO())) {
                    if (Objects.nonNull(dto.getProductSaudaResponseDTO().getPurchaseOrderInformation())) {
                        productBagMappingDTO = this.collectProductFromPurchaseInformationForm(dto.getProductSaudaResponseDTO(), record.getProductId());
                    }
                }
                if (productBagMappingDTO == null && productBagMapping.isPresent()) {
                    productBagMappingDTO = this.mapFromProductBagMapping(productBagMapping.get());
                }
                return DispatchProductsRecordDTO.builder()
                        .productId(record.getProductId())
                        .productName(productBagMappingDTO != null ? productBagMappingDTO.getProductSKU() : (productBagMapping.isPresent() ? this.mapFromProductBagMapping(productBagMapping.get()).getProductSKU() : "--"))
                        .quantity(record.getQuantity())
                        .product(productBagMappingDTO)
                        .build();
            }).toList());
            return logDTO;
        }).toList());
        dto.setBillWeight(entity.getBillWeight());
        dto.setKathaWeight(entity.getKathaWeight());
        dto.setBiltyNo(entity.getBiltyNo());
        dto.setInvoice(entity.isInvoice());
        dto.setDispatchStatus(Objects.requireNonNullElse(entity.getStatus(), DispatchStatus.PENDING));
        dispatchWeightRepo.findByDispatchDeliveryIdAndDeletedFalse(entity.getId()).ifPresent(weight -> {
            DispatchWeightDTO weightDTO = modelMapper.map(weight, DispatchWeightDTO.class);
            enrichDispatchWeightFromSync(weightDTO);
            dto.setDispatchWeight(weightDTO);
        });
        return dto;
    }

    private void enrichDispatchWeightFromSync(DispatchWeightDTO weightDTO) {
        if (weightDTO == null || weightDTO.getId() == null) {
            return;
        }
        if (weightDTO.getGrossWeight() != null && weightDTO.getNetWeight() != null) {
            return;
        }
        weightSyncRepo.findByDispatchWeightIdAndDeletedFalse(weightDTO.getId()).ifPresent(syncData -> {
            weightDTO.setGrossWeight(syncData.getGrossWeight());
            weightDTO.setTareWeight(syncData.getTareWeight());
            BigDecimal netWeight = Objects.requireNonNullElse(syncData.getGrossWeight(), BigDecimal.ZERO).subtract(
                    Objects.requireNonNullElse(syncData.getTareWeight(), BigDecimal.ZERO)
            );
            if (netWeight.compareTo(BigDecimal.ZERO) > 0) {
                weightDTO.setNetWeight(netWeight);
            }
        });
    }

    /**
     * Maps a `ProductSaudaResponse` entity to a `ProductSaudaResponseDTO`.
     * This method retrieves additional information from the purchase order information repository.
     *
     * @param productSaudaResponseDTO The `ProductSaudaResponse` entity to map.
     * @param productId               The ID of the product to be collected from the purchase order information.
     * @return The mapped `ProductBagMappingDTO` object with additional details.
     */
    private ProductBagMappingDTO collectProductFromPurchaseInformationForm(ProductSaudaResponseDTO productSaudaResponseDTO, Long productId) {
        if (Objects.nonNull(productSaudaResponseDTO.getPurchaseOrderInformation().getProduct())) {
            for (ProductBagMappingDTO productBagMappingDTO : productSaudaResponseDTO.getPurchaseOrderInformation().getProduct()) {
                if (Objects.nonNull(productBagMappingDTO.getId()) && productBagMappingDTO.getId().equals(productId)) {
                    return productBagMappingDTO;
                }
            }
        }
        return null;
    }

    /**
     * Maps an `ExMillPrice` entity to an `ExMillPriceBookDTO`.
     * This method retrieves additional information from the mill and product bag mapping repositories.
     *
     * @param exMillPrice The `ExMillPrice` entity to map.
     * @return The mapped `ExMillPriceBookDTO` object with additional details.
     */
    public ExMillPriceBookDTO mapFromExMillPriceEntity(ExMillPrice exMillPrice) {
        Mill mill = millRepo.findById(exMillPrice.getMillId()).orElse(null);
        ProductBagMapping productBagMapping = productBagMappingRepo.findById(exMillPrice.getProductBagMappingId()).orElse(null);
        ExMillPriceBookDTO exMillPriceBookDTO = modelMapper.map(exMillPrice, ExMillPriceBookDTO.class);
        exMillPriceBookDTO.setMill(this.mapFromMillEntity(mill));
        exMillPriceBookDTO.setProductBagMapping(this.mapFromProductBagMapping(productBagMapping));
        return exMillPriceBookDTO;
    }

    /**
     * Maps an `InboundDetails` entity to an `InboundDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param inboundDetails The `InboundDetails` entity to map.
     * @return The mapped `InboundDTO` object with additional details.
     */
    public InboundingDTO mapFromInboundDetailsEntity(InboundDetails inboundDetails) {
        if (Objects.isNull(inboundDetails)) return null;
        AtomicReference<BigDecimal> asPerPartyWeight = new AtomicReference<>(BigDecimal.ZERO);
        AtomicReference<BigDecimal> shortage = new AtomicReference<>(BigDecimal.ZERO);
        AtomicBoolean display = new AtomicBoolean(true);
        InboundingDTO dto = modelMapper.map(inboundDetails, InboundingDTO.class);
        if (inboundDetails.getBrokerId() != null) {
            brokerRepo.findById(inboundDetails.getBrokerId()).map(this::mapFromBrokerEntityForPurchase).ifPresent(dto::setBroker);
        }
        if (inboundDetails.getPartyId() != null) {
            partyRepo.findById(inboundDetails.getPartyId()).map(this::mapFromPartyEntity).ifPresent(dto::setParty);
        }
        if (inboundDetails.getBrokerId() == null && inboundDetails.getPartyId() == null) {
            display.set(false);
        }
        if (inboundDetails.getShipmentId() != null) {
            shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(shipment -> {
                asPerPartyWeight.set(Objects.requireNonNullElse(shipment.getWeight(), BigDecimal.ZERO));
                dto.setShipment(modelMapper.map(shipment, ShipmentDTO.class));
                dto.getShipment().setSupplierResponse(
                        mapFromPartyEntity(shipment.getSupplierEntity())
                );
            });
        } else {
            display.set(false);
        }
        if (inboundDetails.getSaudaId() != null) {
            saudaBookRepo.findById(inboundDetails.getSaudaId()).map(this::mapToSaudaBookEntity).ifPresent(sauda -> {
                dto.setSauda(sauda);
                if (sauda.getTruck() == sauda.getTruckDelivered()) {
                    dto.getSauda().setStatus(SaudaStatus.CLOSED);
                }
            });
        } else {
            display.set(false);
        }
        // Skip this record entirely if sauda is not found (deleted/orphaned)
        if (dto.getSauda() == null) {
            return null;
        }
        if (inboundDetails.getSaudaStatus().equals(SaudaStatus.QC_NOT_STARTED) && inboundDetails.getQcStartedAt() != null) {
            dto.setInitialQualityCheckReport(this.mapFromQualityCheckReportEntity(null, true));
            display.set(false);
        } else {
            if (inboundDetails.getInitialQualityCheckReportId() != null) {
                qualityCheckReportRepo.findById(inboundDetails.getInitialQualityCheckReportId()).ifPresentOrElse(report -> dto.setInitialQualityCheckReport(this.mapFromQualityCheckReportEntity(report, false)), () -> {
                    dto.setInitialQualityCheckReport(this.mapFromQualityCheckReportEntity(null, false));
                });
            } else {
                dto.setInitialQualityCheckReport(this.mapFromQualityCheckReportEntity(null, false));
                display.set(false);
            }
        }
        if (inboundDetails.getSaudaStatus().equals(SaudaStatus.QC_INITIAL_COMPLETE) && inboundDetails.getQcStartedAt() != null) {
            dto.setIntermediateQualityCheckReport(this.mapFromQualityCheckReportEntity(null, true));
            display.set(false);
        } else {
            if (inboundDetails.getIntermediateQualityCheckReportId() != null) {
                qualityCheckReportRepo.findById(inboundDetails.getIntermediateQualityCheckReportId()).ifPresentOrElse(report -> dto.setIntermediateQualityCheckReport(this.mapFromQualityCheckReportEntity(report, false)), () -> {
                    dto.setIntermediateQualityCheckReport(this.mapFromQualityCheckReportEntity(null, false));
                });
            } else {
                dto.setIntermediateQualityCheckReport(this.mapFromQualityCheckReportEntity(null, false));
                display.set(false);
            }
        }
        if (featureSource.isEnabled("feature.qc.use_final_qc")) {
            // Prefer an already-saved final QC report (if present). Only show the "in-process"
            // placeholder (id=-1, status=QC_STARTED) when there is no saved final report and
            // a QC session is currently started (qcStartedAt != null).
            if (inboundDetails.getFinalQualityCheckReportId() != null) {
                qualityCheckReportRepo.findById(inboundDetails.getFinalQualityCheckReportId()).ifPresentOrElse(report -> dto.setFinalQualityCheckReport(this.mapFromQualityCheckReportEntity(report, false)), () -> {
                    dto.setFinalQualityCheckReport(this.mapFromQualityCheckReportEntity(null, false));
                });
            } else if (inboundDetails.getSaudaStatus().equals(SaudaStatus.QC_FINAL_COMPLETE) && inboundDetails.getQcStartedAt() != null) {
                dto.setFinalQualityCheckReport(this.mapFromQualityCheckReportEntity(null, true));
                display.set(false);
            } else {
                dto.setFinalQualityCheckReport(this.mapFromQualityCheckReportEntity(null, false));
                display.set(false);
            }
        }
        if (inboundDetails.getInwardWeightId() != null) {
            Optional<InwardWeight> weightOptional = inwardWeightRepo.findById(inboundDetails.getInwardWeightId());
            if (weightOptional.isEmpty()) {
                display.set(false);
            } else {
                weightOptional.ifPresent(inwardWeight -> {
                    shortage.set(Objects.requireNonNullElse(inwardWeight.getDriverClaimAmount(), BigDecimal.ZERO));
                });
            }
            weightOptional.map(this::mapToInwardEntity).ifPresent(dto::setInwardWeight);
        } else {
            display.set(false);
        }
        if (inboundDetails.getUnloadingReportId() != null) {
            Optional<UnloadingReport> unloadingReportOptional = unloadingReportRepo.findById(inboundDetails.getUnloadingReportId());
            if (unloadingReportOptional.isEmpty()) {
                display.set(false);
            } else {
                unloadingReportOptional.ifPresent(unloadingReport -> {
                    if (unloadingReport.getTotalBags() == null) {
                        display.set(false);
                    }
                });
            }
            unloadingReportRepo.findById(inboundDetails.getUnloadingReportId()).map(this::mapToUnloadingReportEntity).ifPresent(dto::setUnloadingReport);
        } else {
            display.set(false);
        }
        if (inboundDetails.getTotalClaimCount() > 0) {
            dto.setClaimTriggered(true);
        }
        if (inboundDetails.getGodownId() != null) {
            godownRepo.findById(inboundDetails.getGodownId()).ifPresent(
                    e -> dto.setGodown(modelMapper.map(e, GodownDTO.class))
            );
        }

        dto.setBroker(dto.getSauda().getBroker());
        dto.setParty(dto.getSauda().getParty());
        dto.setFinalGrossWeight(Objects.isNull(inboundDetails.getFinalWeight()) ? null : inboundDetails.getFinalWeight().compareTo(asPerPartyWeight.get()) > 0 ?
                asPerPartyWeight.get() : inboundDetails.getFinalWeight()); // If final weight is less than as per party weight, than show final weight

        if (featureSource.isEnabled("feature.less_calculation.on_weight")) {
            dto.setLess(
                    Objects.nonNull(inboundDetails.getLess()) ? inboundDetails.getLess().setScale(0, RoundingMode.HALF_UP)
                            : Objects.isNull(dto.getFinalGrossWeight()) ? null
                            : dto.getFinalGrossWeight()
                            .multiply(BigDecimal.valueOf(less))
                            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
            );
        } else {
            dto.setLess(
                    Objects.nonNull(inboundDetails.getLess()) ? inboundDetails.getLess().setScale(0, RoundingMode.HALF_UP)
                            : Objects.isNull(dto.getFinalGrossWeight()) ? null
                            : dto.getFinalGrossWeight()
                            .multiply(dto.getSauda().getPrice())
                            .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(less).divide(BigDecimal.valueOf(100), 5, RoundingMode.HALF_UP))
                            .setScale(0, RoundingMode.HALF_UP)
            );
        }

        dto.setShortage(shortage.get());
        dto.setTallyStatus(Objects.requireNonNullElse(inboundDetails.getTallyStatus(), TallyStatus.NOT_UPLOADED));

        // Populate default bank/account information from shipment's supplierResponse if missing on inbound
        PartyDto supplierResp = (dto.getShipment() != null) ? dto.getShipment().getSupplierResponse() : null;
        if (!StringUtils.hasLength(dto.getAccountName())) {
            if (StringUtils.hasLength(inboundDetails.getAccountName())) {
                dto.setAccountName(inboundDetails.getAccountName());
            } else if (supplierResp != null && StringUtils.hasLength(supplierResp.getAccountName())) {
                dto.setAccountName(supplierResp.getAccountName());
            }
        }
        if (!StringUtils.hasLength(dto.getAccountNumber())) {
            if (StringUtils.hasLength(inboundDetails.getAccountNumber())) {
                dto.setAccountNumber(inboundDetails.getAccountNumber());
            } else if (supplierResp != null && StringUtils.hasLength(supplierResp.getAccountNumber())) {
                dto.setAccountNumber(supplierResp.getAccountNumber());
            }
        }
        if (!StringUtils.hasLength(dto.getIfscCode())) {
            if (StringUtils.hasLength(inboundDetails.getIfscCode())) {
                dto.setIfscCode(inboundDetails.getIfscCode());
            } else if (supplierResp != null && StringUtils.hasLength(supplierResp.getIfscCode())) {
                dto.setIfscCode(supplierResp.getIfscCode());
            }
        }
        if (!StringUtils.hasLength(dto.getBankName())) {
            if (StringUtils.hasLength(inboundDetails.getBankName())) {
                dto.setBankName(inboundDetails.getBankName());
            } else if (supplierResp != null && StringUtils.hasLength(supplierResp.getBankName())) {
                dto.setBankName(supplierResp.getBankName());
            }
        }
        if (!StringUtils.hasLength(dto.getBankBranch())) {
            if (StringUtils.hasLength(inboundDetails.getBankBranch())) {
                dto.setBankBranch(inboundDetails.getBankBranch());
            } else if (supplierResp != null && StringUtils.hasLength(supplierResp.getBankBranch())) {
                dto.setBankBranch(supplierResp.getBankBranch());
            }
        }
        if (!StringUtils.hasLength(dto.getBankAddress())) {
            if (StringUtils.hasLength(inboundDetails.getBankAddress())) {
                dto.setBankAddress(inboundDetails.getBankAddress());
            } else if (supplierResp != null && StringUtils.hasLength(supplierResp.getBankAddress())) {
                dto.setBankAddress(supplierResp.getBankAddress());
            }
        }
        if (dto.getInwardWeight() != null
                && (dto.getInwardWeight().getGrossWeight() == null || dto.getInwardWeight().getNetWeight() == null)) {
            weightSyncRepo.findByInwardIdAndDeletedFalse(dto.getInwardWeight().getId()).ifPresent(syncData -> {
                dto.getInwardWeight().setGrossWeight(syncData.getGrossWeight());
                dto.getInwardWeight().setTareWeight(syncData.getTareWeight());
                BigDecimal netWeight = Objects.requireNonNullElse(syncData.getGrossWeight(), BigDecimal.ZERO).subtract(
                        Objects.requireNonNullElse(syncData.getTareWeight(), BigDecimal.ZERO)
                );
                if (netWeight.compareTo(BigDecimal.ZERO) > 0) {
                    dto.getInwardWeight().setNetWeight(netWeight);
                }
            });
        }

        if (dto.getInwardWeight() == null || dto.getInwardWeight().getNetWeight() == null) {
            display.set(false);
        }
        dto.setPaymentDisplay(display.get());

        dto.setAvgQualityCheckReport(calculateAverageQualityCheckReport(dto.getInitialQualityCheckReport(), dto.getIntermediateQualityCheckReport(), dto.getFinalQualityCheckReport()));
        return dto;
    }

    /**
     * Maps an `InventoryRequest` entity to an `InventoryRequestDTO`.
     * This method retrieves additional information from the inventory log repository and sets the appropriate fields in the DTO.
     *
     * @param inventoryRequest The `InventoryRequest` entity to map.
     * @return The mapped `InventoryRequestDTO` object with additional details.
     */
    public InventoryRequestDTO mapFromInventoryRequest(InventoryRequest inventoryRequest) {
        InventoryRequestDTO inventoryRequestDTO = modelMapper.map(inventoryRequest, InventoryRequestDTO.class);
        inventoryRequestDTO.setInventory(this.mapFromInventoryEntity(inventoryRequest.getInventory()));
        List<InventoryLog> logList = inventoryLogRepo.findAllByInventoryRequest(inventoryRequest);
        BigDecimal deliveredQuantity = logList.stream().map(InventoryLog::getDeliveredQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        inventoryRequestDTO.setPartialDeliveryQuantity(deliveredQuantity);
        return inventoryRequestDTO;
    }

    /**
     * Maps a list of `InventoryRequest` entities to an `InventoryRequestResponseDTO`.
     * This method retrieves additional information from the inventory request repository and sets the appropriate fields in the DTO.
     *
     * @param inventoryRequests The list of `InventoryRequest` entities to map.
     * @param requisitionID     The requisition ID associated with the inventory requests.
     * @param type              The stock type of the inventory requests.
     * @param status            The approval status of the inventory requests.
     * @return The mapped `InventoryRequestResponseDTO` object with additional details.
     */
    public InventoryRequestResponseDTO mapInInventoryGroupRequest(List<InventoryRequest> inventoryRequests, String requisitionID, InventoryEnums.StockType type, InventoryEnums.ApprovalStatus status) {
        LocalDateTime latestCreatedAt = inventoryRequestRepo.findLatestCreatedAtBasedOnRequisitionID(requisitionID);
        InventoryRequestResponseDTO inventoryRequestResponseDTO = InventoryRequestResponseDTO.builder().build();
        inventoryRequestResponseDTO.setLatestTimeStamp(latestCreatedAt != null ? latestCreatedAt : LocalDateTime.now());
        inventoryRequestResponseDTO.setRequisitionID(requisitionID);
        inventoryRequestResponseDTO.setType(type);
        inventoryRequestResponseDTO.setRequestStatus(status);
        inventoryRequestResponseDTO.setPurpose(inventoryRequests.isEmpty() ? null : inventoryRequests.get(0).getPurpose());
        inventoryRequestResponseDTO.setForWhom(inventoryRequests.isEmpty() ? null : inventoryRequests.get(0).getForWhom());
        inventoryRequestResponseDTO.setUrgent(!inventoryRequests.isEmpty() && inventoryRequests.get(0).isUrgent());
        inventoryRequestResponseDTO.setDepartment(inventoryRequests.isEmpty() ? null : Objects.requireNonNullElse(inventoryRequests.get(0).getDepartment(), ""));
        inventoryRequestResponseDTO.setEmployeeName(inventoryRequests.isEmpty() ? null : Objects.requireNonNullElse(inventoryRequests.get(0).getEmployeeName(), ""));
        inventoryRequestResponseDTO.setMills(inventoryRequests.isEmpty() ? null : inventoryRequests.get(0).getMillIds().stream().map(e -> this.mapFromMillEntity(millRepo.findById(e).orElse(null))).toList());
        inventoryRequestResponseDTO.setInventoryList(inventoryRequests.stream().map(this::mapFromInventoryRequest).peek(inventoryRequest -> {
            inventoryRequest.setStatus(null);
            inventoryRequest.setType(null);
            inventoryRequest.setRequisitionID(null);
        }).toList());
        return inventoryRequestResponseDTO;
    }

    /**
     * Maps an `Inventory` entity to an `InventoryDTO`.
     * This method retrieves additional information from the inventory stock report repository and sets the appropriate fields in the DTO.
     *
     * @param inventory The `Inventory` entity to map.
     * @return The mapped `InventoryDTO` object with additional details.
     */
    /**
     * Resolves mill scope for report endpoints.
     * Explicit {@code millId} wins; ADMIN without {@code millId} sees all mills; other roles use connected mills.
     */
    protected List<Long> resolveReportMillIds(Long millId) {
        if (millId != null) {
            return List.of(millId);
        }
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            return List.of();
        }
        return Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
    }

    protected boolean matchesAnyMill(List<Long> associatedMillIds, List<Long> filterMillIds) {
        if (filterMillIds == null || filterMillIds.isEmpty()) {
            return true;
        }
        if (associatedMillIds == null || associatedMillIds.isEmpty()) {
            return false;
        }
        return associatedMillIds.stream().anyMatch(filterMillIds::contains);
    }

    @SneakyThrows
    public InventoryDTO mapFromInventoryEntity(Inventory inventory) {
        if (inventory == null) {
            return null;
        }
        List<Long> millIds;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            millIds = Objects.requireNonNullElse(millRepo.findAllMillIds(), List.of());
        } else {
            millIds = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
        }

        // Aggregate stock from all mills for this user
        BigDecimal closingStock = BigDecimal.ZERO;
        for (Long millId : millIds) {
            InventoryStockReport lastInventoryStock = inventoryStockReportRepo.findLastInventoryStock(inventory.getId(), millId)
                    .orElse(InventoryStockReport.builder().build());
            BigDecimal millClosingStock = Objects.requireNonNullElse(lastInventoryStock.getOpeningStock(), BigDecimal.ZERO)
                    .add(Objects.requireNonNullElse(lastInventoryStock.getReceivedStock(), BigDecimal.ZERO))
                    .subtract(Objects.requireNonNullElse(lastInventoryStock.getIssuedStock(), BigDecimal.ZERO))
                    .subtract(Objects.requireNonNullElse(lastInventoryStock.getPaltiStock(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(lastInventoryStock.getUnusedStock(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(lastInventoryStock.getExcessStock(), BigDecimal.ZERO));
            closingStock = closingStock.add(millClosingStock);
        }

        InventoryDTO response = modelMapper.map(inventory, InventoryDTO.class);
        response.setStockQuantity(closingStock);
        if (!StringUtils.hasLength(response.getProductSpecs()))
            response.setProductSpecs("N/A");
        if (!StringUtils.hasLength(response.getProductSpecsHindi()))
            response.setProductSpecsHindi("N/A");
        if (!StringUtils.hasLength(response.getName()))
            response.setName("N/A");
        if (!StringUtils.hasLength(response.getNameHindi()))
            response.setNameHindi("N/A");
        if (!StringUtils.hasLength(response.getCategory()))
            response.setCategory("N/A");
        if (!StringUtils.hasLength(response.getCategoryHindi()))
            response.setCategoryHindi("N/A");

        if (Objects.isNull(response.getMake())) response.setMake(new ArrayList<>());
        return response;
    }

    /**
     * Maps a `Mill` entity to a `MillDTO`.
     * This method retrieves additional information from the state information cache and production line repository.
     *
     * @param mill The `Mill` entity to map.
     * @return The mapped `MillDTO` object with additional details.
     */
    public MillDTO mapFromMillEntity(Mill mill) {
        if (mill == null) {
            return null;
        }
        MillDTO responseMill = modelMapper.map(mill, MillDTO.class);
        responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
        responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
        responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
        responseMill.setState(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(mill.getMillState())));
        responseMill.setMillName(responseMill.getMillName() + ", " + responseMill.getMillCity());
        responseMill.setTotalProductionLine(productionLineRepo.countAllByMillIdAndDeletedFalse(mill.getId()));
        return responseMill;
    }

    /**
     * Maps a `Mill` entity to a `MillDTO` for specific backend operations.
     * This method retrieves additional information from the state information cache and production line repository.
     *
     * @param mill The `Mill` entity to map.
     * @return The mapped `MillDTO` object with additional details.
     */
    public MillDTO mapFromMillEntitySpecificBackend(Mill mill) {
        if (mill == null) {
            return null;
        }
        MillDTO responseMill = modelMapper.map(mill, MillDTO.class);
        responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
        responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
        responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
        responseMill.setState(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(mill.getMillState())));
        responseMill.setTotalProductionLine(productionLineRepo.countAllByMillIdAndDeletedFalse(mill.getId()));
        return responseMill;
    }

    /**
     * Maps a `ProductionLine` entity to a `ProductionLineDTO`.
     * This method retrieves additional information from the mill repository and sets the appropriate fields in the DTO.
     *
     * @param productionLine The `ProductionLine` entity to map.
     * @return The mapped `ProductionLineDTO` object with additional details.
     */
    public ProductionLineDTO mapFromProductionLineEntity(ProductionLine productionLine) {
        if (productionLine == null) return null;
        Mill mill = millRepo.findById(productionLine.getMillId()).orElse(null);
        ProductionLineDTO productionLineDTO = modelMapper.map(productionLine, ProductionLineDTO.class);
        productionLineDTO.setProductionLineName(LanguageDetect.getFieldValue(productionLine, "productionLineName"));
        productionLineDTO.setMill(this.mapFromMillEntity(mill));
        return productionLineDTO;
    }

    /**
     * Maps a `ProductBhaavBook` entity to a `ProductBhaavBookDTO`.
     * This method retrieves additional information from the product bag mapping and mill repositories.
     *
     * @param productBhaavBook The `ProductBhaavBook` entity to map.
     * @return The mapped `ProductBhaavBookDTO` object with additional details.
     */
    public ProductBhaavBookDTO mapFromProductBookEntity(ProductBhaavBook productBhaavBook) {
        ProductBhaavBookDTO productBhaavBookDTO = modelMapper.map(productBhaavBook, ProductBhaavBookDTO.class);
        productBhaavBookDTO.setProducts(productBagMappingRepo.findAllById(productBhaavBook.getProductIds()).stream().map(this::mapFromProductBagMapping).toList());
        productBhaavBookDTO.setMill(millRepo.findAllById(productBhaavBook.getMillIds()).stream().map(this::mapFromMillEntity).toList());
        return productBhaavBookDTO;
    }

    /**
     * Maps a `ProductSaudaResponse` entity to a `ProductSaudaResponseDTO`.
     * This method retrieves additional information from the purchase order information repository.
     *
     * @param productSaudaResponse The `ProductSaudaResponse` entity to map.
     * @return The mapped `ProductSaudaResponseDTO` object with additional details.
     */
    public ProductSaudaResponseDTO mapFromProductSaudaResponseEntity(ProductSaudaResponse productSaudaResponse) {
        if (productSaudaResponse == null) {
            return null;
        }
        Map<Long, BigDecimal> freightPriceList;
        Map<Long, BigDecimal> additionalExpensesList;
        List<Long> millIds = new ArrayList<>();
        if (productSaudaResponse.getProductBhaavBookId() != null) {
            ProductBhaavBook productBhaavBook = productBhaavBookRepo.findById(productSaudaResponse.getProductBhaavBookId()).orElse(ProductBhaavBook.builder().build());
            freightPriceList = productBhaavBook.getFreightPriceList();
            additionalExpensesList = productBhaavBook.getFreightPriceList();
            millIds.addAll(productBhaavBook.getMillIds());
        } else {
            freightPriceList = freightRepo.findAllByMillIdInAndDeletedFalse(millIds).stream().collect(Collectors.groupingBy(Freight::getRegionId, Collectors.collectingAndThen(Collectors.mapping(Freight::getAmountPerQuintal, Collectors.toList()), list -> list.size() == 1 ? list.get(0) : list.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(list.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(list.size()), 3, RoundingMode.DOWN))));
            additionalExpensesList = additionalExpensesRepo.findAllByMillIdInAndDeletedFalse(millIds).stream().map(e -> Map.entry(e.getId(), e.getPricePerQuintal())).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        }
        ProductSaudaResponseDTO response = modelMapper.map(productSaudaResponse, ProductSaudaResponseDTO.class);
        if (productSaudaResponse.getBrokerId() != null) {
            response.setBroker(brokerRepo.findById(productSaudaResponse.getBrokerId()).map(this::mapFromBrokerEntityForSales).orElse(null));
        }
        if (productSaudaResponse.getCustomerId() != null) {
            response.setCustomer(customerRepo.findById(productSaudaResponse.getCustomerId()).map(this::mapFromCustomerEntityForSales).orElse(null));
        }
        if (productSaudaResponse.getRegionId() != null) {
            response.setRegion(regionRepo.findById(productSaudaResponse.getRegionId()).map(this::mapFromRegionEntity).orElse(null));
        }
        if (productSaudaResponse.getResponseByUserId() != null) {
            response.setResponseBy(userRepo.findById(productSaudaResponse.getResponseByUserId()).map(this::mapFromUserEntity).orElse(null));
        }
        if (productSaudaResponse.getProductBhaavBookId() != null) {
            response.setProductBhaavBook(productBhaavBookRepo.findById(productSaudaResponse.getProductBhaavBookId()).map(this::mapFromProductBookEntity).orElse(null));
        }
        if (productSaudaResponse.getProductId() != null) {
            response.setProduct(productBagMappingRepo.findById(productSaudaResponse.getProductId()).map(this::mapFromProductBagMapping).orElse(null));
        }
        response.setLatestResponsePrice(productSaudaResponse.getLatestResponsePrice());
        if (productSaudaResponse.getProductUnitPrice() != null && productSaudaResponse.getFreightUnitPrice() != null)
            response.setPriceForFOR(getFORPrice(productSaudaResponse.getRegionId(), productSaudaResponse.getProductId(), productSaudaResponse.getSupplierRequestPrice(), freightPriceList, additionalExpensesList, false, millIds));
        else {
            if (productSaudaResponse.getProductUnitPrice() != null) {
                response.setPriceForFOR(productSaudaResponse.getProductUnitPrice());
            } else {
                if (productSaudaResponse.getFreightUnitPrice() != null) {
                    response.setPriceForFOR(productSaudaResponse.getFreightUnitPrice());
                } else {
                    response.setPriceForFOR(null);
                }
            }
        }

        if (productSaudaResponse.getOfficerStatus() == null) {
            response.setOfficerStatus(ProductResponse.PENDING);
        }

        Optional<PurchaseOrderInformation> purchaseOrderInformation = productSaudaResponse.isHidden()
                ? purchaseOrderInformationRepo.findByProductSaudaResponseIdIgnoreHidden(productSaudaResponse.getId())
                : purchaseOrderInformationRepo.findByProductSaudaResponseId(productSaudaResponse.getId());
        response.setPurchaseOrderInformation(purchaseOrderInformation.map(this::mapFromDirectDispatchEntity).orElse(null));
        if (response.getPurchaseOrderInformation() != null) {
            if (response.getPurchaseOrderInformation().getSaudaExpiry() != null && response.getPurchaseOrderInformation().getSaudaExpiry().toLocalDate().isBefore(LocalDate.now())) {
                response.setOfficerStatus(ProductResponse.EXPIRED);
            }
        }
        return response;
    }

    /**
     * Maps a `PurchaseOrderInformation` entity to a `PurchaseOrderInformationDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param purchaseOrderInformation The `PurchaseOrderInformation` entity to map.
     * @return The mapped `PurchaseOrderInformationDTO` object with additional details.
     */
    public PurchaseOrderInformationDTO mapFromDirectDispatchEntity(PurchaseOrderInformation purchaseOrderInformation) {
        List<ProductBagMappingDTO> products = new ArrayList<>();
        BigDecimal totalQuintals = BigDecimal.ZERO; // Initialize totalQuintals
        ProductSaudaResponse productSaudaResponse = purchaseOrderInformation.isHidden()
                ? productSaudaResponseRepo.findByIdIgnoreHidden(purchaseOrderInformation.getProductSaudaResponseId()).orElse(ProductSaudaResponse.builder().build())
                : productSaudaResponseRepo.findById(purchaseOrderInformation.getProductSaudaResponseId()).orElse(ProductSaudaResponse.builder().build());
        PurchaseOrderInformationDTO response = modelMapper.map(purchaseOrderInformation, PurchaseOrderInformationDTO.class);
        response.setGST(purchaseOrderInformation.getGST()); // Explicitly set GST
        // If the total amount isn't present then calculate total amount
        if (purchaseOrderInformation.getTotalAmount() == null) {
            if (purchaseOrderInformation.getBillingAmount() == null) {
                response.setTotalAmount(BigDecimal.ZERO);
            } else {
                BigDecimal price = getTotalPrice(purchaseOrderInformation, response);
                response.setTotalAmount(price);
            }
        }

        if (purchaseOrderInformation.getBrokerId() != null) {
            response.setBroker(brokerRepo.findById(purchaseOrderInformation.getBrokerId()).map(this::mapFromBrokerEntityForSales).orElse(null));
        }
        if (purchaseOrderInformation.getCustomerId() != null) {
            response.setCustomer(customerRepo.findById(purchaseOrderInformation.getCustomerId()).map(this::mapFromCustomerEntityForSales).orElse(null));
        }
        if (purchaseOrderInformation.getStateId() != null) {
            response.setState(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(purchaseOrderInformation.getStateId())));
        }
        if (purchaseOrderInformation.getRegionId() != null) {
            response.setRegion(regionRepo.findById(purchaseOrderInformation.getRegionId()).map(this::mapFromRegionEntity).orElse(null));
        }
        for (DirectSaudaProduct directSaudaProduct : directSaudaProductRepo.findByPurchaseOrderInformationIdAndDeletedFalse(purchaseOrderInformation)) {
            ProductBagMappingDTO product = productBagMappingRepo.findById(directSaudaProduct.getProductId()).map(this::mapFromProductBagMapping).orElse(ProductBagMappingDTO.builder().build());
            product.setProductSaudaId(directSaudaProduct.getId());
            if (directSaudaProduct.getProductQuantityPerQuintal() != null) {
                product.getProduct().setQuantityPerUnit(directSaudaProduct.getProductQuantityPerQuintal());
                totalQuintals = totalQuintals.add(directSaudaProduct.getProductQuantityPerQuintal()); // Sum quintals
            }
            if (directSaudaProduct.getProductQuantityPerBag() != null) {
                product.getProduct().setQuantityPerBag(directSaudaProduct.getProductQuantityPerBag());
            }
            if ("BAG".equalsIgnoreCase(directSaudaProduct.getType())) {
                product.getProduct().setQuantity(directSaudaProduct.getProductQuantityPerBag());
            } else {
                product.getProduct().setQuantity(directSaudaProduct.getProductQuantityPerQuintal());
            }
            product.getProduct().setFreightAmount(directSaudaProduct.getFreightAmount());
            product.getProduct().setAdditionalAmount(directSaudaProduct.getAdditionalAmount());
            product.getProduct().setUnitPricePerQuintal(directSaudaProduct.getUnitPricePerQuintal());
            product.getProduct().setType(directSaudaProduct.getType());
            if (product.getProduct().getType().equalsIgnoreCase("bag")) {
                product.getProduct().setUnitPricePerBag(directSaudaProduct.getUnitPricePerQuintal());
                product.getProduct().setUnitPricePerQuintal(salesSaudaHelper.getPricePerQuintal(product.getProduct().getUnitPricePerBag(), product.getBagWeight(), product.getNoPerUnit()));
            } else {
                product.getProduct().setUnitPricePerQuintal(directSaudaProduct.getUnitPricePerQuintal());
                product.getProduct().setUnitPricePerBag(salesSaudaHelper.getPricePerBag(product.getProduct().getUnitPricePerQuintal(), product.getBagWeight(), product.getNoPerUnit()));
            }

//                    if (product.getProduct().getType().equalsIgnoreCase("bag")) {
//                        product.getProduct().setTotalAmount(
//                                Objects.requireNonNullElse(product.getProduct().getUnitPricePerBag(), BigDecimal.ZERO)
//                        );
//                    } else {
//                        product.getProduct().setTotalAmount(
//                                Objects.requireNonNullElse(product.getProduct().getUnitPricePerQuintal(), BigDecimal.ZERO)
//                        );
//                    }
            product.getProduct().setTotalAmount(directSaudaProduct.getUnitPricePerQuintal());

            // Sauda Amount Calculation base on Delivery Type And User Request model per unit (Per bag or per quintal)
            // Logic : If the delivery type is EX_MILL then sauda amount is equal to total amount which is unit price per bag or unit price per quintal
            // If the delivery type is FOR then sauda amount is equal to total amount + freight amount + additional amount
            if (purchaseOrderInformation.getDeliveryType().equals(DeliveryType.EX_MILL)) {
                product.getProduct().setSaudaAmount(Objects.requireNonNullElse(product.getProduct().getTotalAmount(), BigDecimal.ZERO));
            } else {
                product.getProduct().setSaudaAmount(Objects.requireNonNullElse(product.getProduct().getTotalAmount(), BigDecimal.ZERO).add(Objects.requireNonNullElse(product.getProduct().getFreightAmount(), BigDecimal.ZERO)).add(Objects.requireNonNullElse(product.getProduct().getAdditionalAmount(), BigDecimal.ZERO)));
            }
            products.add(product);
        }
//        if (productSaudaResponse.getProductBhaavBookId() != null) {}
        response.setSwapSauda(purchaseOrderInformation.isSwapSauda());
        response.setSaudaId(productSaudaResponse.getProductSaudaId());
        response.setProduct(products);
        response.setSaudaTerm(getProductSaudaTerm(purchaseOrderInformation.getProductSaudaResponseId()));
        response.setTotalQuantityInQuintals(totalQuintals); // Set the calculated total quintals
        response.setTotalQuantity(totalQuintals);

        // 1. Calculate dispatched quantities from Delivery Challans
        BigDecimal dispatchedFromChallans = BigDecimal.ZERO;
        // 1A. Challan quantities:
        // - challanQuantityInQuintals: sum of ChallanItem.quantityToDispatch (quintals) for this sauda
        // - dispatchedFromChallans: sum of ChallanItem.actualDeliveredQuantity (bags) converted to quintals
        BigDecimal challanQuantityInQuintals = BigDecimal.ZERO;
        boolean hasChallanItems = false;
        if (challanItemRepo != null) {
            try {
                List<ChallanItem> challanItems = challanItemRepo.findAllByChallanSaudaId(purchaseOrderInformation.getId());
                if (challanItems != null && !challanItems.isEmpty()) {
                    hasChallanItems = true;
                    challanQuantityInQuintals = challanItems.stream()
                            .map(ci -> Objects.requireNonNullElse(ci.getQuantityToDispatch(), BigDecimal.ZERO))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    for (ChallanItem ci : challanItems) {
                        BigDecimal deliveredBags = Objects.requireNonNullElse(ci.getActualDeliveredQuantity(), BigDecimal.ZERO);
                        if (deliveredBags.compareTo(BigDecimal.ZERO) <= 0) {
                            continue;
                        }
                        BigDecimal deliveredQuintal = directSaudaProductRepo.findById(ci.getSaudaItemId())
                                .flatMap(dsp -> productBagMappingRepo.findByIdAndDeletedFalse(dsp.getProductId())
                                        .or(() -> productBagMappingRepo.findById(dsp.getProductId())))
                                .map(mapping -> {
                                    Double bagWeight = mapping.getBagWeight();
                                    boolean hasBagWeight = bagWeight != null && bagWeight > 0;
                                    if (!hasBagWeight) {
                                        return deliveredBags;
                                    }
                                    BigDecimal bw = BigDecimal.valueOf(bagWeight);
                                    BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                                    return salesSaudaHelper.getQuintalValueFromBag(deliveredBags, bw, npu);
                                })
                                .orElse(deliveredBags);
                        dispatchedFromChallans = dispatchedFromChallans.add(Objects.requireNonNullElse(deliveredQuintal, BigDecimal.ZERO));
                    }
                }
            } catch (Exception e) {
                log.error("Error calculating challan item quantities for saudaId={}", purchaseOrderInformation.getId(), e);
            }
        } else if (deliveryChallanRepo != null) {
            // Backward-compatibility fallback (older code-paths may not wire challanItemRepo)
            challanQuantityInQuintals = Objects.requireNonNullElse(
                    deliveryChallanRepo.sumTotalQuantityBySaudaId(purchaseOrderInformation.getId()),
                    BigDecimal.ZERO
            );
        }

        // 2. Calculate dispatched quantities from legacy path
        BigDecimal dispatchedFromLegacy = BigDecimal.ZERO;
        // When challan-items exist, their actualDeliveredQuantity is already sourced from dispatch logs
        // (via challan-linking), so legacy calculation would double-count. Use legacy only when no challan data.
        boolean shouldUseLegacyDispatch = !hasChallanItems && dispatchedFromChallans.compareTo(BigDecimal.ZERO) == 0;
        if (shouldUseLegacyDispatch && dispatchDeliveryRepo != null && purchaseOrderInformation.getProductSaudaResponseId() != null) {
            try {
                List<DispatchDelivery> dispatchDeliveries = dispatchDeliveryRepo.findAllByProductSaudaResponseIdAndDeletedFalse(
                        purchaseOrderInformation.getProductSaudaResponseId()
                );
                if (dispatchDeliveries != null) {
                    for (DispatchDelivery delivery : dispatchDeliveries) {
                        List<DeliveryLog> deliveryLogs = deliveryLogRepo.findAllByDispatchDeliveryId(delivery.getId());
                        if (deliveryLogs != null) {
                            List<Long> deliveryLogIds = deliveryLogs.stream().map(DeliveryLog::getId).toList();
                            if (!deliveryLogIds.isEmpty()) {
                                List<DispatchProductsRecord> productsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdInAndDeletedFalse(deliveryLogIds);
                                if (productsRecords != null) {
                                    for (DispatchProductsRecord record : productsRecords) {
                                        // Prefer persisted quintal value; fall back to conversion from bags if missing.
                                        if (record.getQuantityInQuintal() != null) {
                                            dispatchedFromLegacy = dispatchedFromLegacy.add(record.getQuantityInQuintal());
                                            continue;
                                        }
                                        if (record.getQuantity() == null) {
                                            continue;
                                        }
                                        ProductBagMapping pbm = productBagMappingRepo.findById(record.getProductId()).orElse(null);
                                        BigDecimal bw = (pbm != null && pbm.getBagWeight() != null)
                                                ? BigDecimal.valueOf(pbm.getBagWeight())
                                                : BigDecimal.ONE;
                                        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;
                                        BigDecimal quintals = salesSaudaHelper.getQuintalValueFromBag(record.getQuantity(), bw, npu);
                                        dispatchedFromLegacy = dispatchedFromLegacy.add(quintals);
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.error("Error calculating legacy dispatch quantities", e);
            }
        }

        BigDecimal totalDispatched = dispatchedFromChallans.add(dispatchedFromLegacy);
        response.setDispatchedQuantityInQuintals(totalDispatched);
        response.setChallanQuantityInQuintals(challanQuantityInQuintals);
        response.setBalanceQuantityInQuintals(totalQuintals.subtract(challanQuantityInQuintals).max(BigDecimal.ZERO));

        // 3. Fetch and map associated Delivery Challans
        if (deliveryChallanRepo != null) {
            List<DeliveryChallan> challanEntities = deliveryChallanRepo.findAllBySaudaIdAndDeletedFalse(purchaseOrderInformation.getId());
            if (challanEntities != null && !challanEntities.isEmpty()) {
                List<DeliveryChallanDTO> challanDTOs = challanEntities.stream()
                        .map(challan -> {
                            DeliveryChallanDTO cDto = DeliveryChallanDTO.builder()
                                    .id(challan.getId())
                                    .challanNumber(challan.getChallanNumber())
                                    .saudaId(challan.getSaudaId())
                                    .saudaNumber(challan.getSaudaNumber())
                                    .millId(challan.getMillId())
                                    .challanDate(challan.getChallanDate())
                                    // Response convention: totalQuantity = BAG count (globalQuantity),
                                    // totalQuantityInQuintal = canonical QUINTAL figure (stored totalQuantity).
                                    .totalQuantity(challan.getGlobalQuantity())
                                    .totalQuantityInQuintal(challan.getTotalQuantity())
                                    .totalAmount(challan.getTotalAmount())
                                    .globalQuantity(challan.getGlobalQuantity())
                                    .status(challan.getStatus())
                                    .notifiedToDispatcher(challan.getNotifiedToDispatcher())
                                    .dispatcherNotifiedAt(challan.getDispatcherNotifiedAt())
                                    .remarks(challan.getRemarks())
                                    .build();
                            return cDto;
                        })
                        .toList();
                response.setChallans(challanDTOs);
            }
        }

        if (!StringUtils.hasLength(purchaseOrderInformation.getSupplierName()))
            response.setSupplierName(Objects.requireNonNullElse(response.getCustomer(), new CustomerDto()).getName());
        if ((response.getScheduledDeliveryDate() == null || response.getScheduledDeliveryDate().isEmpty())
                && response.getExpectedDeliveryDate() != null) {
            response.setScheduledDeliveryDate(List.of(response.getExpectedDeliveryDate()));
        }
        return response;
    }

    /**
     * Retrieves a `ProductSaudaTermDTO` based on the provided product sauda response ID.
     *
     * @param productSaudaResponseId The ID of the product sauda response.
     * @return The mapped `ProductSaudaTermDTO` object, or null if not found.
     */
    public ProductSaudaTermDTO getProductSaudaTerm(Long productSaudaResponseId) {
        return mapFromProductSaudaTermEntity(productSaudaTermRepo.findByProductSaudaResponseIdAndDeletedFalse(productSaudaResponseId).orElse(null));
    }

    /**
     * Calculates the FOR price based on various parameters.
     *
     * @param regionId                 The ID of the region.
     * @param productId                The ID of the product.
     * @param exMillPrice              The ex-mill price.
     * @param freightPriceRecord       A map of freight prices.
     * @param additionalExpensesRecord A map of additional expenses.
     * @param isBag                    Indicates if the product is in bag form.
     * @param millIds                  A list of mill IDs.
     * @return The calculated FOR price.
     */
    public BigDecimal getFORPrice(Long regionId, Long productId, BigDecimal exMillPrice, Map<Long, BigDecimal> freightPriceRecord, Map<Long, BigDecimal> additionalExpensesRecord, boolean isBag, List<Long> millIds) {
//        FOR = EX_MILL + Freight Amount + Additional Expenses
        List<Freight> freightList = freightRepo.findByRegionIdAndMillIdInAndDeletedFalse(regionId, millIds); // In case if there are more than one then pass average value
        Freight freight = Freight.builder().amountPerBag(freightList.stream().map(Freight::getAmountPerBag).reduce(BigDecimal.ZERO, BigDecimal::add).divide(freightList.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(freightList.size()), 3, RoundingMode.DOWN)).amountPerQuintal(freightList.stream().map(Freight::getAmountPerQuintal).reduce(BigDecimal.ZERO, BigDecimal::add).divide(freightList.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(freightList.size()), 3, RoundingMode.DOWN)).build();
        BigDecimal freightAmount = freightPriceRecord != null ? freightPriceRecord.getOrDefault(regionId, isBag ? freight.getAmountPerBag() : freight.getAmountPerQuintal()) : isBag ? freight.getAmountPerBag() : freight.getAmountPerQuintal();
        BigDecimal additionalExpensesAmount = additionalExpensesRepo.findByProductIdAndRegionIdAndMillIdInAndDeletedFalse(productId, regionId, millIds).stream().map(additionalExpenses -> additionalExpensesRecord != null ? additionalExpensesRecord.getOrDefault(additionalExpenses.getId(), isBag ? additionalExpenses.getPricePerBag() : additionalExpenses.getPricePerQuintal()) : isBag ? additionalExpenses.getPricePerBag() : additionalExpenses.getPricePerQuintal()).collect(Collectors.collectingAndThen(Collectors.toList(), list -> list.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(list.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(list.size()), 3, RoundingMode.DOWN)));

        return Objects.requireNonNullElse(exMillPrice, BigDecimal.ZERO).add(Objects.requireNonNullElse(freightAmount, BigDecimal.ZERO)).add(Objects.requireNonNullElse(additionalExpensesAmount, BigDecimal.ZERO));
    }

    /**
     * Calculates the total price based on the provided purchase order information and response.
     *
     * @param purchaseOrderInformation The purchase order information.
     * @param response                 The purchase order information response.
     * @return The calculated total price.
     */
    public BigDecimal getTotalPrice(PurchaseOrderInformation purchaseOrderInformation, PurchaseOrderInformationDTO response) {
        BigDecimal billingPrice = getSafeValue(response.getBillingAmount());
        BigDecimal discount = getSafeValue(response.getDiscount());
        BigDecimal GST = getSafeValue(response.getGST());
        BigDecimal freightPrice = getSafeValue(response.getFreightAmount());

        BigDecimal totalPrice;

        if (purchaseOrderInformation.getDeliveryType() == DeliveryType.EX_MILL) {
            totalPrice = billingPrice.add(freightPrice);
        } else {
            totalPrice = billingPrice;
        }
        return applyDiscountAndGST(totalPrice, discount, GST);
    }

    /**
     * Applies discount and GST to the total price.
     *
     * @param totalPrice The total price before applying discount and GST.
     * @param discount   The discount percentage to apply.
     * @param GST        The GST percentage to apply.
     * @return The final price after applying discount and GST.
     */
    protected BigDecimal applyDiscountAndGST(BigDecimal totalPrice, BigDecimal discount, BigDecimal GST) {
        BigDecimal discountAmount = totalPrice.multiply(discount.divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        BigDecimal GSTAmount = totalPrice.multiply(GST.divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        return totalPrice.subtract(discountAmount).add(GSTAmount);
    }

    /**
     * Returns a safe value for the given BigDecimal. If the value is null, it returns BigDecimal.ZERO.
     *
     * @param value The BigDecimal value to check.
     * @return The safe value (either the original value or BigDecimal.ZERO).
     */
    protected BigDecimal getSafeValue(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * Maps a `ProductSaudaTerm` entity to a `ProductSaudaTermDTO`.
     *
     * @param productSaudaTerm The `ProductSaudaTerm` entity to map.
     * @return The mapped `ProductSaudaTermDTO` object.
     */
    public ProductSaudaTermDTO mapFromProductSaudaTermEntity(ProductSaudaTerm productSaudaTerm) {
        if (productSaudaTerm == null) {
            return null;
        }
        return modelMapper.map(productSaudaTerm, ProductSaudaTermDTO.class);
    }

    /**
     * Maps a `Products` entity to a `ProductDTO`.
     * This method retrieves additional information from the product bag mapping repository and sets the appropriate fields in the DTO.
     *
     * @param products The `Products` entity to map.
     * @return The mapped `ProductDTO` object with additional details.
     */
    public ProductDTO mapFromProductEntity(Products products) {
        if (products == null) {
            return null;
        }
        ProductDTO response = modelMapper.map(products, ProductDTO.class);
        response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
        response.setBagWeightList(productBagMappingRepo.findAllByProductAndDeletedFalse(products).stream().map(ProductBagMapping::getBagWeight).toList());
        return response;
    }

    /**
     * Maps a `Products` entity to a `ProductDTO`.
     * This method retrieves additional information from the product bag mapping repository and sets the appropriate fields in the DTO.
     *
     * @param products The `Products` entity to map.
     * @return The mapped `ProductDTO` object with additional details.
     */
    public ProductCatalogue mapToDTO(Products products) {
        if (products == null) {
            return null;
        }
        return modelMapper.map(products, ProductCatalogue.class);
    }

    /**
     * Maps a `ProductBagMapping` entity to a `ProductBagMappingDTO`.
     * This method retrieves additional information from the product and ex-mill price repositories and sets the appropriate fields in the DTO.
     *
     * @param entity The `ProductBagMapping` entity to map.
     * @return The mapped `ProductBagMappingDTO` object with additional details.
     */
    public ProductBagMappingDTO mapFromProductBagMapping(ProductBagMapping entity) {
        if (entity == null) {
            return new ProductBagMappingDTO();
        }
        ProductBagMappingDTO response = modelMapper.map(entity, ProductBagMappingDTO.class);
        response.setProduct(this.mapFromProductEntity(entity.getProduct()));
        response.setProductSKU(productHelper.buildSku(entity));
        response.setProductSKUHindi(productHelper.buildSkuHindi(entity));
        response.getProduct().setProductSku(response.getProductSKU());
        ExMillPrice exMillPrice = collectExMillPrice(entity.getId());
        response.getProduct().setUnitPricePerQuintal(exMillPrice.getUnitPricePerQuintal());
        response.getProduct().setUnitPricePerBag(exMillPrice.getUnitPricePerBag());
        response.setBagWeight(entity.getBagWeight() != null ? BigDecimal.valueOf(entity.getBagWeight()) : null);
        response.getProduct().setTotalAmount(Objects.requireNonNullElse(response.getProduct().getQuantityPerUnit(), BigDecimal.ZERO.multiply(Objects.requireNonNullElse(response.getProduct().getUnitPricePerQuintal(), BigDecimal.ZERO)).add(Objects.requireNonNullElse(response.getProduct().getFreightAmount(), BigDecimal.ZERO)).add(Objects.requireNonNullElse(response.getProduct().getAdditionalAmount(), BigDecimal.ZERO))));
        response.getProduct().setTallyItemName(response.getTallyItemName());
        response.getProduct().setTallySalesAccountName(response.getTallySalesAccountName());
        // Map new fields
        if (entity.getParentProductBagMapping() != null) {
            response.setParentId(entity.getParentProductBagMapping().getId());
            if (entity.getParentProductBagMapping().getProduct() != null)
                response.setParentProductSKU(productHelper.buildSku(entity.getParentProductBagMapping()));
        }
        response.setOperation(entity.getOperation());
        response.setOperationValue(entity.getOperationValue());
        return response;
    }

    public ProductBagMappingDTO mapFromProductBagMappingLite(ProductBagMapping entity) {
        if (entity == null) {
            return new ProductBagMappingDTO();
        }
        ProductBagMappingDTO response = modelMapper.map(entity, ProductBagMappingDTO.class);
        response.setProduct(this.mapFromProductEntity(entity.getProduct()));
        response.setProductSKU(productHelper.buildSku(entity));
        response.setProductSKUHindi(productHelper.buildSkuHindi(entity));
        response.getProduct().setProductSku(response.getProductSKU());
        response.setBagWeight(entity.getBagWeight() != null ? BigDecimal.valueOf(entity.getBagWeight()) : null);
        response.getProduct().setTallyItemName(response.getTallyItemName());
        response.getProduct().setTallySalesAccountName(response.getTallySalesAccountName());
        // Map new fields
        if (entity.getParentProductBagMapping() != null) {
            response.setParentId(entity.getParentProductBagMapping().getId());
            if (entity.getParentProductBagMapping().getProduct() != null)
                response.setParentProductSKU(productHelper.buildSku(entity.getParentProductBagMapping()));
        }
        response.setOperation(entity.getOperation());
        response.setOperationValue(entity.getOperationValue());
        return response;
    }

    /**
     * Maps a `Products` entity to a list of `ProductDTO` objects.
     * This method retrieves additional information from the product bag mapping repository and sets the appropriate fields in each DTO.
     *
     * @param products The `Products` entity to map.
     * @param mills    A list of mill IDs to filter the ex-mill prices.
     * @return A list of mapped `ProductDTO` objects with additional details.
     */
    public List<ProductDTO> mapProductEntityExplicitly(Products products, List<Long> mills) {
        if (products == null) {
            return List.of();
        }
        return productBagMappingRepo.findAllByProductAndDeletedFalse(products).stream().map(productBagMapping -> {
            ProductDTO response = modelMapper.map(products, ProductDTO.class);
            response.setId(productBagMapping.getId());
            response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
            response.setProductSku(productHelper.buildSku(productBagMapping));
            response.setProductSKUHindi(productHelper.buildSkuHindi(productBagMapping));
            List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(productBagMapping.getId(), mills);
            response.setUnitPricePerQuintal(exMillPrices.stream().map(ExMillPrice::getUnitPricePerQuintal).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), RoundingMode.HALF_UP));
            response.setUnitPricePerBag(exMillPrices.stream().map(ExMillPrice::getUnitPricePerBag).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), RoundingMode.HALF_UP));
            response.setBagWeight(productBagMapping.getBagWeight());
            response.setGstPercentage(productBagMapping.getGstPercentage());
            response.setTallyItemName(productBagMapping.getTallyItemName());
            response.setTallySalesAccountName(productBagMapping.getTallySalesAccountName());
            return response;
        }).toList();
    }

    /**
     * Collects the ex-mill price for a given product ID.
     *
     * @param productId The ID of the product.
     * @return The collected `ExMillPrice` object with average unit prices.
     */
    protected ExMillPrice collectExMillPrice(Long productId) {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(productId, userAuthProvider.getUserDetails().getMills());
        return ExMillPrice.builder().unitPricePerQuintal(exMillPrices.stream().map(ExMillPrice::getUnitPricePerQuintal).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN)).unitPricePerBag(exMillPrices.stream().map(ExMillPrice::getUnitPricePerBag).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN)).build();
    }

    /**
     * Maps a `QualityCheckReport` entity to a `QualityCheckReportDTO`.
     * This method retrieves additional information from the QC claim repository and sets the appropriate fields in the DTO.
     *
     * @param qualityCheckReport The `QualityCheckReport` entity to map.
     * @param inProcess          Indicates if the report is in process.
     * @return The mapped `QualityCheckReportDTO` object with additional details.
     */
    public QualityCheckReportDTO mapFromQualityCheckReportEntity(QualityCheckReport qualityCheckReport, boolean inProcess) {
        QualityCheckReportDTO response;
        if (qualityCheckReport != null) {
            QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(qualityCheckReport.getId()).orElse(null);
            response = modelMapper.map(qualityCheckReport, QualityCheckReportDTO.class);
            response.setGluten(qualityCheckReport.getGluten() + Objects.requireNonNullElse(qualityCheckReport.getGlutenSuffix(), FormSuffix.NONE).getValue());
            response.setGlutenLimit(limitReturnIfTrigger(qcClaim, "gluten"));
            response.setHectorLiter(qualityCheckReport.getHectorLiter() + Objects.requireNonNullElse(qualityCheckReport.getHectorLiterSuffix(), FormSuffix.NONE).getValue());
            response.setHectorLiterLimit(limitReturnIfTrigger(qcClaim, "hectorLiter"));
            response.setMoisture(qualityCheckReport.getMoisture() + Objects.requireNonNullElse(qualityCheckReport.getMoistureSuffix(), FormSuffix.NONE).getValue());
            response.setMoistureLimit(limitReturnIfTrigger(qcClaim, "moisture"));
            response.setRefraction(qualityCheckReport.getRefraction() + Objects.requireNonNullElse(qualityCheckReport.getRefractionSuffix(), FormSuffix.NONE).getValue());
            response.setRefractionLimit(limitReturnIfTrigger(qcClaim, "refraction"));
            response.setSedimentationValue(qualityCheckReport.getSedimentationValue() + Objects.requireNonNullElse(qualityCheckReport.getSedimentationValueSuffix(), FormSuffix.NONE).getValue());
            response.setSedimentationValueLimit(limitReturnIfTrigger(qcClaim, "sedimentationValue"));
//            setSuggestedAmount(qualityCheckReport, response);
            response.setStatus("COMPLETE");
            // Populate dynamic QC field values for QualityCardView keys when feature is enabled
            if (featureSource.isEnabled("feature.purchase_qc.dynamic_value.enabled")) {
                List<QualityCardView> cardViews = qualityCardViewRepo.findAllByDeletedFalse();
                if (!cardViews.isEmpty()) {
                    Map<String, String> dynamicValues = new LinkedHashMap<>();
                    Map<String, QCDynamicField> qcDynamicFields = qualityCheckReport.getQcDynamicFields();
                    // Default fields are already handled as top-level DTO properties; skip them to avoid duplicates.
                    List<String> defaultFields = List.of("moisture", "hectorLiter", "refraction", "gluten", "sedimentationValue");
                    for (QualityCardView view : cardViews) {
                        String key = view.getViewElement();
                        if (key == null || key.trim().isEmpty()) continue;
                        if (defaultFields.contains(key)) continue; // skip — already serialised as dedicated DTO fields
                        QCDynamicField dynField = qcDynamicFields != null ? qcDynamicFields.get(key) : null;
                        // value
                        if (dynField != null && dynField.getValue() != null) {
                            dynamicValues.put(key, dynField.getValue() + Objects.requireNonNullElse(dynField.getSuffix(), FormSuffix.NONE).getValue());
                        } else {
                            dynamicValues.put(key, null);
                        }
                        // limit — only include when the value exceeds the configured margin (mirrors static field behaviour)
                        dynamicValues.put(key + "Limit", dynField != null ? computeDynamicLimit(key, dynField.getValue()) : null);
                    }
                    response.setDynamicValues(dynamicValues);
                }
            }
        } else {
            if (inProcess) {
                response = QualityCheckReportDTO.builder().moisture(null).hectorLiter(null).refraction(null).claim(false).build();
                response.setId(-1L);
                response.setStatus(SaudaStatus.QC_STARTED.name());
            } else {
                response = QualityCheckReportDTO.builder().moisture(null).hectorLiter(null).refraction(null).claim(false).build();
                response.setId(-1L);
                response.setStatus("QC_NOT_STARTED");
            }
        }
        return response;
    }

    /**
     * Returns the limit for a specific field based on the QC claim.
     *
     * @param qcClaim   The QC claim object.
     * @param fieldName The name of the field to check.
     * @return The limit string if applicable, otherwise null.
     */
    protected String limitReturnIfTrigger(QCClaim qcClaim, String fieldName) {
        if (qcClaim != null) {
            switch (fieldName) {
                case "moisture" -> {
                    return qcClaim.isMoistureClaim() ? collectLimit("moisture") : null;
                }
                case "hectorLiter" -> {
                    return qcClaim.isHectorLiterClaim() ? collectLimit("hectorLiter") : null;
                }
                case "refraction" -> {
                    return qcClaim.isRefractionClaim() ? collectLimit("refraction") : null;
                }
                case "gluten" -> {
                    return qcClaim.isGlutenClaim() ? collectLimit("gluten") : null;
                }
                case "sedimentationValue" -> {
                    return qcClaim.isSedimentationValueClaim() ? collectLimit("sedimentationValue") : null;
                }
            }
        }
        return null;
    }

    /**
     * Collects the limit for a specific access key.
     *
     * @param accessKey The access key to check.
     * @return The limit string if applicable, otherwise null.
     */
    protected String collectLimit(String accessKey) {
        return qualityCheckMarginValuesRepo.findByAccessKey(accessKey).map(entity -> {
            String upperMargin = Objects.requireNonNullElse(String.valueOf(entity.getUpperMarginValue()), "");
            String lowerMargin = Objects.requireNonNullElse(String.valueOf(entity.getLowerMarginValue()), "");
            if (StringUtils.hasLength(upperMargin) && StringUtils.hasLength(lowerMargin)) {
                return lowerMargin + " - " + upperMargin;
            } else if (StringUtils.hasLength(upperMargin)) {
                return "≤ " + upperMargin;  // Using Unicode ≤ symbol
            } else if (StringUtils.hasLength(lowerMargin)) {
                return "≥ " + lowerMargin;  // Using Unicode ≥ symbol
            } else return null;
        }).orElse(null);
    }

    /**
     * Checks whether {@code value} exceeds the configured margin for {@code accessKey} and, if so,
     * returns the formatted limit string (e.g. "5.00 - 10.00"). Returns {@code null} when:
     * <ul>
     *   <li>no margin is configured for the key, or</li>
     *   <li>the value is {@code null}, or</li>
     *   <li>the value is within the acceptable range.</li>
     * </ul>
     * A single DB call per key is made — both the exceed-check and the limit-string formatting
     * are derived from the same {@code QualityCheckMarginValues} entity.
     *
     * @param accessKey The dynamic QC field key (e.g. "mud", "broken").
     * @param value     The measured value to evaluate.
     * @return Formatted limit string if the value exceeds the limit, otherwise {@code null}.
     */
    protected String computeDynamicLimit(String accessKey, BigDecimal value) {
        if (value == null) return null;
        return qualityCheckMarginValuesRepo.findByAccessKey(accessKey).map(entity -> {
            BigDecimal upper = entity.getUpperMarginValue();
            BigDecimal lower = entity.getLowerMarginValue();
            boolean exceeded;
            if (upper != null && lower != null) {
                exceeded = value.compareTo(lower) < 0 || value.compareTo(upper) > 0;
            } else if (upper != null) {
                exceeded = value.compareTo(upper) > 0;
            } else if (lower != null) {
                exceeded = value.compareTo(lower) < 0;
            } else {
                return null; // no limit configured
            }
            if (!exceeded) return null;
            String upperStr = upper != null ? String.valueOf(upper) : null;
            String lowerStr = lower != null ? String.valueOf(lower) : null;
            if (StringUtils.hasLength(upperStr) && StringUtils.hasLength(lowerStr)) {
                return lowerStr + " - " + upperStr;
            } else if (StringUtils.hasLength(upperStr)) {
                return "≤ " + upperStr;
            } else if (StringUtils.hasLength(lowerStr)) {
                return "≥ " + lowerStr;
            }
            return null;
        }).orElse(null);
    }

    /**
     * Maps a `Region` entity to a `RegionDTO`.
     * This method retrieves additional information from the state information cache and sets the appropriate fields in the DTO.
     *
     * @param region The `Region` entity to map.
     * @return The mapped `RegionDTO` object with additional details.
     */
    public RegionDTO mapFromRegionEntity(Region region) {
        if (region == null) {
            return null;
        }
        RegionDTO response = modelMapper.map(region, RegionDTO.class);
        response.setRegionName(LanguageDetect.getFieldValue(response, "regionName"));
        return response;
    }

    /**
     * Maps a `customer` entity to a `CustomerDTO`.
     * This method retrieves additional information from the state information cache and sets the appropriate fields in the DTO.
     *
     * @param customer The `customer` entity to map.
     * @return The mapped `CustomerDTO` object with additional details.
     */
    public CustomerDto mapFromCustomerEntityForSales(Customer customer) {
        CustomerDto response = modelMapper.map(customer, CustomerDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setState(LanguageDetect.getFieldValue(response, "state"));
        response.setAssociatedRegionName(Objects.nonNull(customer.getAssociatedRegion()) ? regionRepo.findById(customer.getAssociatedRegion()).map(this::mapFromRegionEntity).orElse(null) : null);
        response.setAssociatedPriceMill(Objects.nonNull(customer.getAssociatedPriceMillForSales()) ? this.mapFromMillEntity(millRepo.findById(customer.getAssociatedPriceMillForSales()).orElse(null)) : null);
        SaudaSummery saudaReport = getSaudaReportForSales(customer.getId(), false);
        response.setTotalSauda((long) saudaReport.saudaCount());
        response.setTotalPrice(saudaReport.totalSaudaAmount());

        // Load sales managers for distributor/trader
        if (customer.isDistributor() || customer.isTrader()) {
            List<Long> salesManagerIds = customerSalesManagerRepo.findAllByCustomerIdAndDeletedFalse(customer.getId())
                    .stream()
                    .map(CustomerSalesManager::getSalesManagerId)
                    .toList();

            if (!salesManagerIds.isEmpty()) {
                List<UserDTO> salesManagers = userRepo.findAllById(salesManagerIds)
                        .stream()
                        .filter(user -> !user.isDeleted())
                        .map(this::mapFromUserEntity)
                        .toList();
                response.setSalesManagers(salesManagers.isEmpty() ? null : salesManagers);
            }
        }

        return response;
    }

    /**
     * Maps a `Broker` entity to a `BrokerDTO` for Sales.
     * This method retrieves additional information from the state information cache and sets the appropriate fields in the DTO.
     *
     * @param broker The `Broker` entity to map.
     * @return The mapped `BrokerDTO` object with additional details.
     */
    public BrokerDTO mapFromBrokerEntityForSales(Broker broker) {
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setState(LanguageDetect.getFieldValue(response, "state"));
        response.setAssociatedRegionName(Objects.nonNull(broker.getAssociatedRegion()) ? regionRepo.findById(broker.getAssociatedRegion()).map(this::mapFromRegionEntity).orElse(null) : null);
        response.setAssociatedPriceMill(Objects.nonNull(broker.getAssociatedPriceMillForSales()) ? this.mapFromMillEntity(millRepo.findById(broker.getAssociatedPriceMillForSales()).orElse(null)) : null);
        SaudaSummery saudaReport = getSaudaReportForSales(broker.getId(), true);
        response.setTotalSauda((long) saudaReport.saudaCount());
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        response.setTallyBrokerCode(broker.getTallyBrokerCodeSales());
        return response;
    }

    /**
     * Maps a `Segmentation` entity to a `SegmentationDTO` for Sales.
     * This method retrieves additional information from the customer and broker repositories and sets the appropriate fields in the DTO.
     *
     * @param segmentation The `Segmentation` entity to map.
     * @return The mapped `SegmentationDTO` object with additional sales-related details.
     */
    public SegmentationDTO mapFromSegmentEntityForSales(Segmentation segmentation) {
        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
        if (segmentationDTO.isCustomerId()) {
            List<CustomerDto> CustomerList = customerRepo.findAllByIdAndSalesSupplierTrue(segmentationDTO.getIds()).stream().map(this::mapFromCustomerEntityForSales).toList();
            segmentationDTO.setCustomer(CustomerList);
        } else if (segmentationDTO.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllByIdAndSalesSupplierTrue(segmentationDTO.getIds()).stream().map(this::mapFromBrokerEntityForSales).toList();
            segmentationDTO.setBroker(brokerList);
        }
        return segmentationDTO;
    }

    /**
     * Retrieves a summary of sauda reports for sale based on the merchant ID and broker status.
     *
     * @param merchantId The ID of the merchant.
     * @param isBroker   Indicates if the report is for a broker.
     * @return A `SaudaSummery` object containing the sauda count and total amount.
     */
    public SaudaSummery getSaudaReportForSales(Long merchantId, boolean isBroker) {
        List<ProductSaudaResponse> saudaBooks;
        if (isBroker) {
            saudaBooks = Stream.concat(productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.SCHEDULED).stream(), productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.DISPATCHED).stream()).distinct().toList();
        } else {
            saudaBooks = Stream.concat(productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.SCHEDULED).stream(), productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.DISPATCHED).stream()).distinct().toList();
        }
        BigDecimal totalAmount = saudaBooks.stream().map(e -> StringUtils.hasLength(e.getType()) && e.getType().equalsIgnoreCase("BAG") ? Objects.requireNonNullElse(e.getSupplierRequestPrice(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(e.getQuantityPerBag(), BigDecimal.ZERO)) : Objects.requireNonNullElse(e.getSupplierRequestPrice(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(e.getQuantityPerQuintal(), BigDecimal.ZERO))).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SaudaSummery(saudaBooks.size(), totalAmount);
    }

    /**
     * Maps a `SaudaBook` entity to a `SaudaBookDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param saudaBook The `SaudaBook` entity to map.
     * @return The mapped `SaudaBookDTO` object with additional details.
     */
    public SaudaBookDTO mapToSaudaBookEntity(SaudaBook saudaBook) {
        SaudaBookDTO dto = modelMapper.map(saudaBook, SaudaBookDTO.class);
        if (saudaBook.getValidateBy() != null)
            dto.setValidateUser(this.mapFromUserEntity(userRepo.findById(saudaBook.getValidateBy()).orElse(User.builder().build())));
        if (saudaBook.getBrokerId() != null) {
            dto.setBroker(this.mapFromBrokerEntityForPurchase(brokerRepo.findById(saudaBook.getBrokerId()).orElse(Broker.builder().build())));
        } else if (saudaBook.getPartyId() != null) {
            dto.setParty(this.mapFromPartyEntity(partyRepo.findById(saudaBook.getPartyId()).orElse(Party.builder().build())));
        }
        if (saudaBook.getBhaavId() != null)
            dto.setBhaav(this.mapToBhaavEntity(bhaavBookRepo.findById(saudaBook.getBhaavId()).orElse(null)));
        if (saudaBook.getState() != null)
            dto.setState(this.mapFromStateEntity(stateRepo.findById(saudaBook.getState()).orElseGet(() -> State.builder().build())));
        if (saudaBook.getBhaavResponseId() != null) {
            List<SaudaTerm> activeTerms = saudaTermRepo.findAllByBhaavResponseIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(saudaBook.getBhaavResponseId());
            if (activeTerms.size() > 1) {
                log.warn("Multiple active sauda_term rows found for bhaavResponseId={}, using the latest row", saudaBook.getBhaavResponseId());
            }
            SaudaTerm resolvedSaudaTerm = activeTerms.stream().findFirst().orElseGet(() ->
                    saudaTermRepo.findFirstByBhaavResponseIdOrderByDeletedAscUpdatedAtDescIdDesc(saudaBook.getBhaavResponseId()).orElse(SaudaTerm.builder().build())
            );
            dto.setSaudaTerm(modelMapper.map(resolvedSaudaTerm, SaudaTermDTO.class));
        }
        // Calculate truckInParking:
        // Parking = trucks that have arrived (gate pass created via Shipment linked to this sauda)
        //           but have NOT yet completed payment.
        // Two sub-conditions (mutually exclusive):
        //   1. Gate pass / Shipment exists for this sauda but inbound process not yet started
        //      (no InboundDetails record for that shipment+sauda).
        //   2. Inbound process started (InboundDetails exists) but payment not yet completed.
        // Combined formula: shipmentCount – paymentCompletedInboundCount
        if (saudaBook.getId() != null) {
            long shipmentCount = shipmentRepo.countBySaudaIdAndDeletedFalse(saudaBook.getId());
            long paymentCompletedCount = inboundDetailsRepo.countBySaudaIdAndSaudaStatusAndDeletedFalse(
                    saudaBook.getId(), SaudaStatus.PAYMENT_COMPLETED);
            dto.setTruckInParking((int) Math.max(0L, shipmentCount - paymentCompletedCount));
        }
        return dto;
    }

    /**
     * Maps a `BhaavBook` entity to a `BhaavBookDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param bhaavBook The `BhaavBook` entity to map.
     * @return The mapped `BhaavBookDTO` object with additional details.
     */
    public BhaavBookDTO mapToBhaavEntity(BhaavBook bhaavBook) {
        if (bhaavBook == null) return null;
        BhaavBookDTO bhaavBookDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        if (bhaavBook.getState() != null)
            bhaavBookDTO.setStateName(this.mapFromStateEntity(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build())));
        if (bhaavBook.getMillIds() != null && !bhaavBook.getMillIds().isEmpty())
            bhaavBookDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(this::mapFromMillEntity).toList());
        return bhaavBookDTO;
    }

    /**
     * Maps a `BhaavResponse` entity to a `BhaavResponseDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param bhaavResponse The `BhaavResponse` entity to map.
     * @return The mapped `BhaavResponseDTO` object with additional details.
     */
    public BhaavResponseDTO mapToBhaavResponse(BhaavResponse bhaavResponse) {
        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);

        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            dto.setBroker(this.mapFromBrokerEntityForPurchase(brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build())));
        } else if (bhaavResponse.getPartyId() != null) {
            dto.setParty(this.mapFromPartyEntity(partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build())));
        }
        dto.setStateName(this.mapFromStateEntity(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build())));
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            dto.setSaudaId(saudaBookRepo.findByBhaavResponseId(bhaavResponse.getId()).orElse(SaudaBook.builder().build()).getSaudaId());
        }
        dto.setDeliveryDate(bhaavResponse.getExpectedDeliveryDate());
        return dto;
    }

    /**
     * Maps a `Shipment` entity to a `ShipmentDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param shipment The `Shipment` entity to map.
     * @return The mapped `ShipmentDTO` object with additional details.
     */
    public ShipmentDTO mapFromShipmentEntity(Shipment shipment) {

        return modelMapper.map(shipment, ShipmentDTO.class);
    }

    /**
     * Maps a `Shooting` entity to a `ShootingDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param shooting The `Shooting` entity to map.
     * @return The mapped `ShootingDTO` object with additional details.
     */
    public ShootingDTO mapFromShootingReport(Shooting shooting) {
        List<ProductionLine> productionLines = productionLineRepo.findAll();
        ShootingDTO shootingResponse = modelMapper.map(shooting, ShootingDTO.class);

        List<MillUnitConsumtionDTO> millDetailsDTO = shooting.getMillBagsQuantity().entrySet().stream().map(e -> {
            MillUnitConsumtionDTO millUnitConsumtionDTO = new MillUnitConsumtionDTO();
            ProductionLine productionLine = productionLines.stream().filter(m -> m.getId().equals(e.getKey())).findFirst().orElse(null);
            millUnitConsumtionDTO.setProductionLine(this.mapFromProductionLineEntity(productionLine));
            millUnitConsumtionDTO.setMillBagsQuantity(e.getValue());
            millUnitConsumtionDTO.setMillId(e.getKey());
            return millUnitConsumtionDTO;
        }).toList();

        List<BagDetailsDTO> bagDetails = shooting.getBagDetails().entrySet().stream().map(e -> {
            BagDetailsDTO bagDetailsDTO = new BagDetailsDTO();
            bagDetailsDTO.setBagSize(e.getKey());
            bagDetailsDTO.setBagCount(e.getValue());
            return bagDetailsDTO;
        }).toList();

        shootingResponse.setMillDetails(millDetailsDTO);
        shootingResponse.setBagDetails(bagDetails);

        return shootingResponse;
    }

    /**
     * Maps a `SmallPacking` entity to a `SmallPackingRecord`.
     * This method retrieves additional information from the product bag mapping repository and sets the appropriate fields in the record.
     *
     * @param smallPacking The `SmallPacking` entity to map.
     * @return The mapped `SmallPackingRecord` object with additional details.
     */
    public SmallPackingRecord mapFromSmallPackingEntity(SmallPacking smallPacking) {
        ProductBagMappingDTO productBagMappingDTO = this.mapFromProductBagMapping(smallPacking.getProduct());
        return new SmallPackingRecord(productBagMappingDTO.getId(), productBagMappingDTO, smallPacking.getProduct().getBagWeight(), smallPacking.getOpening(), Objects.requireNonNullElse(smallPacking.getOpening(), BigDecimal.ZERO).add(Objects.requireNonNullElse(smallPacking.getProduction(), BigDecimal.ZERO)).subtract(Objects.requireNonNullElse(smallPacking.getDelivery(), BigDecimal.ZERO)), smallPacking.getProduction(), smallPacking.getDelivery());
    }

    /**
     * Maps a `State` entity to a `StateDTO`.
     * This method retrieves additional information from the state information cache and sets the appropriate fields in the DTO.
     *
     * @param state The `State` entity to map.
     * @return The mapped `StateDTO` object with additional details.
     */
    public StateDTO mapFromStateEntity(State state) {
        if (state == null) {
            return null;
        }
        StateDTO response = modelMapper.map(state, StateDTO.class);
        response.setStateName(LanguageDetect.getFieldValue(response, "stateName"));
        return response;
    }

    /**
     * Maps a `TransportRequest` entity to a `TransportRequestDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param transportRequest The `TransportRequest` entity to map.
     * @return The mapped `TransportRequestDTO` object with additional details.
     */
    public TransportRequestDTO mapFromTransportRequestEntity(TransportRequest transportRequest) {
        if (transportRequest == null) {
            return null;
        }
        Mill mill;
        if (transportRequest.getMillId() != null) {
            mill = millRepo.findById(transportRequest.getMillId()).orElse(null);
        } else {
            mill = null;
        }

        Region region;
        if (transportRequest.getRegionId() != null) {
            region = regionRepo.findById(transportRequest.getRegionId()).orElse(null);
        } else {
            region = null;
        }

        List<ProductBagMapping> products;
        if (transportRequest.getProductIds() == null) {
            products = List.of();
        } else {
            products = productBagMappingRepo.findAllById(transportRequest.getProductIds());
        }

        TransportRequestDTO transportRequestDTO = modelMapper.map(transportRequest, TransportRequestDTO.class);
        transportRequestDTO.setMill(this.mapFromMillEntity(mill));
        transportRequestDTO.setRegion(this.mapFromRegionEntity(region));
        transportRequestDTO.setProducts(products.stream().map(this::mapFromProductBagMapping).toList());
        return transportRequestDTO;
    }

    /**
     * Maps a `TransporterSauda` entity to a `TransportSaudaDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param transporterSauda The `TransporterSauda` entity to map.
     * @return The mapped `TransportSaudaDTO` object with additional details.
     */
    public TransportSaudaDTO mapFromTransporterSaudaEntity(TransporterSauda transporterSauda) {
        if (transporterSauda == null) {
            return null;
        }
        TransporterDTO transporterDTO = this.mapFromTransportEntity(transporterRepo.findById(transporterSauda.getTransporterId()).orElse(null));
        TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId()).orElse(null);
        TransportSaudaDTO transportSaudaDTO = modelMapper.map(transporterSauda, TransportSaudaDTO.class);
        transportSaudaDTO.setTransportRequest(mapFromTransportRequestEntity(transportRequest));
        transportSaudaDTO.setTransporter(transporterDTO);
        assert transportRequest != null;
        transportSaudaDTO.setTotalAmount(Objects.requireNonNullElse(transporterSauda.getTransporterRequestFreightRate(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(transportRequest.getTotalQuantity(), BigDecimal.ONE)));
        return transportSaudaDTO;
    }

    /**
     * Maps a `Segmentation` entity to a `SegmentationDTO` for Transport.
     * This method retrieves additional information from the transporter repository and sets the appropriate fields in the DTO.
     *
     * @param segmentation The `Segmentation` entity to map.
     * @return The mapped `SegmentationDTO` object with additional details.
     */
    public SegmentationDTO mapFromSegmentEntityForTransport(Segmentation segmentation) {
        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
        if (segmentation.isTransporterId()) {
            List<TransporterDTO> transporterDTOS = transporterRepo.findAllById(segmentationDTO.getIds()).stream().map(this::mapFromTransportEntity).toList();
            segmentationDTO.setTransporter(transporterDTOS);
        }
        return segmentationDTO;
    }

    /**
     * Maps a `Transporter` entity to a `TransporterDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param transporter The `Transporter` entity to map.
     * @return The mapped `TransporterDTO` object with additional details.
     */
    public TransporterDTO mapFromTransportEntity(Transporter transporter) {
        if (transporter == null) return null;
        TransporterDTO response = modelMapper.map(transporter, TransporterDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setRegion(this.mapFromRegionEntity(regionRepo.findById(transporter.getRegionId()).orElse(null)));
        response.setTotalSauda(transportSaudaRepo.countByTransporterId(transporter.getId()));
        response.setTotalPrice(transportSaudaRepo.findByTransportRequestIdAndDeletedFalse(transporter.getId()).stream().map(TransporterSauda::getBalance).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        return response;
    }

    /**
     * Maps a `UnloadingReport` entity to a `UnloadingReportDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param unloadingReport The `UnloadingReport` entity to map.
     * @return The mapped `UnloadingReportDTO` object with additional details.
     */
    public UnloadingReportDTO mapToUnloadingReportEntity(UnloadingReport unloadingReport) {
        Shipment shipment = unloadingReport.getShipmentId() != null ? shipmentRepo.findById(unloadingReport.getShipmentId()).orElse(Shipment.builder().bags(0).build()) : Shipment.builder().bags(0).build();
        WeightAndBagMarginPrice weightAndBagMarginPrice = weightAndBagMarginPriceRepo.findAll().stream().findFirst().orElse(WeightAndBagMarginPrice.builder().dankiDamageMarginPrice(BigDecimal.ZERO).rezaMarginPrice(BigDecimal.ZERO).mixedBagsMarginPrice(BigDecimal.ZERO).plasticBagsMarginPrice(BigDecimal.ZERO).build());

//        List<QCAmount> suggestedAmount = getQcAmounts(unloadingReport, weightAndBagMarginPrice);

        UnloadingReportDTO response = modelMapper.map(unloadingReport, UnloadingReportDTO.class);
//        response.setSuggestedAmounts(suggestedAmount);
        if (Objects.requireNonNullElse(unloadingReport.getReza(), 0L) > 0L || Objects.requireNonNullElse(unloadingReport.getMixedBags(), 0L) > 0L || Objects.requireNonNullElse(unloadingReport.getPlasticBags(), 0L) > 0L || Objects.requireNonNullElse(unloadingReport.getDankiDamage(), 0L) > 0L) {
            response.setIsClaimed(true);
        }
        return response;
    }

    /**
     * Maps a `User` entity to a `UserDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param user The `User` entity to map.
     * @return The mapped `UserDTO` object with additional details.
     */
    public UserDTO mapFromUserEntity(User user) {
        if (user == null) {
            return null;
        }
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
        userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(this::mapFromMillEntity).toList());
        userDTO.setRole(collectRoleBase(user));
        return userDTO;
    }

    /**
     * Maps an `InventoryStockReport` entity to an `InventoryStockReportDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param inventoryStockReport The `InventoryStockReport` entity to map.
     * @return The mapped `InventoryStockReportDTO` object with additional details.
     */
    protected InventoryStockReportDTO mapFromInventoryStockReportEntity(InventoryStockReport inventoryStockReport) {
        InventoryStockReportDTO inventoryStockReportDTO = modelMapper.map(inventoryStockReport, InventoryStockReportDTO.class);
        if (inventoryStockReport.getInventory() != null) {
            inventoryStockReportDTO.setInventory(modelMapper.map(inventoryStockReport.getInventory(), InventoryDTO.class));
            inventoryStockReportDTO.setInventoryId(inventoryStockReport.getInventory().getId());
        }
        if (inventoryStockReport.getMillId() != null) {
            List<Long> millIds = List.of(inventoryStockReport.getMillId());
            inventoryStockReportDTO.setMillIds(millIds);
            inventoryStockReportDTO.setAssociatedMillIds(millIds);
        }
        return inventoryStockReportDTO;
    }

    /**
     * Maps an `InventoryStockReport` entity to a `ConsumptionReport`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param inventoryStockReport The `InventoryStockReport` entity to map.
     * @return The mapped `ConsumptionReport` object with additional details.
     */
    protected ConsumptionReport mapFromInventoryStockReportEntityToConsumptionReport(InventoryStockReport inventoryStockReport) {
        ConsumptionReport inventoryStockReportDTO = modelMapper.map(inventoryStockReport, ConsumptionReport.class);
        inventoryStockReportDTO.setInventory(modelMapper.map(inventoryStockReport.getInventory(), InventoryDTO.class));
        if (inventoryStockReport.getMillId() != null) {
            inventoryStockReportDTO.setMillIds(List.of(inventoryStockReport.getMillId()));
        }
        return inventoryStockReportDTO;
    }

    /**
     * Collects the role base for a given user.
     * This method retrieves the roles associated with the user and maps them to a list of role names.
     *
     * @param user The `User` entity to collect roles for.
     * @return A list of role names associated with the user.
     */
    public List<String> collectRoleBase(User user) {
        return userRolesRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(userRoles -> roleRepo.findById(userRoles.getRoleId()).map(role -> role.getRoleName().name()).orElse(null)).toList();
    }

    /**
     * Maps a `SchedulerProperties` entity to a `SchedulerPropertiesDTO`.
     *
     * @param schedulerProperties The `SchedulerProperties` entity to map.
     * @return The mapped `SchedulerPropertiesDTO` object.
     */
    public SchedulerPropertiesDTO mapFromSchedulerPropertiesEntity(SchedulerProperties schedulerProperties) {
        if (schedulerProperties == null) {
            return null;
        }
        return modelMapper.map(schedulerProperties, SchedulerPropertiesDTO.class);
    }

    public ShortageMarginDTO mapFromShortageMarginEntity(ShortageMargin shortageMargin) {
        if (shortageMargin == null) {
            return null;
        }
        ShortageMarginDTO shortageMarginDTO = modelMapper.map(shortageMargin, ShortageMarginDTO.class);
        List<MillDTO> mills = millRepo.findAllById(shortageMargin.getMillIds()).stream().map(this::mapFromMillEntity).toList();
        shortageMarginDTO.setMills(mills);
        return shortageMarginDTO;
    }

    /**
     * Collects the requirement ID from a given string.
     * This method extracts the numeric part of the requirement ID and converts it to a Long.
     *
     * @param requirementId The requirement ID string to extract from.
     * @return The extracted Long value from the requirement ID.
     */
    protected Long collectFromRequirementId(String requirementId) {
        return Long.parseLong(requirementId.substring(9).replaceAll("\\s*", ""));
    }

    /**
     * Generates a requirement ID based on the given ID and creation date.
     * This method formats the creation date to a specific pattern and concatenates it with the ID.
     *
     * @param id             The ID to include in the requirement ID.
     * @param createDateTime The creation date to format and include in the requirement ID.
     * @return The generated requirement ID string.
     */
    protected String generateRequirementId(Long id, LocalDateTime createDateTime) {
        String idString = String.valueOf(id);
        String dateString = createDateTime.format(DateTimeFormatter.ofPattern("yyMMdd"));
        return "REQ" + dateString + idString;
    }

    /**
     * Calculates the price per bag based on quintal price and bag weight in kilograms.
     *
     * @param quintalPrice Price per quintal (100 kg)
     * @param bagWeightKg  Weight of the bag in kilograms
     * @return Price of a single bag
     * @throws IllegalArgumentException if weight or price is negative
     */
    @SneakyThrows
    public double calculatePerBagPrice(double quintalPrice, double bagWeightKg) {
        if (quintalPrice < 0 || bagWeightKg < 0) {
            throw new InvalidArgumentException("Price and weight must be non-negative");
        }
        return (bagWeightKg / 100.0) * quintalPrice;
    }

    /**
     * Calculates the price per quintal (100 kg) based on a single bag price and its weight in kilograms.
     *
     * @param perBagPrice Price of a single bag
     * @param bagWeightKg Weight of the bag in kilograms
     * @return Price per quintal
     * @throws IllegalArgumentException if weight is non-positive or price is negative
     */
    @SneakyThrows
    public double calculatePerQuintalPrice(double perBagPrice, double bagWeightKg) {
        if (perBagPrice < 0 || bagWeightKg <= 0) {
            throw new InvalidArgumentException("Price must be non-negative and weight must be greater than zero");
        }
        return (perBagPrice / bagWeightKg) * 100.0;
    }

    /**
     * Maps a `TemporaryLeader` entity to a `TemporaryLeaderDTO`.
     * This method retrieves additional information from various repositories and sets the appropriate fields in the DTO.
     *
     * @param temporaryLeader The `TemporaryLeader` entity to map.
     * @return The mapped `TemporaryLeaderDTO` object with additional details.
     */
    public TemporaryLeaderDTO mapFromTemporaryLeaderEntity(TemporaryLeader temporaryLeader) {
        if (temporaryLeader == null) {
            return null;
        }
        TemporaryLeaderDTO response = modelMapper.map(temporaryLeader, TemporaryLeaderDTO.class);
        response.setName(response.getName().strip());
        return response;
    }

    public StockItemDTO mapFromStockItemEntity(StockItem stockItem) {
        if (stockItem == null) {
            return null;
        }
        StockItemDTO response = modelMapper.map(stockItem, StockItemDTO.class);
        response.setName(response.getName().strip());
        return response;
    }

    public BrokerCodeDTO mapFromBrokerCodeEntity(BrokerCode brokerCode) {
        if (brokerCode == null) {
            return null;
        }
        BrokerCodeDTO response = modelMapper.map(brokerCode, BrokerCodeDTO.class);
        response.setName(response.getName().strip());
        if (response.getCode() != null) {
            response.setCode(response.getCode().strip());
        }
        return response;
    }

    /**
     * Saves JSON data to a file in the classpath resource under /data asynchronously.
     *
     * @param data The JSON data to save.
     */
    @Async
    protected void saveToFile(JsonNode data) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            // Save to classpath resource under /data
            File file = new File(Objects.requireNonNull(getClass().getClassLoader().getResource("data")).getFile(), "purchase-ledger.json");
            mapper.writeValue(file, data);
        } catch (IOException | NullPointerException e) {
            log.info("Failed to save ledger data to file: {}", e.getMessage());
        }
    }

    /**
     * Reads JSON data from a file in the classpath resource under /data.
     *
     * @return The JSON data as a JsonNode, or null if an error occurs.
     */
    protected JsonNode readFromFile() {
        try {
            ObjectMapper mapper = new ObjectMapper();
            // Read from classpath resource under /data
            File file = new File(Objects.requireNonNull(getClass().getClassLoader().getResource("data")).getFile(), "purchase-ledger.json");
            return mapper.readTree(file);
        } catch (IOException | NullPointerException e) {
            log.error("Failed to read ledger data from file: {}", e.getMessage());
            return null;
        }
    }

    protected ReceiptInformationDTO mapFromReceiptInformationEntity(ReceiptInformation receiptInformation) {
        return modelMapper.map(receiptInformation, ReceiptInformationDTO.class);
    }

    /**
     * Map entity to DTO.
     */
    protected RealizationDTO mapToDTO(Realization entity) {
        if (entity == null) {
            return null;
        }
        return modelMapper.map(entity, RealizationDTO.class);
    }

    /**
     * mapToDTO - Maps an OutsourceMainProduct entity to a OutsourceMainProductDTO.
     *
     * @param entity The OutsourceMainProduct entity to be mapped.
     * @return The mapped OutsourceMainProductDTO.
     */
    protected OutsourceMainProductDTO mapToDTO(OutsourceMainProduct entity) {
        OutsourceMainProductDTO dto = modelMapper.map(entity, OutsourceMainProductDTO.class);
        dto.setBagWeight(BigDecimal.valueOf(entity.getBagWeight()));
        if (entity.getProduct() != null) {
            ProductDTO productDTO = modelMapper.map(entity.getProduct(), ProductDTO.class);
            dto.setProduct(productDTO);
            dto.setProductSKU(entity.getProduct().getProductName() + " " + entity.getBagWeight() + " KG");
            dto.setProductSKUHindi(entity.getProduct().getProductNameHindi() + " " + entity.getBagWeight() + " KG");
        }
        return dto;
    }

    /**
     * mapToDTO - Maps a Repackaging entity to a RepackagingDTO.
     *
     * @param entity The Repackaging entity to be mapped
     * @return The mapped RepackagingDTO
     */
    protected RepackagingDTO mapToDTO(Repackaging entity) {
        RepackagingDTO dto = modelMapper.map(entity, RepackagingDTO.class);
        dto.setMainProductQuantity(Objects.requireNonNullElse(entity.getMainProductQuantity(), entity.getQuantity()));
        dto.setRepackagedQuantity(Objects.requireNonNullElse(entity.getRepackagedQuantity(), entity.getQuantity()));
        dto.setInventoryAdjustment(Objects.requireNonNullElse(entity.getInventoryAdjustment(), BigDecimal.ZERO));
        dto.setQuantity(Objects.requireNonNullElse(dto.getRepackagedQuantity(), entity.getQuantity()));
        // Prefer explicit eventTime; fall back to createdAt for legacy rows.
        dto.setEventTime(Objects.requireNonNullElse(entity.getEventTime(), entity.getCreatedAt()));

        if (entity.getOutsourceMainProduct() != null) {
            OutsourceMainProductDTO outsourceProductDTO = modelMapper.map(entity.getOutsourceMainProduct(), OutsourceMainProductDTO.class);
            dto.setOutsourceMainProduct(outsourceProductDTO);

            if (entity.getOutsourceMainProduct().getProduct() != null) {
                dto.setOutsourceProductName(
                        entity.getOutsourceMainProduct().getProduct().getProductName() + " " +
                                entity.getOutsourceMainProduct().getBagWeight() + " KG"
                );
            }
        }

        if (entity.getFromProductBagMapping() != null) {
            ProductBagMappingDTO fromProductDTO = modelMapper.map(entity.getFromProductBagMapping(), ProductBagMappingDTO.class);
            dto.setFromProductBagMapping(fromProductDTO);

            if (entity.getFromProductBagMapping().getProduct() != null) {
                dto.setOutsourceProductName(
                        entity.getFromProductBagMapping().getProduct().getProductName() + " " +
                                entity.getFromProductBagMapping().getBagWeight() + " KG"
                );
            }
        }

        if (entity.getToProductBagMapping() != null) {
            ProductBagMappingDTO toProductDTO = modelMapper.map(entity.getToProductBagMapping(), ProductBagMappingDTO.class);
            dto.setToProductBagMapping(toProductDTO);

            if (entity.getToProductBagMapping().getProduct() != null) {
                dto.setRepackedProductName(
                        entity.getToProductBagMapping().getProduct().getProductName() + " " +
                                entity.getToProductBagMapping().getBagWeight() + " KG"
                );
            }
        }

        return dto;
    }

    private QualityCheckReportDTO calculateAverageQualityCheckReport(QualityCheckReportDTO... reports) {
        if (reports == null) return null;

        List<QualityCheckReportDTO> validReports = Arrays.stream(reports)
                .filter(Objects::nonNull)
                .toList();

        if (validReports.isEmpty()) {
            return null;
        }

        BigDecimal totalMoisture = BigDecimal.ZERO;
        int moistureCount = 0;
        BigDecimal totalHectorLiter = BigDecimal.ZERO;
        int hectorLiterCount = 0;
        BigDecimal totalRefraction = BigDecimal.ZERO;
        int refractionCount = 0;
        BigDecimal totalGluten = BigDecimal.ZERO;
        int glutenCount = 0;
        BigDecimal totalSedimentationValue = BigDecimal.ZERO;
        int sedimentationValueCount = 0;

        for (QualityCheckReportDTO report : validReports) {
            if (StringUtils.hasLength(report.getMoisture())) {
                try {
                    String numeric = report.getMoisture().replaceAll("[^0-9.-]", "");
                    if (StringUtils.hasLength(numeric)) {
                        totalMoisture = totalMoisture.add(new BigDecimal(numeric));
                        moistureCount++;
                    }
                } catch (NumberFormatException e) {
                    // Ignore invalid number
                }
            }
            if (StringUtils.hasLength(report.getHectorLiter())) {
                try {
                    String numeric = report.getHectorLiter().replaceAll("[^0-9.-]", "");
                    if (StringUtils.hasLength(numeric)) {
                        totalHectorLiter = totalHectorLiter.add(new BigDecimal(numeric));
                        hectorLiterCount++;
                    }
                } catch (NumberFormatException e) {
                    // Ignore invalid number
                }
            }
            if (StringUtils.hasLength(report.getRefraction())) {
                try {
                    String numeric = report.getRefraction().replaceAll("[^0-9.-]", "");
                    if (StringUtils.hasLength(numeric)) {
                        totalRefraction = totalRefraction.add(new BigDecimal(numeric));
                        refractionCount++;
                    }
                } catch (NumberFormatException e) {
                    // Ignore invalid number
                }
            }
            if (StringUtils.hasLength(report.getGluten())) {
                try {
                    String numeric = report.getGluten().replaceAll("[^0-9.-]", "");
                    if (StringUtils.hasLength(numeric)) {
                        totalGluten = totalGluten.add(new BigDecimal(numeric));
                        glutenCount++;
                    }
                } catch (NumberFormatException e) {
                    // Ignore invalid number
                }
            }
            if (StringUtils.hasLength(report.getSedimentationValue())) {
                try {
                    String numeric = report.getSedimentationValue().replaceAll("[^0-9.-]", "");
                    if (StringUtils.hasLength(numeric)) {
                        totalSedimentationValue = totalSedimentationValue.add(new BigDecimal(numeric));
                        sedimentationValueCount++;
                    }
                } catch (NumberFormatException e) {
                    // Ignore invalid number
                }
            }
        }

        QualityCheckReportDTO avgReport = new QualityCheckReportDTO();
        if (moistureCount > 0) {
            avgReport.setMoisture(totalMoisture.divide(BigDecimal.valueOf(moistureCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (hectorLiterCount > 0) {
            avgReport.setHectorLiter(totalHectorLiter.divide(BigDecimal.valueOf(hectorLiterCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (refractionCount > 0) {
            avgReport.setRefraction(totalRefraction.divide(BigDecimal.valueOf(refractionCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (glutenCount > 0) {
            avgReport.setGluten(totalGluten.divide(BigDecimal.valueOf(glutenCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (sedimentationValueCount > 0) {
            avgReport.setSedimentationValue(totalSedimentationValue.divide(BigDecimal.valueOf(sedimentationValueCount), 2, RoundingMode.HALF_UP).toString());
        }

        return avgReport;
    }

}

