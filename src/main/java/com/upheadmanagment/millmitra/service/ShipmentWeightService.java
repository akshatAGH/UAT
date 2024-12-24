/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ShipmentWeightDTO;
import com.upheadmanagment.millmitra.entity.ShipmentWeight;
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
        ShipmentWeight shipmentWeight = modelMapper.map(shipmentWeightDTO, ShipmentWeight.class);

        // Check if a shipment with the same shipment ID and type already exists
        if (shipmentWeightRepo.existsByShipmentId(shipmentWeight.getShipmentId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ShipmentWeightService.createShipmentWeight.InvalidArgumentException.message", new Object[]{shipmentWeight.getShipmentId()}));
        }
        try {
            ShipmentWeight savedShipmentWeight = shipmentWeightRepo.save(shipmentWeight);
            return modelMapper.map(savedShipmentWeight, ShipmentWeightDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("ShipmentWeightService.createShipmentWeight.AppException.message", null));
        }
    }

    // Get All ShipmentWeights ---------------------------------------
    public List<ShipmentWeightDTO> getAllShipmentWeights() {
        List<ShipmentWeight> shipmentWeights = shipmentWeightRepo.findAll();
        return shipmentWeights.stream()
                .map(shipmentWeight -> modelMapper.map(shipmentWeight, ShipmentWeightDTO.class))
                .collect(Collectors.toList());
    }


    // Update ShipmentWeight ---------------------------------------
    public ShipmentWeightDTO updateShipmentWeight(ShipmentWeightDTO shipmentWeightDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        ShipmentWeight existingShipmentWeight = shipmentWeightRepo.findById(shipmentWeightDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{shipmentWeightDTO.getId()}));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Update fields
        existingShipmentWeight.setShipmentId(shipmentWeightDTO.getShipmentId());
        existingShipmentWeight.setShipmentWeightType(shipmentWeightDTO.getShipmentWeightType());
        existingShipmentWeight.setWeightTime(shipmentWeightDTO.getWeightTime());

        try {
            ShipmentWeight updatedShipmentWeight = shipmentWeightRepo.save(existingShipmentWeight);
            return modelMapper.map(updatedShipmentWeight, ShipmentWeightDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("ShipmentWeightService.updateShipmentWeight.AppException.message", null));
        }
    }

    public ShipmentWeightDTO deleteShipmentWeightData(ShipmentWeightDTO shipmentWeightDTO) throws EntityNotFoundException {

        ShipmentWeight shipmentWeight = shipmentWeightRepo.findById(shipmentWeightDTO.getShipmentId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("ShipmentWeightService.global.shipmentWeight.EntityNotFoundException.message", new Object[]{shipmentWeightDTO.getShipmentId()}));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        shipmentWeightRepo.delete(shipmentWeight);

        return modelMapper.map(shipmentWeight, ShipmentWeightDTO.class);
    }

}
