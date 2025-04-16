/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.dto.records.AdjustmentReport;
import com.upheadmanagment.millmitra.dto.records.SaudaSummery;
import com.upheadmanagment.millmitra.dto.records.SmallPackingRecord;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.*;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.StateInformationFromCache;
import lombok.SneakyThrows;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Lazy
@Component
public class BaseService {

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
    @Lazy
    protected SchedulerPropertiesRepo schedulerPropertiesRepo;
    @Autowired
    private SchedulerRepository schedulerRepository;
    @Autowired
    private InventoryStockReportRepo inventoryStockReportRepo;
    @Autowired
    private ObjectMapper objectMapper;

//    protected static List<QCAmount> getQcAmounts(UnloadingReport unloadingReport, WeightAndBagMarginPrice weightAndBagMarginPrice) {
//        List<QCAmount> suggestedAmount = new ArrayList<>();
//        if (unloadingReport.getDankiDamage() != null)
//            suggestedAmount.add(new QCAmount(
//                    "dankiDamage",
//                    true,
//                    weightAndBagMarginPrice.getDankiDamageMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getDankiDamage())),
//                    unloadingReport.getDankiDamageAcceptedAmount()));
//        else
//            suggestedAmount.add(new QCAmount(
//                    "dankiDamage",
//                    false,
//                    weightAndBagMarginPrice.getDankiDamageMarginPrice(),
//                    unloadingReport.getDankiDamageAcceptedAmount()));
//        if (unloadingReport.getReza() != null)
//            suggestedAmount.add(new QCAmount(
//                    "reza",
//                    true,
//                    weightAndBagMarginPrice.getRezaMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getReza())),
//                    unloadingReport.getRezaAcceptedAmount()));
//        else
//            suggestedAmount.add(new QCAmount(
//                    "reza",
//                    false,
//                    weightAndBagMarginPrice.getRezaMarginPrice(),
//                    unloadingReport.getRezaAcceptedAmount()));
//        if (unloadingReport.getMixedBags() != null)
//            suggestedAmount.add(new QCAmount(
//                    "mixedBags",
//                    true,
//                    weightAndBagMarginPrice.getMixedBagsMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getMixedBags())),
//                    unloadingReport.getMixedBagsAcceptedAmount()));
//        else
//            suggestedAmount.add(new QCAmount(
//                    "mixedBags",
//                    false,
//                    weightAndBagMarginPrice.getMixedBagsMarginPrice(),
//                    unloadingReport.getMixedBagsAcceptedAmount()));
//        if (unloadingReport.getPlasticBags() != null)
//            suggestedAmount.add(new QCAmount(
//                    "plasticBags",
//                    true,
//                    weightAndBagMarginPrice.getPlasticBagsMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getPlasticBags())),
//                    unloadingReport.getPlasticBagsAcceptedAmount()));
//        else
//            suggestedAmount.add(new QCAmount(
//                    "plasticBags",
//                    false,
//                    weightAndBagMarginPrice.getPlasticBagsMarginPrice(),
//                    unloadingReport.getPlasticBagsAcceptedAmount()));
//        if (unloadingReport.getWetBags() != null)
//            suggestedAmount.add(new QCAmount(
//                    "wetBags",
//                    true,
//                    weightAndBagMarginPrice.getWeightMarginPrice().multiply(BigDecimal.valueOf(unloadingReport.getWetBags())),
//                    unloadingReport.getWetBagsAcceptedAmount()));
//        else
//            suggestedAmount.add(new QCAmount(
//                    "wetBags",
//                    false,
//                    weightAndBagMarginPrice.getWetBagsMarginPrice(),
//                    unloadingReport.getWetBagsAcceptedAmount()));
//        return suggestedAmount;
//    }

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

    protected List<AdjustmentReport> mapFromAdjustmentReport(List<Adjustment> adjustmentList) {
        if (adjustmentList.isEmpty()) {
            return new ArrayList<>();
        }

        List<AdjustmentReport> adjustmentReports = new ArrayList<>();

        for (Adjustment adjustment : adjustmentList) {
            String productKey = adjustment.getProduct().getProduct().getProductName() + " " + adjustment.getProduct().getBagWeight();

            AdjustmentReport adjustmentReport = adjustmentReports.stream()
                    .filter(report -> report.productName().equals(productKey))
                    .findFirst()
                    .orElse(null);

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
            if (adjustmentReport.adjustmentDetails().isEmpty())
                removeInformation.add(adjustmentReport);
        }

        adjustmentReports.removeAll(removeInformation);

        return adjustmentReports;
    }

