/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.InwardWeightDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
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
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InwardWeightService {

    @Autowired
    InwardWeightRepo inwardWeightRepo;
    @Autowired
    ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private WeightAndBagMarginPriceRepo weightAndBagMarginPriceRepo;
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

        if (shipmentRepo.findById(existingInwardWeight.getShipmentId()).isPresent()) {
            Shipment shipment = shipmentRepo.findById(existingInwardWeight.getShipmentId()).get();
            if (shipment.getWeight() != null) {
                if (shipment.getWeight().compareTo(existingInwardWeight.getNetWeight()) > 0) { // Means shipment weight is greater than inward weight
                    existingInwardWeight.setClaimTrigger(true);
                }
            }
        }

        if (existingInwardWeight.isClaimTrigger())
            inboundDetailsRepo.findByShipmentIdAndSaudaId(existingInwardWeight.getShipmentId(), existingInwardWeight.getSaudaId())
                    .ifPresent(e -> inboundDetailsRepo.updateClaimCount(e.getId(), 1));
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
}