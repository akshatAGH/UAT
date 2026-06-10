/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.inventory.GodownDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InwardWeightDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.ShipmentDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.inventory.WheatStockEntity;
import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.inward.InwardWeight;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.inward.UnloadingReport;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaTerm;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.purchase.ShortageMargin;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.inventory.GodownRepo;
import com.upheadmanagment.millmitra.repository.inventory.ShortageMarginRepo;
import com.upheadmanagment.millmitra.repository.inventory.WheatStockRepo;
import com.upheadmanagment.millmitra.repository.inward.*;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaTermRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.contactmanagement.BrokerPartyAndSegmentationService;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.service.inward.qc.QualityCheckService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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

    private static final String FEATURE_RECEIVED_DATE_USE_PAYMENT_COMPLETE =
            "feature.wheat_stock.received.use_final_weight";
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
    @Autowired
    private ShortageMarginRepo shortageMarginRepo;
    @Autowired
    private GodownRepo godownRepo;
    @Autowired
    private FeatureSource featureSource;
    /**
     * Controls which QC flow gates the unloading/payment display.
     * true  = 3-QC mode: Final QC (QC_FINAL_COMPLETE) must be done before unloading is unlocked.
     * false = 2-QC mode: Intermediate QC is the last step; unloading is unlocked after QC_INTERMEDIATE_COMPLETE.
     */
    @Value("${mill_mitra.qc.use-final-qc:false}")
    private boolean useFinalQc;

    /**
     * createShipmentWeight
     * Creates a new shipment weight record.
     * <p>
     * Logic: Maps the DTO to the entity, checks for duplicate shipment IDs, saves the entity, and returns the saved DTO.
     *
     * @param inwardWeightDTO The DTO containing shipment weight details.
     * @return The created shipment weight DTO.
     * @throws InvalidArgumentException If a shipment with the same ID already exists.
     * @throws AppException             If an error occurs during saving.
     */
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

    /**
     * getAllShipmentWeights
     * Retrieves all shipment weight record.
     * <p>
     * Logic: Fetches all non-deleted shipment weights, maps them to DTOs, and returns the list.
     *
     * @return List of all shipment weight DTOs.
     */
    public List<InwardWeightDTO> getAllShipmentWeights() {
        List<InwardWeight> inwardWeights = inwardWeightRepo.findAllByDeletedFalse();
        return inwardWeights.stream()
                .map(inwardWeight -> modelMapper.map(inwardWeight, InwardWeightDTO.class))
                .collect(Collectors.toList());
    }

    /**
     * updateShipmentWeight
     * Updates an existing shipment weight record.
     * <p>
     * Logic: Fetches the existing record, updates fields, adjusts wheat stock, checks for claim triggers, and saves the updated record.
     *
     * @param inwardWeightDTO The DTO containing updated shipment weight details.
     * @return The updated shipment weight DTO.
     * @throws EntityNotFoundException If the shipment weight record is not found.
     */
    public InwardWeightDTO updateShipmentWeight(InwardWeightDTO inwardWeightDTO) throws EntityNotFoundException, JsonProcessingException {
        InwardWeight existingInwardWeight = inwardWeightRepo.findById(inwardWeightDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{inwardWeightDTO.getId()})));

        // Update fields
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getShipmentId(), existingInwardWeight::setShipmentId);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getSaudaId(), existingInwardWeight::setSaudaId);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getWeightTime(), existingInwardWeight::setWeightTime);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getGrossWeight(), existingInwardWeight::setGrossWeight);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getTareWeight(), existingInwardWeight::setTareWeight);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getExtraWeight(), existingInwardWeight::setExtraWeight);
        PartialUpdateUtil.updateIfNotNull(inwardWeightDTO.getNetWeight(), existingInwardWeight::setNetWeight);

        // IMPORTANT:
        // - When feature flag is OFF: keep legacy stock update (received += inwardWeight.netWeight on "today").
        // - When feature flag is ON : stock "received" is driven by InboundDetails.finalWeight update and bucketed
        //   by paymentCompletionTime date (see InboundService.updateInboundDetails). Do NOT update here to avoid double counting.
        if (!featureSource.isEnabled(FEATURE_RECEIVED_DATE_USE_PAYMENT_COMPLETE)) {
            LocalDateTime dayStart = WheatStockEntity.businessDayAnchor(LocalDateTime.now().toLocalDate());
            WheatStockEntity wheatStockEntity = wheatStockRepo.findByCreatedAtBetween(dayStart, LocalDateTime.now())
                    .orElseGet(() -> {
                        WheatStockEntity created = WheatStockEntity.builder()
                                .opening(wheatStockService.getOpeningStock())
                                .build();
                        created.assignBusinessDate(dayStart);
                        return created;
                    });
            if (wheatStockEntity.getReceived() != null)
                wheatStockEntity.setReceived(wheatStockEntity.getReceived().add(inwardWeightDTO.getNetWeight()));
            else
                wheatStockEntity.setReceived(inwardWeightDTO.getNetWeight());
            wheatStockRepo.save(wheatStockEntity);
        }

        Optional<Shipment> shipmentInfo = shipmentRepo.findById(existingInwardWeight.getShipmentId());

        Optional<SaudaTerm> saudaTermInfo = saudaTermRepo.getSaudaTermBySaudaId(existingInwardWeight.getSaudaId()).stream().findFirst();
        double ignoredWeight = shortageMarginRepo.findUsingMillId(objectMapper.writeValueAsString(userAuthProvider.getUserDetails().getMills())).stream()
                .map(ShortageMargin::getIgnoredWeight).collect(Collectors.collectingAndThen(
                        Collectors.toList(), list -> list.stream().mapToDouble(Double::doubleValue).sum() / list.size()
                ));

        if (shipmentInfo.isPresent()) {
            Shipment shipment = shipmentInfo.get();
            if (saudaTermInfo.isPresent()) {
                SaudaTerm saudaTerm = saudaTermInfo.get();
                if (saudaTerm.getWeightment().equals(SaudaTermEnums.Weightment.GROSS)) {
                    if (shipment.getWeight() != null) {
                        if (shipment.getWeight().compareTo(existingInwardWeight.getGrossWeight()) > 0) { // Means shipment weight is greater than inward weight
                            if (shipment.getWeight().subtract(existingInwardWeight.getGrossWeight()).doubleValue() > ignoredWeight)
                                existingInwardWeight.setClaimTrigger(true);
                        }
                    }
                } else if (saudaTerm.getWeightment().equals(SaudaTermEnums.Weightment.NET)) {
                    if (shipment.getWeight() != null) {
                        if (shipment.getWeight().compareTo(existingInwardWeight.getNetWeight()) > 0) { // Means shipment weight is greater than inward weight
                            if (shipment.getWeight().subtract(existingInwardWeight.getNetWeight()).doubleValue() > ignoredWeight)
                                existingInwardWeight.setClaimTrigger(true);
                        }
                    }
                } else {
                    if (shipment.getWeight() != null) {
                        if (shipment.getWeight().compareTo(existingInwardWeight.getNetWeight()) > 0) { // Means shipment weight is greater than inward weight
                            if (shipment.getWeight().subtract(existingInwardWeight.getNetWeight()).doubleValue() > ignoredWeight)
                                existingInwardWeight.setClaimTrigger(true);
                        }
                    }
                }
            } else {
                if (shipment.getWeight() != null) {
                    if (shipment.getWeight().compareTo(existingInwardWeight.getNetWeight()) > 0) { // Means shipment weight is greater than inward weight
                        if (shipment.getWeight().subtract(existingInwardWeight.getNetWeight()).doubleValue() > ignoredWeight)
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

    /**
     * deleteShipmentWeightData
     * Soft deletes a shipment weight record.
     * <p>
     * Logic: Marks the shipment weight record as deleted and saves it.
     *
     * @param id The ID of the shipment weight record to delete.
     * @return The deleted shipment weight DTO.
     * @throws EntityNotFoundException If the shipment weight record is not found.
     */
    public InwardWeightDTO deleteShipmentWeightData(Long id) throws EntityNotFoundException {
        InwardWeight inwardWeight = inwardWeightRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{id})));
        inwardWeight.setDeleted(true);
        inwardWeightRepo.save(inwardWeight);
        return modelMapper.map(inwardWeight, InwardWeightDTO.class);
    }

    /**
     * sendInwardWeightComplete
     * Sends a notification for inward weight completion.
     * <p>
     * Logic: Fetches shipment and sauda details, prepares notification data, and sends a notification to the purchase head.
     *
     * @param inwardWeightDTO The DTO containing inward weight details.
     * @param mills           List of mill IDs.
     */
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

    /**
     * sendInwardWeightCompletePURCHASEEXECUTIVE
     * Sends a notification for inward weight completion to purchase executives.
     * <p>
     * Logic: Fetches shipment and sauda details, prepares notification data, and sends a notification to purchase executives.
     *
     * @param inwardWeightDTO The DTO containing inward weight details.
     * @param mills           List of mill IDs.
     */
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

    /**
     * sendShortageClaimRequire
     * Sends a notification for shortage claim requirement.
     * <p>
     * Logic: Fetches inbound details, prepares notification data, and sends a notification for claim approval.
     *
     * @param inwardWeight The ID of the inward weight record.
     */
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

    /**
     * mapFromInboundDetailsEntity
     * Maps an inbound details entity to a DTO.
     * <p>
     * Logic: Maps the entity to a DTO,
     * fetches related data (broker, party, shipment, sauda, etc.), and sets additional fields.
     *
     * @param inboundDetails The inbound details entity.
     * @return The mapped inbounding DTO.
     */
    public InboundingDTO mapFromInboundDetailsEntity(InboundDetails inboundDetails) {
        if (Objects.isNull(inboundDetails))
            return null;
        AtomicBoolean display = new AtomicBoolean(true);
        InboundingDTO dto = modelMapper.map(inboundDetails, InboundingDTO.class);
        if (inboundDetails.getBrokerId() != null) {
            brokerRepo.findById(inboundDetails.getBrokerId()).map(brokerPartyAndSegmentationService::mapFromBrokerEntityForPurchase).ifPresent(dto::setBroker);
        }
        if (inboundDetails.getPartyId() != null) {
            partyRepo.findById(inboundDetails.getPartyId()).map(brokerPartyAndSegmentationService::mapFromPartyEntity).ifPresent(dto::setParty);
        }
        if (inboundDetails.getBrokerId() == null && inboundDetails.getPartyId() == null) {
            display.set(false);
        }
        if (inboundDetails.getGodownId() != null) {
            godownRepo.findById(inboundDetails.getGodownId()).ifPresentOrElse(godown -> dto.setGodown(modelMapper.map(godown, GodownDTO.class)), () -> dto.setGodown(null));
        } else {
            dto.setGodown(null);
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
        if (featureSource.isEnabled("feature.qc.use_final_qc")) {
            if (inboundDetails.getSaudaStatus().equals(SaudaStatus.QC_FINAL_COMPLETE) && inboundDetails.getQcStartedAt() != null) {
                dto.setFinalQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, true));
                display.set(false);
            } else {
                if (inboundDetails.getFinalQualityCheckReportId() != null) {
                    qualityCheckReportRepo.findById(inboundDetails.getFinalQualityCheckReportId()).ifPresentOrElse(report -> dto.setFinalQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(report, false)), () -> {
                        dto.setFinalQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, false));
                    });
                } else {
                    dto.setFinalQualityCheckReport(qualityCheckService.mapFromQualityCheckReportEntity(null, false));
                    // In 3-QC mode, missing Final QC blocks display. In 2-QC mode, Intermediate IS the final step — skip this gate.
                    if (useFinalQc) {
                        display.set(false);
                    }
                }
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