    public PartyDto mapFromPartyEntityForPurchase(Party party) {
        PartyDto response = modelMapper.map(party, PartyDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(party.getState())));
        SaudaSummery saudaReport = getSaudaReportForPurchase(party.getId(), false);
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        response.setTotalSauda((long) saudaReport.saudaCount());
        return response;
    }

    public BrokerDTO mapFromBrokerEntityForPurchase(Broker broker) {
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(broker.getState())));
        SaudaSummery saudaReport = getSaudaReportForPurchase(broker.getId(), true);
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        response.setTotalSauda((long) saudaReport.saudaCount());
        return response;
    }

    protected SaudaSummery getSaudaReportForPurchase(Long merchantId, boolean isBroker) {
        List<SaudaBook> saudaBooks;
        if (isBroker) {
            saudaBooks = Stream.concat(
                    saudaBookRepo.findAllByBrokerIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.CLOSED).stream(),
                    saudaBookRepo.findAllByBrokerIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.OPEN).stream()
            ).distinct().toList();
        } else {
            saudaBooks = Stream.concat(
                    saudaBookRepo.findAllByPartyIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.CLOSED).stream(),
                    saudaBookRepo.findAllByPartyIdAndStatusNotAndDeletedFalse(merchantId, SaudaStatus.OPEN).stream()
            ).distinct().toList();
        }
        BigDecimal totalAmount = saudaBooks.stream()
                .map(e -> Objects.requireNonNullElse(e.getPrice(), BigDecimal.ZERO).multiply(e.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SaudaSummery(saudaBooks.size(), totalAmount);
    }

    public SegmentationDTO mapFromSegmentEntityForPurchase(Segmentation segmentation) {
        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
        if (segmentationDTO.isPartyId()) {
            List<PartyDto> partyList = partyRepo.findAllByIdAndPurchaseSupplierTrue(segmentationDTO.getIds()).stream()
                    .map(party -> {
                        PartyDto partyDto = mapFromPartyEntityForPurchase(party);
                        List<BrokerDTO> brokers = brokerRepo.findAllByIdAndPurchaseSupplierTrue(party.getBrokerIds()).stream()
                                .map(this::mapFromBrokerEntityForPurchase).toList();
                        partyDto.setBrokers(brokers);
                        return partyDto;
                    }).toList();
            segmentationDTO.setParty(partyList);
        } else if (segmentationDTO.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllByIdAndPurchaseSupplierTrue(segmentationDTO.getIds()).stream()
                    .map(this::mapFromBrokerEntityForPurchase).toList();
            segmentationDTO.setBroker(brokerList);
        }
        return segmentationDTO;
    }

    public InwardWeightDTO mapToInwardEntity(InwardWeight inwardWeight) {
        Shipment shipment = inwardWeight.getShipmentId() != null
                ? shipmentRepo.findById(inwardWeight.getShipmentId()).orElse(Shipment.builder().weight(BigDecimal.ZERO).build())
                : Shipment.builder().weight(BigDecimal.ZERO).build();
        WeightAndBagMarginPrice weightAndBagMarginPrice = weightAndBagMarginPriceRepo.findAll().stream().findFirst()
                .orElse(WeightAndBagMarginPrice.builder().weightMarginPrice(BigDecimal.ZERO).bagMarginPrice(BigDecimal.ZERO).build());
        InwardWeightDTO response = modelMapper.map(inwardWeight, InwardWeightDTO.class);

        if (shipment.getWeight() == null || inwardWeight.getNetWeight() == null) {
            response.setIsClaimed(false);
            response.setWeightDifference(null);
        } else {
            if (shipment.getWeight().compareTo(inwardWeight.getNetWeight()) > 0) {
                response.setIsClaimed(true);
                response.setWeightDifference(shipment.getWeight().subtract(inwardWeight.getNetWeight()));
                response.setSuggestedAmount(response.getWeightDifference().multiply(weightAndBagMarginPrice.getWeightMarginPrice()));
            } else {
                response.setIsClaimed(false);
                response.setWeightDifference(BigDecimal.ZERO);
            }
        }
        return response;
    }

    public DispatchDeliveryDTO mapFromDispatchDeliveryEntity(DispatchDelivery dispatchDelivery) {
        List<DeliveryLog> deliveryLog = deliveryLogRepo.findAllByDispatchDeliveryId(dispatchDelivery.getId());
        List<DispatchProductsRecord> dispatchProductsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdIn(
                deliveryLog.stream().map(DeliveryLog::getId).toList()
        );

        DispatchDeliveryDTO dto = modelMapper.map(dispatchDelivery, DispatchDeliveryDTO.class);
        dto.setDeliveryLog(
                deliveryLog.stream()
                        .map(log -> {
                            DeliveryLogDTO logDTO = modelMapper.map(log, DeliveryLogDTO.class);
                            logDTO.setDispatchProducts(
                                    dispatchProductsRecords.stream()
                                            .filter(record -> record.getDeliveryLogId().equals(log.getId()))
                                            .map(
                                                    record -> {
                                                        Optional<ProductBagMapping> productBagMapping = productBagMappingRepo.findById(record.getProductId());
                                                        return DispatchProductsRecordDTO.builder()
                                                                .productId(record.getProductId())
                                                                .productName(productBagMapping.isPresent() ?
                                                                        this.mapFromProductBagMapping(productBagMapping.get()).getProductSKU()
                                                                        : "--")
                                                                .quantity(record.getQuantity())
                                                                .build();
                                                    }
                                            )
                                            .toList()
                            );
                            return logDTO;
                        })
                        .toList()
        );
        if (Objects.nonNull(dispatchDelivery.getProductSaudaResponseId())) {
            ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDelivery.getProductSaudaResponseId()).orElse(null);
            dto.setProductSaudaResponseDTO(
                    this.mapFromProductSaudaResponseEntity(productSaudaResponse)
            );
        }
        dto.setBillWeight(dispatchDelivery.getBillWeight());
        dto.setKathaWeight(dispatchDelivery.getKathaWeight());
        return dto;
    }

    public ExMillPriceBookDTO mapFromExMillPriceEntity(ExMillPrice exMillPrice) {
        Mill mill = millRepo.findById(exMillPrice.getMillId()).orElse(null);
        ProductBagMapping productBagMapping = productBagMappingRepo.findById(exMillPrice.getProductBagMappingId()).orElse(null);
        ExMillPriceBookDTO exMillPriceBookDTO = modelMapper.map(exMillPrice, ExMillPriceBookDTO.class);
        exMillPriceBookDTO.setMill(this.mapFromMillEntity(mill));
        exMillPriceBookDTO.setProductBagMapping(this.mapFromProductBagMapping(productBagMapping));
        return exMillPriceBookDTO;
    }

    public InboundingDTO mapFromInboundDetailsEntity(InboundDetails inboundDetails) {
        if (Objects.isNull(inboundDetails))
            return null;
        AtomicReference<BigDecimal> asPerPartyWeight = new AtomicReference<>(BigDecimal.ZERO);
        AtomicReference<BigDecimal> shortage = new AtomicReference<>(BigDecimal.ZERO);
        AtomicBoolean display = new AtomicBoolean(true);
        InboundingDTO dto = modelMapper.map(inboundDetails, InboundingDTO.class);
        if (inboundDetails.getBrokerId() != null) {
            brokerRepo.findById(inboundDetails.getBrokerId()).map(this::mapFromBrokerEntityForPurchase).ifPresent(dto::setBroker);
        }
        if (inboundDetails.getPartyId() != null) {
            partyRepo.findById(inboundDetails.getPartyId()).map(this::mapFromPartyEntityForPurchase).ifPresent(dto::setParty);
        }
        if (inboundDetails.getBrokerId() == null && inboundDetails.getPartyId() == null) {
            display.set(false);
        }
        if (inboundDetails.getShipmentId() != null) {
            shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(shipment -> {
                asPerPartyWeight.set(Objects.requireNonNullElse(shipment.getWeight(), BigDecimal.ZERO));
                dto.setShipment(modelMapper.map(shipment, ShipmentDTO.class));
            });
        } else {
            display.set(false);
        }
        if (inboundDetails.getSaudaId() != null) {
            saudaBookRepo.findById(inboundDetails.getSaudaId()).map(this::mapToSaudaEntity).ifPresent(dto::setSauda);
        } else {
            display.set(false);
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
        if (inboundDetails.getInwardWeightId() != null) {
            Optional<InwardWeight> weightOptional = inwardWeightRepo.findById(inboundDetails.getInwardWeightId());
            if (weightOptional.isEmpty()) {
                display.set(false);
            } else {
                weightOptional.ifPresent(inwardWeight -> {
                    shortage.set(Objects.requireNonNullElse(inwardWeight.getDriverClaimAmount(), BigDecimal.ZERO));
                    if (inwardWeight.getNetWeight() == null) {
                        display.set(false);
                    }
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
        dto.setPaymentDisplay(display.get());
        if (inboundDetails.getTotalClaimCount() > 0) {
            dto.setClaimTriggered(true);
        }

        dto.setBroker(dto.getSauda().getBroker());
        dto.setParty(dto.getSauda().getParty());
        dto.setFinalGrossWeight(Objects.isNull(inboundDetails.getFinalWeight()) ? null : inboundDetails.getFinalWeight().compareTo(asPerPartyWeight.get()) > 0 ? asPerPartyWeight.get() : inboundDetails.getFinalWeight()); // If final weight is less than as per party weight, than show final weight
        dto.setLess(Objects.isNull(inboundDetails.getLess()) ? Objects.isNull(dto.getFinalGrossWeight()) ? null : dto.getFinalGrossWeight().multiply(BigDecimal.valueOf(1.33)).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN) : inboundDetails.getLess());
        dto.setShortage(shortage.get());
        return dto;
    }

    public InventoryRequestDTO mapFromInventoryRequest(InventoryRequest inventoryRequest) {
        InventoryRequestDTO inventoryRequestDTO = modelMapper.map(inventoryRequest, InventoryRequestDTO.class);
        inventoryRequestDTO.setInventory(this.mapFromInventoryEntity(inventoryRequest.getInventory()));
        List<InventoryLog> logList = inventoryLogRepo.findAllByInventoryRequest(inventoryRequest);
        BigDecimal deliveredQuantity = logList.stream().map(InventoryLog::getDeliveredQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        inventoryRequestDTO.setPartialDeliveryQuantity(deliveredQuantity);
        return inventoryRequestDTO;
    }

    public InventoryRequestResponseDTO mapInInventoryGroupRequest(List<InventoryRequest> inventoryRequests,
                                                                  String requisitionID,
                                                                  InventoryEnums.StockType type,
                                                                  InventoryEnums.ApprovalStatus status) {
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

    @SneakyThrows
    public InventoryDTO mapFromInventoryEntity(Inventory inventory) {
        if (inventory == null) {
            return null;
        }
        String millsJson;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(millRepo.findAllMillIds(), List.of()));
        } else {
            millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        }
        InventoryStockReport lastInventoryStock = inventoryStockReportRepo.findLastInventoryStock(inventory.getId(), millsJson).orElse(InventoryStockReport.builder().build());
        InventoryDTO response = modelMapper.map(inventory, InventoryDTO.class);
        BigDecimal closingStock = Objects.requireNonNullElse(lastInventoryStock.getOpeningStock(), BigDecimal.ZERO).add(Objects.requireNonNullElse(lastInventoryStock.getReceivedStock(), BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(lastInventoryStock.getIssuedStock(), BigDecimal.ZERO)).subtract(Objects.requireNonNullElse(lastInventoryStock.getPaltiStock(), BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(lastInventoryStock.getUnusedStock(), BigDecimal.ZERO)).add(Objects.requireNonNullElse(lastInventoryStock.getExcessStock(), BigDecimal.ZERO));

        response.setStockQuantity(closingStock);
        if (Objects.isNull(response.getMake()))
            response.setMake(new ArrayList<>());
        return response;
    }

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

    public ProductionLineDTO mapFromProductionLineEntity(ProductionLine productionLine) {
        if (productionLine == null) return null;
        Mill mill = millRepo.findById(productionLine.getMillId()).orElse(null);
        ProductionLineDTO productionLineDTO = modelMapper.map(productionLine, ProductionLineDTO.class);
        productionLineDTO.setProductionLineName(LanguageDetect.getFieldValue(productionLine, "productionLineName"));
        productionLineDTO.setMill(this.mapFromMillEntity(mill));
        return productionLineDTO;
    }

    public ProductBhaavBookDTO mapFromProductBookEntity(ProductBhaavBook productBhaavBook) {
        ProductBhaavBookDTO productBhaavBookDTO = modelMapper.map(productBhaavBook, ProductBhaavBookDTO.class);
        productBhaavBookDTO.setProducts(productBagMappingRepo.findAllById(productBhaavBook.getProductIds()).stream().map(this::mapFromProductBagMapping).toList());
        productBhaavBookDTO.setMill(millRepo.findAllById(productBhaavBook.getMillIds()).stream().map(this::mapFromMillEntity).toList());
        return productBhaavBookDTO;
    }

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
//            freightPriceList = freightRepo.findAllByDeletedFalse().stream().map(
//                    e -> Map.entry(e.getRegionId(), e.getAmountPerQuintal())).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
//
            freightPriceList = freightRepo.findAllByMillIdInAndDeletedFalse(millIds).stream()
                    .collect(Collectors.groupingBy(
                            Freight::getRegionId,
                            Collectors.collectingAndThen(
                                    Collectors.mapping(
                                            Freight::getAmountPerQuintal,
                                            Collectors.toList()
                                    ),
                                    list -> list.size() == 1
                                            ? list.get(0)
                                            : list.stream()
                                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                                            .divide(list.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(list.size()), 3, RoundingMode.DOWN)
                            )
                    ));
            additionalExpensesList = additionalExpensesRepo.findAllByMillIdInAndDeletedFalse(millIds).stream().map(
                    e -> Map.entry(e.getId(), e.getPricePerQuintal())).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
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
            response.setPriceForFOR(getFORPrice(
                    productSaudaResponse.getRegionId(),
                    productSaudaResponse.getProductId(),
                    productSaudaResponse.getSupplierRequestPrice(),
                    freightPriceList,
                    additionalExpensesList,
                    false,
                    millIds));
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

        response.setPurchaseOrderInformation(purchaseOrderInformationRepo.findByProductSaudaResponseId(productSaudaResponse.getId()).map(this::mapFromDirectDispatchEntity).orElse(null));
        return response;
    }

    public PurchaseOrderInformationDTO mapFromDirectDispatchEntity(PurchaseOrderInformation purchaseOrderInformation) {
        List<ProductBagMappingDTO> products = new ArrayList<>();
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(purchaseOrderInformation.getProductSaudaResponseId()).orElse(ProductSaudaResponse.builder().build());
        PurchaseOrderInformationDTO response = modelMapper.map(purchaseOrderInformation, PurchaseOrderInformationDTO.class);
        // If the total amount isn't present then calculate total amount
        if (purchaseOrderInformation.getTotalAmount() == null)
            if (purchaseOrderInformation.getBillingAmount() == null) {
                response.setTotalAmount(BigDecimal.ZERO);
            } else {
                BigDecimal price = getTotalPrice(purchaseOrderInformation, response);
                response.setTotalAmount(price);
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
        directSaudaProductRepo.findByPurchaseOrderInformationId(purchaseOrderInformation).forEach(
                directSaudaProduct -> {
                    ProductBagMappingDTO product = productBagMappingRepo.findById(directSaudaProduct.getProductId()).map(this::mapFromProductBagMapping).orElse(ProductBagMappingDTO.builder().build());
                    if (directSaudaProduct.getProductQuantityPerQuintal() != null) {
                        product.getProduct().setQuantityPerUnit(directSaudaProduct.getProductQuantityPerQuintal());
                    }
                    if (directSaudaProduct.getProductQuantityPerBag() != null) {
                        product.getProduct().setQuantityPerBag(directSaudaProduct.getProductQuantityPerBag());
                    }
                    product.getProduct().setFreightAmount(directSaudaProduct.getFreightAmount());
                    product.getProduct().setAdditionalAmount(directSaudaProduct.getAdditionalAmount());
                    product.getProduct().setUnitPricePerQuintal(directSaudaProduct.getUnitPricePerQuintal());
                    product.getProduct().setType(directSaudaProduct.getType());
                    products.add(product);
                }
        );
//        if (productSaudaResponse.getProductBhaavBookId() != null) {}
        response.setSwapSauda(purchaseOrderInformation.isSwapSauda());
        response.setSaudaId(productSaudaResponse.getProductSaudaId());
        response.setProduct(products);
        response.setSaudaTerm(getProductSaudaTerm(purchaseOrderInformation.getProductSaudaResponseId()));
        return response;
    }

    public ProductSaudaTermDTO getProductSaudaTerm(Long productSaudaResponseId) {
        return mapFromProductSaudaTermEntity(productSaudaTermRepo.findByProductSaudaResponseIdAndDeletedFalse(productSaudaResponseId).orElse(null));
    }

    public BigDecimal getFORPrice(Long regionId,
                                  Long productId,
                                  BigDecimal exMillPrice,
                                  Map<Long, BigDecimal> freightPriceRecord,
                                  Map<Long, BigDecimal> additionalExpensesRecord,
                                  boolean isBag, List<Long> millIds) {
//        FOR = EX_MILL + Freight Amount + Additional Expenses
        List<Freight> freightList = freightRepo.findByRegionIdAndMillIdInAndDeletedFalse(regionId, millIds); // In case if there are more than one then pass average value
        Freight freight = Freight.builder()
                .amountPerBag(freightList.stream().map(Freight::getAmountPerBag).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(freightList.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(freightList.size()), 3, RoundingMode.DOWN))
                .amountPerQuintal(freightList.stream().map(Freight::getAmountPerQuintal).reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(freightList.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(freightList.size()), 3, RoundingMode.DOWN))
                .build();
        BigDecimal freightAmount = freightPriceRecord != null ? freightPriceRecord.getOrDefault(regionId, isBag ? freight.getAmountPerBag() : freight.getAmountPerQuintal()) : isBag ? freight.getAmountPerBag() : freight.getAmountPerQuintal();
        BigDecimal additionalExpensesAmount = additionalExpensesRepo.findByProductIdAndRegionIdAndMillIdInAndDeletedFalse(productId, regionId, millIds).stream()
                .map(additionalExpenses -> additionalExpensesRecord != null ? additionalExpensesRecord.getOrDefault(additionalExpenses.getId(), isBag ? additionalExpenses.getPricePerBag() : additionalExpenses.getPricePerQuintal()) : isBag ? additionalExpenses.getPricePerBag() : additionalExpenses.getPricePerQuintal())
                .collect(Collectors.collectingAndThen(
                        Collectors.toList(),
                        list -> list.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                                .divide(list.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(list.size()), 3, RoundingMode.DOWN)));

        return Objects.requireNonNullElse(exMillPrice, BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(freightAmount, BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(additionalExpensesAmount, BigDecimal.ZERO));
    }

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

    protected BigDecimal applyDiscountAndGST(BigDecimal totalPrice, BigDecimal discount, BigDecimal GST) {
        BigDecimal discountAmount = totalPrice.multiply(discount.divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        BigDecimal GSTAmount = totalPrice.multiply(GST.divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        return totalPrice.subtract(discountAmount).add(GSTAmount);
    }

    protected BigDecimal getSafeValue(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    public ProductSaudaTermDTO mapFromProductSaudaTermEntity(ProductSaudaTerm productSaudaTerm) {
        if (productSaudaTerm == null) {
            return null;
        }
        return modelMapper.map(productSaudaTerm, ProductSaudaTermDTO.class);
    }

    public ProductDTO mapFromProductEntity(Products products) {
        if (products == null) {
            return null;
        }
        ProductDTO response = modelMapper.map(products, ProductDTO.class);
        response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
        response.setBagWeightList(productBagMappingRepo.findAllByProductAndDeletedFalse(products).stream().map(ProductBagMapping::getBagWeight).toList());
        return response;
    }

    public ProductBagMappingDTO mapFromProductBagMapping(ProductBagMapping productBagMapping) {
        ProductBagMappingDTO productBagMappingDTO = modelMapper.map(productBagMapping, ProductBagMappingDTO.class);
        productBagMappingDTO.setProduct(this.mapFromProductEntity(productBagMapping.getProduct()));
        productBagMappingDTO.setProductSKU(productBagMappingDTO.getProduct().getProductName() + " " + BigDecimalFormat.format(BigDecimal.valueOf(productBagMapping.getBagWeight())) + " " + massagesUtil.languageProcess("global.weight.name", null));
        productBagMappingDTO.getProduct().setProductSku(productBagMappingDTO.getProductSKU());
        ExMillPrice exMillPrice = collectExMillPrice(productBagMapping.getId());
        productBagMappingDTO.getProduct().setUnitPricePerQuintal(exMillPrice.getUnitPricePerQuintal());
        productBagMappingDTO.getProduct().setUnitPricePerBag(exMillPrice.getUnitPricePerBag());
        return productBagMappingDTO;
    }

    public List<ProductDTO> mapProductEntityExplicitly(Products products, List<Long> mills) {
        if (products == null) {
            return List.of();
        }
        return productBagMappingRepo.findAllByProductAndDeletedFalse(products).stream().map(productBagMapping -> {
            ProductDTO response = modelMapper.map(products, ProductDTO.class);
            response.setId(productBagMapping.getId());
            response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
            response.setProductSku(
                    response.getProductName() + " " +
                            BigDecimalFormat.format(BigDecimal.valueOf(productBagMapping.getBagWeight())) + " " +
                            massagesUtil.languageProcess("global.weight.name", null)
            );
            List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(productBagMapping.getId(), mills);
            response.setUnitPricePerQuintal(exMillPrices.stream()
                    .map(ExMillPrice::getUnitPricePerQuintal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), RoundingMode.HALF_UP));
            response.setUnitPricePerBag(exMillPrices.stream()
                    .map(ExMillPrice::getUnitPricePerBag)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), RoundingMode.HALF_UP));

            return response;
        }).toList();
    }

    protected ExMillPrice collectExMillPrice(Long productId) {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(productId, userAuthProvider.getUserDetails().getMills());
        return ExMillPrice.builder()
                .unitPricePerQuintal(exMillPrices.stream().map(ExMillPrice::getUnitPricePerQuintal).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN))
                .unitPricePerBag(exMillPrices.stream().map(ExMillPrice::getUnitPricePerBag).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN))
                .build();
    }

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
        } else {
            if (inProcess) {
                response = QualityCheckReportDTO.builder()
                        .moisture(null)
                        .hectorLiter(null)
                        .refraction(null)
                        .claim(false)
                        .build();
                response.setId(-1L);
                response.setStatus(SaudaStatus.QC_STARTED.name());
            } else {
                response = QualityCheckReportDTO.builder()
                        .moisture(null)
                        .hectorLiter(null)
                        .refraction(null)
                        .claim(false)
                        .build();
                response.setId(-1L);
                response.setStatus("QC_NOT_STARTED");
            }
        }
        return response;
    }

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

    protected String collectLimit(String accessKey) {
        return qualityCheckMarginValuesRepo.findByAccessKey(accessKey)
                .map(entity -> {
                    String upperMargin = Objects.requireNonNullElse(String.valueOf(entity.getUpperMarginValue()), "");
                    String lowerMargin = Objects.requireNonNullElse(String.valueOf(entity.getLowerMarginValue()), "");
                    if (StringUtils.hasLength(upperMargin) && StringUtils.hasLength(lowerMargin)) {
                        return lowerMargin + " - " + upperMargin;
                    } else if (StringUtils.hasLength(upperMargin)) {
                        return "≤ " + upperMargin;  // Using Unicode ≤ symbol
                    } else if (StringUtils.hasLength(lowerMargin)) {
                        return "≥ " + lowerMargin;  // Using Unicode ≥ symbol
                    } else
                        return null;
                })
                .orElse(null);
    }

    public RegionDTO mapFromRegionEntity(Region region) {
        if (region == null) {
            return null;
        }
        RegionDTO response = modelMapper.map(region, RegionDTO.class);
        response.setRegionName(LanguageDetect.getFieldValue(response, "regionName"));
        return response;
    }

    public CustomerDto mapFromCustomerEntityForSales(Customer Customer) {
        CustomerDto response = modelMapper.map(Customer, CustomerDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(Customer.getState())));
        SaudaSummery saudaReport = getSaudaReportForSales(Customer.getId(), false);
        response.setTotalSauda((long) saudaReport.saudaCount());
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        return response;
    }

    public BrokerDTO mapFromBrokerEntityForSales(Broker broker) {
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(broker.getState())));
        SaudaSummery saudaReport = getSaudaReportForSales(broker.getId(), true);
        response.setTotalSauda((long) saudaReport.saudaCount());
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        return response;
    }

    public SegmentationDTO mapFromSegmentEntityForSales(Segmentation segmentation) {
        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
        if (segmentationDTO.isCustomerId()) {
            List<CustomerDto> CustomerList = customerRepo.findAllByIdAndSalesSupplierTrue(segmentationDTO.getIds()).stream()
                    .map(this::mapFromCustomerEntityForSales).toList();
            segmentationDTO.setCustomer(CustomerList);
        } else if (segmentationDTO.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllByIdAndSalesSupplierTrue(segmentationDTO.getIds()).stream()
                    .map(this::mapFromBrokerEntityForSales).toList();
            segmentationDTO.setBroker(brokerList);
        }
        return segmentationDTO;
    }

    public SaudaSummery getSaudaReportForSales(Long merchantId, boolean isBroker) {
        List<ProductSaudaResponse> saudaBooks;
        if (isBroker) {
            saudaBooks = Stream.concat(
                    productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.SCHEDULED).stream(),
                    productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.DISPATCHED).stream()
            ).distinct().toList();
        } else {
            saudaBooks = Stream.concat(
                    productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.SCHEDULED).stream(),
                    productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.DISPATCHED).stream()
            ).distinct().toList();
        }
        BigDecimal totalAmount = saudaBooks.stream()
                .map(e -> StringUtils.hasLength(e.getType()) && e.getType().equalsIgnoreCase("BAG") ?
                        Objects.requireNonNullElse(e.getSupplierRequestPrice(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(e.getQuantityPerBag(), BigDecimal.ZERO)) :
                        Objects.requireNonNullElse(e.getSupplierRequestPrice(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(e.getQuantityPerQuintal(), BigDecimal.ZERO)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SaudaSummery(saudaBooks.size(), totalAmount);
    }

    public SaudaBookDTO mapToSaudaEntity(SaudaBook saudaBook) {
        SaudaBookDTO dto = modelMapper.map(saudaBook, SaudaBookDTO.class);
        if (saudaBook.getValidateBy() != null)
            dto.setValidateUser(this.mapFromUserEntity(userRepo.findById(saudaBook.getValidateBy()).orElse(User.builder().build())));
        if (saudaBook.getBrokerId() != null) {
            dto.setBroker(this.mapFromBrokerEntityForPurchase(brokerRepo.findById(saudaBook.getBrokerId()).orElse(Broker.builder().build())));
        } else if (saudaBook.getPartyId() != null) {
            dto.setParty(this.mapFromPartyEntityForPurchase(partyRepo.findById(saudaBook.getPartyId()).orElse(Party.builder().build())));
        }
        if (saudaBook.getBhaavId() != null)
            dto.setBhaav(this.mapToBhaavEntity(bhaavBookRepo.findById(saudaBook.getBhaavId()).orElse(BhaavBook.builder().build())));
        if (saudaBook.getState() != null)
            dto.setState(this.mapFromStateEntity(stateRepo.findById(saudaBook.getState()).orElseGet(() -> State.builder().build())));
        return dto;
    }

    public BhaavBookDTO mapToBhaavEntity(BhaavBook bhaavBook) {
        if (bhaavBook == null)
            return null;
        BhaavBookDTO bhaavBookDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        bhaavBookDTO.setStateName(this.mapFromStateEntity(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build())));
        bhaavBookDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(this::mapFromMillEntity).toList());
        return bhaavBookDTO;
    }

    public BhaavResponseDTO mapToBhaavResponse(BhaavResponse bhaavResponse) {
        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);

        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            dto.setBroker(this.mapFromBrokerEntityForPurchase(brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build())));
        } else if (bhaavResponse.getPartyId() != null) {
            dto.setParty(this.mapFromPartyEntityForPurchase(partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build())));
        }
        dto.setStateName(this.mapFromStateEntity(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build())));
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            dto.setSaudaId(saudaBookRepo.findByBhaavResponseId(bhaavResponse.getId()).orElse(SaudaBook.builder().build()).getSaudaId());
        }
        dto.setDeliveryDate(bhaavResponse.getExpectedDeliveryDate());
        return dto;
    }

    public ShipmentDTO mapFromShipmentEntity(Shipment shipment) {

        return modelMapper.map(shipment, ShipmentDTO.class);
    }

    public ShootingDTO mapFromShootingReport(Shooting shooting) {
        List<ProductionLine> productionLines = productionLineRepo.findAll();
        ShootingDTO shootingResponse = modelMapper.map(shooting, ShootingDTO.class);

        List<MillUnitConsumtionDTO> millDetailsDTO = shooting.getMillBagsQuantity().entrySet().stream()
                .map(e -> {
                    MillUnitConsumtionDTO millUnitConsumtionDTO = new MillUnitConsumtionDTO();
                    ProductionLine productionLine = productionLines.stream().filter(m -> m.getId().equals(e.getKey())).findFirst().orElse(null);
                    millUnitConsumtionDTO.setProductionLine(this.mapFromProductionLineEntity(productionLine));
                    millUnitConsumtionDTO.setMillBagsQuantity(e.getValue());
                    millUnitConsumtionDTO.setMillId(e.getKey());
                    return millUnitConsumtionDTO;
                })
                .toList();

        List<BagDetailsDTO> bagDetails = shooting.getBagDetails().entrySet().stream()
                .map(e -> {
                    BagDetailsDTO bagDetailsDTO = new BagDetailsDTO();
                    bagDetailsDTO.setBagSize(e.getKey());
                    bagDetailsDTO.setBagCount(e.getValue());
                    return bagDetailsDTO;
                })
                .toList();

        shootingResponse.setMillDetails(millDetailsDTO);
        shootingResponse.setBagDetails(bagDetails);

        return shootingResponse;
    }

    public SmallPackingRecord mapFromSmallPackingEntity(SmallPacking smallPacking) {
        ProductBagMappingDTO productBagMappingDTO = this.mapFromProductBagMapping(smallPacking.getProduct());
        return new SmallPackingRecord(
                productBagMappingDTO.getId(),
                productBagMappingDTO,
                smallPacking.getProduct().getBagWeight(),
                smallPacking.getOpening(),
                Objects.requireNonNullElse(smallPacking.getOpening(), BigDecimal.ZERO)
                        .add(Objects.requireNonNullElse(smallPacking.getProduction(), BigDecimal.ZERO))
                        .subtract(Objects.requireNonNullElse(smallPacking.getDelivery(), BigDecimal.ZERO)),
                smallPacking.getProduction(),
                smallPacking.getDelivery()
        );
    }

    public StateDTO mapFromStateEntity(State state) {
        StateDTO response = modelMapper.map(state, StateDTO.class);
        response.setStateName(LanguageDetect.getFieldValue(response, "stateName"));
        return response;
    }

    public TransportRequestDTO mapFromTransportRequestEntity(TransportRequest transportRequest) {
        if (transportRequest == null) {
            return null;
        }
        Mill mill;
        if (transportRequest.getMillId() != null) {
            mill = millRepo.findById(transportRequest.getMillId()).orElse(
                    null
            );
        } else {
            mill = null;
        }

        Region region;
        if (transportRequest.getRegionId() != null) {
            region = regionRepo.findById(transportRequest.getRegionId()).orElse(
                    null
            );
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

    public SegmentationDTO mapFromSegmentEntityForTransport(Segmentation segmentation) {
        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
        if (segmentation.isTransporterId()) {
            List<TransporterDTO> transporterDTOS = transporterRepo.findAllById(segmentationDTO.getIds()).stream()
                    .map(this::mapFromTransportEntity).toList();
            segmentationDTO.setTransporter(transporterDTOS);
        }
        return segmentationDTO;
    }

    public TransporterDTO mapFromTransportEntity(Transporter transporter) {
        if (transporter == null) return null;
        TransporterDTO response = modelMapper.map(transporter, TransporterDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setRegion(this.mapFromRegionEntity(regionRepo.findById(transporter.getRegionId()).orElse(null)));
        response.setTotalSauda(transportSaudaRepo.countByTransporterId(transporter.getId()));
        response.setTotalPrice(
                transportSaudaRepo.findByTransportRequestIdAndDeletedFalse(transporter.getId())
                        .stream()
                        .map(TransporterSauda::getBalance)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
        );
        return response;
    }

    public UnloadingReportDTO mapToUnloadingReportEntity(UnloadingReport unloadingReport) {
        Shipment shipment = unloadingReport.getShipmentId() != null
                ? shipmentRepo.findById(unloadingReport.getShipmentId()).orElse(Shipment.builder().bags(0).build())
                : Shipment.builder().bags(0).build();
        WeightAndBagMarginPrice weightAndBagMarginPrice = weightAndBagMarginPriceRepo.findAll().stream().findFirst()
                .orElse(WeightAndBagMarginPrice.builder()
                        .dankiDamageMarginPrice(BigDecimal.ZERO)
                        .rezaMarginPrice(BigDecimal.ZERO)
                        .mixedBagsMarginPrice(BigDecimal.ZERO)
                        .plasticBagsMarginPrice(BigDecimal.ZERO)
                        .build());

//        List<QCAmount> suggestedAmount = getQcAmounts(unloadingReport, weightAndBagMarginPrice);

        UnloadingReportDTO response = modelMapper.map(unloadingReport, UnloadingReportDTO.class);
//        response.setSuggestedAmounts(suggestedAmount);
        if (Objects.requireNonNullElse(unloadingReport.getReza(), 0L) > 0L ||
                Objects.requireNonNullElse(unloadingReport.getMixedBags(), 0L) > 0L ||
                Objects.requireNonNullElse(unloadingReport.getPlasticBags(), 0L) > 0L ||
                Objects.requireNonNullElse(unloadingReport.getDankiDamage(), 0L) > 0L) {
            response.setIsClaimed(true);
        }
        return response;
    }

    public UserDTO mapFromUserEntity(User user) {
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
        userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList()).stream().map(
                this::mapFromMillEntity
        ).toList());
        userDTO.setRole(collectRoleBase(user));
        return userDTO;
    }

    protected InventoryStockReportDTO mapFromInventoryStockReportEntity(InventoryStockReport inventoryStockReport) {
        InventoryStockReportDTO inventoryStockReportDTO = modelMapper.map(inventoryStockReport, InventoryStockReportDTO.class);
        inventoryStockReportDTO.setInventory(modelMapper.map(inventoryStockReport.getInventory(), InventoryDTO.class));
        inventoryStockReportDTO.setMillIds(inventoryStockReport.getMillIds());
        return inventoryStockReportDTO;
    }

    protected ConsumptionReport mapFromInventoryStockReportEntityToConsumptionReport(InventoryStockReport inventoryStockReport) {
        ConsumptionReport inventoryStockReportDTO = modelMapper.map(inventoryStockReport, ConsumptionReport.class);
        inventoryStockReportDTO.setInventory(modelMapper.map(inventoryStockReport.getInventory(), InventoryDTO.class));
        inventoryStockReportDTO.setMillIds(inventoryStockReport.getMillIds());
        return inventoryStockReportDTO;
    }

    public List<String> collectRoleBase(User user) {
        return userRolesRepo.findAllByUserId(user.getId()).stream().map(
                userRoles -> roleRepo.findById(userRoles.getRoleId()).map(
                        role -> role.getRoleName().name()
                ).orElse(null)
        ).toList();
    }

    public SchedulerPropertiesDTO mapFromSchedulerPropertiesEntity(SchedulerProperties schedulerProperties) {
        if (schedulerProperties == null) {
            return null;
        }
        return modelMapper.map(schedulerProperties, SchedulerPropertiesDTO.class);
    }

    protected Long collectFromRequirementId(String requirementId) {
        return Long.parseLong(
                requirementId.substring(9).replaceAll("\\s*", ""));
    }

    protected String generateRequirementId(Long id, LocalDateTime createDateTime) {
        String idString = String.valueOf(id);
        String dateString = createDateTime.format(DateTimeFormatter.ofPattern("yyMMdd"));
        return "REQ" + dateString + idString;
    }

}
