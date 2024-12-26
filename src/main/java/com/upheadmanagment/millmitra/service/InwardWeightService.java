/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InwardWeightDTO;
import com.upheadmanagment.millmitra.entity.InwardWeight;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.InwardWeightRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
        List<InwardWeight> inwardWeights = inwardWeightRepo.findAll();
        return inwardWeights.stream()
                .map(inwardWeight -> modelMapper.map(inwardWeight, InwardWeightDTO.class))
                .collect(Collectors.toList());
    }

    // Update ShipmentWeight ---------------------------------------
    public InwardWeightDTO updateShipmentWeight(InwardWeightDTO inwardWeightDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        InwardWeight existingInwardWeight = inwardWeightRepo.findById(inwardWeightDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{inwardWeightDTO.getId()}));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Update fields
        InwardWeight updatedInwardWeight = modelMapper.map(inwardWeightDTO, InwardWeight.class);
        updatedInwardWeight.setId(existingInwardWeight.getId());

        try {
            updatedInwardWeight = inwardWeightRepo.save(updatedInwardWeight);
            return modelMapper.map(updatedInwardWeight, InwardWeightDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("ShipmentWeightService.updateShipmentWeight.AppException.message", null));
        }
    }

    public InwardWeightDTO deleteShipmentWeightData(InwardWeightDTO inwardWeightDTO) throws EntityNotFoundException {
        InwardWeight inwardWeight = inwardWeightRepo.findById(inwardWeightDTO.getShipmentId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{inwardWeightDTO.getShipmentId()}));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        inwardWeightRepo.delete(inwardWeight);
        return modelMapper.map(inwardWeight, InwardWeightDTO.class);
    }

}
