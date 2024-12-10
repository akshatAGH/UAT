/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.dto.ShipmentRequestDTO;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import com.upheadmanagment.millmitra.utils.FileUtilsService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
public class ShipmentService {

    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private FileUtilsService fileUtilsService;
    @Autowired
    private MassagesUtil massagesUtil;

    @Transactional
    public ShipmentDTO saveShipment(ShipmentRequestDTO requestDTO) throws AppException, InvalidArgumentException, MissingHeaderException {
        Shipment shipment = modelMapper.map(requestDTO, Shipment.class);

        shipment.setArrivalDate(LocalDateTime.now());
        try {
            shipment = shipmentRepo.save(shipment);
            return modelMapper.map(shipment, ShipmentDTO.class);
        } catch (Exception e) {
            log.error("Error while setting arrival date", e);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.saveShipment.AppException.message",null));
        }
    }
}
