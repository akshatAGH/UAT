/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ShipmentWeightDTO;
import com.upheadmanagment.millmitra.entity.InwardWeight;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ShipmentWeightRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ShipmentWeightService {

    @Autowired
    ShipmentWeightRepo shipmentWeightRepo;

    @Autowired
    ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;


    // Create ShipmentWeight ---------------------------------------
    public ShipmentWeightDTO createShipmentWeight(ShipmentWeightDTO shipmentWeightDTO) throws InvalidArgumentException, AppException {
        InwardWeight inwardWeight = modelMapper.map(shipmentWeightDTO, InwardWeight.class);

        // Check if a shipment with the same shipment ID and type already exists
        if (shipmentWeightRepo.existsByShipmentId(inwardWeight.getShipmentId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ShipmentWeightService.createShipmentWeight.InvalidArgumentException.message", new Object[]{inwardWeight.getShipmentId()}));
        }
        try {
            InwardWeight savedInwardWeight = shipmentWeightRepo.save(inwardWeight);
            return modelMapper.map(savedInwardWeight, ShipmentWeightDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("ShipmentWeightService.createShipmentWeight.AppException.message", null));
        }
    }

    // Get All ShipmentWeights ---------------------------------------
    public List<ShipmentWeightDTO> getAllShipmentWeights() {
        List<InwardWeight> inwardWeights = shipmentWeightRepo.findAll();
        return inwardWeights.stream()
                .map(inwardWeight -> modelMapper.map(inwardWeight, ShipmentWeightDTO.class))
                .collect(Collectors.toList());
    }


    // Update ShipmentWeight ---------------------------------------
    public ShipmentWeightDTO updateShipmentWeight(ShipmentWeightDTO shipmentWeightDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        InwardWeight existingInwardWeight = shipmentWeightRepo.findById(shipmentWeightDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{shipmentWeightDTO.getId()}));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Update fields
        existingInwardWeight.setShipmentId(shipmentWeightDTO.getShipmentId());
        existingInwardWeight.setShipmentWeightType(shipmentWeightDTO.getShipmentWeightType());
        existingInwardWeight.setWeightTime(shipmentWeightDTO.getWeightTime());

        try {
            InwardWeight updatedInwardWeight = shipmentWeightRepo.save(existingInwardWeight);
            return modelMapper.map(updatedInwardWeight, ShipmentWeightDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("ShipmentWeightService.updateShipmentWeight.AppException.message", null));
        }
    }

    public ShipmentWeightDTO deleteShipmentWeightData(ShipmentWeightDTO shipmentWeightDTO) throws EntityNotFoundException {

        InwardWeight inwardWeight = shipmentWeightRepo.findById(shipmentWeightDTO.getShipmentId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{shipmentWeightDTO.getShipmentId()}));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        shipmentWeightRepo.delete(inwardWeight);

        return modelMapper.map(inwardWeight, ShipmentWeightDTO.class);
    }

}
