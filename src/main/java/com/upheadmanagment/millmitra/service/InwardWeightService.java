/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InwardWeightDTO;
import com.upheadmanagment.millmitra.entity.InwardWeight;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.entity.WeightAndBagMarginPrice;
import com.upheadmanagment.millmitra.entity.WheatStockEntity;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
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
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{inwardWeightDTO.getId()}));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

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
            wheatStockEntity.setConsumed(inwardWeightDTO.getNetWeight());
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
        return modelMapper.map(existingInwardWeight, InwardWeightDTO.class);
    }

    public InwardWeightDTO deleteShipmentWeightData(Long id) throws EntityNotFoundException {
        InwardWeight inwardWeight = inwardWeightRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{id}));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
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

}
