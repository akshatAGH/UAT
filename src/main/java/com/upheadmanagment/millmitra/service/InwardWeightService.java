/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.InwardWeightDTO;
import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.enums.SaudaTermEnums;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InwardWeightService extends BaseService {

    @Autowired
    InwardWeightRepo inwardWeightRepo;
    @Autowired
    ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private WheatStockRepo wheatStockRepo;
    @Autowired
    private WheatStockService wheatStockService;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private QualityCheckService qualityCheckService;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private UnloadingReportRepo unloadingReportRepo;
    @Autowired
    private UnloadingReportService unloadingReportService;
    @Autowired
    private SaudaTermRepo saudaTermRepo;

    // Create ShipmentWeight ---------------------------------------
    public InwardWeightDTO createShipmentWeight(InwardWeightDTO inwardWeightDTO) throws InvalidArgumentException, AppException {
        InwardWeight inwardWeight = modelMapper.map(inwardWeightDTO, InwardWeight.class);

        // Check if a shipment with the same shipment ID and type already exists
        if (inwardWeightRepo.existsByShipmentId(inwardWeight.getShipmentId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ShipmentWeightService.createShipmentWeight.InvalidArgumentException.message", new Object[]{inwardWeight.getShipmentId()}));
        }
        try {
            InwardWeight savedInwardWeight = inwardWeightRepo.save(inwardWeight);
            return modelMapper.map(savedInwardWeight, InwardWeightDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("ShipmentWeightService.createShipmentWeight.AppException.message", null));
        }
    }

    // Get All ShipmentWeights ---------------------------------------
    public List<InwardWeightDTO> getAllShipmentWeights() {
        List<InwardWeight> inwardWeights = inwardWeightRepo.findAllByDeletedFalse();
        return inwardWeights.stream()
                .map(inwardWeight -> modelMapper.map(inwardWeight, InwardWeightDTO.class))
                .collect(Collectors.toList());
    }

    // Update ShipmentWeight ---------------------------------------
    public InwardWeightDTO updateShipmentWeight(InwardWeightDTO inwardWeightDTO) throws EntityNotFoundException {
        InwardWeight existingInwardWeight = inwardWeightRepo.findById(inwardWeightDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{inwardWeightDTO.getId()})));

        // Update fields
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getShipmentId(), existingInwardWeight::setShipmentId);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getSaudaId(), existingInwardWeight::setSaudaId);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getWeightTime(), existingInwardWeight::setWeightTime);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getGrossWeight(), existingInwardWeight::setGrossWeight);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getTareWeight(), existingInwardWeight::setTareWeight);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getNetWeight(), existingInwardWeight::setNetWeight);

        WheatStockEntity wheatStockEntity = wheatStockRepo.findByCreatedAtBetween(LocalDateTime.now().toLocalDate().atStartOfDay(), LocalDateTime.now())
                .orElse(WheatStockEntity.builder()
                        .opening(wheatStockService.getOpeningStock())
                        .build());
        if (wheatStockEntity.getReceived() != null)
            wheatStockEntity.setReceived(wheatStockEntity.getReceived().add(inwardWeightDTO.getNetWeight()));
        else
            wheatStockEntity.setReceived(inwardWeightDTO.getNetWeight());
        wheatStockRepo.save(wheatStockEntity);

        Optional<Shipment> shipmentInfo = shipmentRepo.findById(existingInwardWeight.getShipmentId());
        Optional<SaudaTerm> saudaTermInfo = saudaTermRepo.getSaudaTermBySaudaId(existingInwardWeight.getSaudaId());

        if (shipmentInfo.isPresent()) {
            Shipment shipment = shipmentInfo.get();
            if (saudaTermInfo.isPresent()) {
                SaudaTerm saudaTerm = saudaTermInfo.get();
                if (saudaTerm.getWeightment().equals(SaudaTermEnums.Weightment.GROSS)) {
                    if (shipment.getWeight() != null) {
                        if (shipment.getWeight().compareTo(existingInwardWeight.getGrossWeight()) > 0) { // Means shipment weight is greater than inward weight
                            existingInwardWeight.setClaimTrigger(true);
                        }
                    }
                } else if (saudaTerm.getWeightment().equals(SaudaTermEnums.Weightment.NET)) {
                    if (shipment.getWeight() != null) {
                        if (shipment.getWeight().compareTo(existingInwardWeight.getNetWeight()) > 0) { // Means shipment weight is greater than inward weight
                            existingInwardWeight.setClaimTrigger(true);
                        }
                    }
                } else {
                    if (shipment.getWeight() != null) {
                        if (shipment.getWeight().compareTo(existingInwardWeight.getNetWeight()) > 0) { // Means shipment weight is greater than inward weight
                            existingInwardWeight.setClaimTrigger(true);
                        }
                    }
                }
            } else {
                if (shipment.getWeight() != null) {
                    if (shipment.getWeight().compareTo(existingInwardWeight.getNetWeight()) > 0) { // Means shipment weight is greater than inward weight
                        existingInwardWeight.setClaimTrigger(true);
                    }
                }
            }
        }

        if (existingInwardWeight.isClaimTrigger()) {
            inboundDetailsRepo.findByShipmentIdAndSaudaId(existingInwardWeight.getShipmentId(), existingInwardWeight.getSaudaId())
                    .ifPresent(e -> inboundDetailsRepo.updateClaimCount(e.getId(), 1));
            sendShortageClaimRequire(existingInwardWeight.getId());
        }
        existingInwardWeight = inwardWeightRepo.save(existingInwardWeight);
        InwardWeightDTO response = modelMapper.map(existingInwardWeight, InwardWeightDTO.class);
        sendInwardWeightComplete(response, userAuthProvider.getUserDetails().getMills());
        sendInwardWeightCompletePURCHASEEXECUTIVE(response, userAuthProvider.getUserDetails().getMills());
        return response;
    }

    public InwardWeightDTO deleteShipmentWeightData(Long id) throws EntityNotFoundException {
        InwardWeight inwardWeight = inwardWeightRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{id})));
        inwardWeight.setDeleted(true);
        inwardWeightRepo.save(inwardWeight);
        return modelMapper.map(inwardWeight, InwardWeightDTO.class);
    }


    @Async
    protected void sendInwardWeightComplete(InwardWeightDTO inwardWeightDTO, List<Long> mills) {
        try {
            Shipment shipment = shipmentRepo.findById(inwardWeightDTO.getShipmentId()).orElse(null);
            SaudaBook saudaBook = saudaBookRepo.findById(inwardWeightDTO.getSaudaId()).orElse(SaudaBook.builder().build());
            AtomicLong inboundingId = new AtomicLong();
            if (Objects.nonNull(shipment) && Objects.nonNull(saudaBook.getId()))
                inboundDetailsRepo.findByShipmentIdAndSaudaId(shipment.getId(), saudaBook.getId()).ifPresent(inboundDetails -> inboundingId.set(inboundDetails.getId()));

            if (Objects.nonNull(shipment))
                firebaseService.sendNotification(
                        "Goods Inward details updated",
                        String.format("Goods Inward report has been updated for %s from %s in %s",
                                Objects.requireNonNullElse(shipment.getTruckNumber(), ""),
                                StringUtils.hasLength(shipment.getSupplier().strip()) ?
                                        shipment.getSupplier() :
                                        Objects.nonNull(shipment.getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(shipment.getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                                Objects.nonNull(shipment.getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(shipment.getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                                Objects.requireNonNullElse(mills.isEmpty() ? "" : millRepo.findById(mills.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                        ),
                        "inwardReport",
                        Roles.PURCHASE_HEAD,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundingId.get(),
                                        "truckImage", Objects.requireNonNullElse(shipment.getTruckImage(), ""),
                                        "truckNo", Objects.requireNonNullElse(shipment.getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(saudaBook.getSaudaId()) ? saudaBook.getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(saudaBook.getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending InwardWeightComplete notification: {}", e.getMessage());
        }
    }

    @Async
    protected void sendInwardWeightCompletePURCHASEEXECUTIVE(InwardWeightDTO inwardWeightDTO, List<Long> mills) {
        try {
            Shipment shipment = shipmentRepo.findById(inwardWeightDTO.getShipmentId()).orElse(null);
            SaudaBook saudaBook = saudaBookRepo.findById(inwardWeightDTO.getSaudaId()).orElse(SaudaBook.builder().build());
            AtomicLong inboundingId = new AtomicLong();
            if (Objects.nonNull(shipment) && Objects.nonNull(saudaBook.getId()))
                inboundDetailsRepo.findByShipmentIdAndSaudaId(shipment.getId(), saudaBook.getId()).ifPresent(inboundDetails -> inboundingId.set(inboundDetails.getId()));

            if (Objects.nonNull(shipment))
                firebaseService.sendNotification(
                        "Goods Inward details updated",
                        String.format("Goods Inward report has been updated for %s from %s in %s",
                                Objects.requireNonNullElse(shipment.getTruckNumber(), ""),
                                StringUtils.hasLength(shipment.getSupplier().strip()) ?
                                        shipment.getSupplier() :
                                        Objects.nonNull(shipment.getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(shipment.getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                                Objects.nonNull(shipment.getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(shipment.getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                                Objects.requireNonNullElse(mills.isEmpty() ? "" : millRepo.findById(mills.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                        ),
                        "inwardReport",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundingId.get(),
                                        "truckImage", Objects.requireNonNullElse(shipment.getTruckImage(), ""),
                                        "truckNo", Objects.requireNonNullElse(shipment.getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(saudaBook.getSaudaId()) ? saudaBook.getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(saudaBook.getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending InwardWeightComplete notification PURCHASE_EXECUTIVE: {}", e.getMessage());
        }
    }

    @Async
    protected void sendShortageClaimRequire(Long inwardWeight) {
        try {
            boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
            String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
            InboundDetails inboundDetails;
            if (isAdmin) {
                inboundDetails = inboundDetailsRepo.findById(inwardWeight).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundDetailsService.global.inboundDetails.EntityNotFoundException.message", new Object[]{inwardWeight})));
            } else {
                inboundDetails = inboundDetailsRepo.findByIdAndMillIdsWithinAndDeletedFalse(inwardWeight, millsJson).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundDetailsService.global.inboundDetails.EntityNotFoundException.message", new Object[]{inwardWeight})));
            }
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding) && Objects.nonNull(inboundDetails))
                firebaseService.sendNotification(
                        "Shortage claim required",
                        String.format("Shortage of %s has been detected for %s from %s. Enter claims.",
                                BigDecimalFormat.format(Objects.requireNonNullElse(inbounding.getInwardWeight().getWeightDifference(), BigDecimal.ZERO)), inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending InwardWeightComplete notification shortage requirement", e);
        }
    }

    public InboundingDTO mapFromInboundDetailsEntity(InboundDetails inboundDetails) {
        if (Objects.isNull(inboundDetails))
            return null;
        AtomicBoolean display = new AtomicBoolean(true);
        InboundingDTO dto = modelMapper.map(inboundDetails, InboundingDTO.class);
        if (inboundDetails.getBrokerId() != null) {
            brokerRepo.findById(inboundDetails.getBrokerId()).map(brokerPartyAndSegmentationService::mapFromBrokerEntityForPurchase).ifPresent(dto::setBroker);
        }
        if (inboundDetails.getPartyId() != null) {
            partyRepo.findById(inboundDetails.getPartyId()).map(brokerPartyAndSegmentationService::mapFromPartyEntityForPurchase).ifPresent(dto::setParty);
        }
        if (inboundDetails.getBrokerId() == null && inboundDetails.getPartyId() == null) {
            display.set(false);
        }
        if (inboundDetails.getShipmentId() != null) {
            shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(shipment -> dto.setShipment(modelMapper.map(shipment, ShipmentDTO.class)));
        } else {
            display.set(false);
        }
        if (inboundDetails.getSaudaId() != null) {
            saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(dto::setSauda);
        } else {
            display.set(false);
        }
        if (inboundDetails.getSaudaStatus().equals(SaudaStatus.QC_NOT_STARTED) && inboundDetails.getQcStartedAt() != null) {
            dto.setInitialQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, true));
            display.set(false);
        } else {
            if (inboundDetails.getInitialQualityCheckReportId() != null) {
                qualityCheckReportRepo.findById(inboundDetails.getInitialQualityCheckReportId()).ifPresentOrElse(report -> dto.setInitialQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(report, false)), () -> {
                    dto.setInitialQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, false));
                });
            } else {
                dto.setInitialQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, false));
                display.set(false);
            }
        }
        if (inboundDetails.getSaudaStatus().equals(SaudaStatus.QC_INITIAL_COMPLETE) && inboundDetails.getQcStartedAt() != null) {
            dto.setIntermediateQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, true));
            display.set(false);
        } else {
            if (inboundDetails.getIntermediateQualityCheckReportId() != null) {
                qualityCheckReportRepo.findById(inboundDetails.getIntermediateQualityCheckReportId()).ifPresentOrElse(report -> dto.setIntermediateQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(report, false)), () -> {
                    dto.setIntermediateQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, false));
                });
            } else {
                dto.setIntermediateQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, false));
                display.set(false);
            }
        }
        if (inboundDetails.getInwardWeightId() != null) {
            Optional<InwardWeight> weightOptional = inwardWeightRepo.findById(inboundDetails.getInwardWeightId());
            if (weightOptional.isEmpty()) {
                display.set(false);
            } else {
                weightOptional.ifPresent(inwardWeight -> {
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
            unloadingReportRepo.findById(inboundDetails.getUnloadingReportId()).map(unloadingReportService::mapToUnloadingReportEntity).ifPresent(dto::setUnloadingReport);
        } else {
            display.set(false);
        }
        dto.setPaymentDisplay(display.get());
        if (inboundDetails.getTotalClaimCount() > 0) {
            dto.setClaimTriggered(true);
        }
        return dto;
    }
}