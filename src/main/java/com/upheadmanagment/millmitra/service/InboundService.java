/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.InboundingRequestDTO;
import com.upheadmanagment.millmitra.entity.InboundDetails;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.repository.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.util.Optional;

@Slf4j
@Service
public class InboundService {

    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    public InboundingDTO saveProductDetails(InboundingRequestDTO requestDTO) throws EntityNotFoundException, AppException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("InboundService.saveProductDetails.EntityNotFoundException.message", null));
        } else {
            InboundDetails inboundDetails = InboundDetails.builder()
                    .ShipmentId(requestDTO.getShipmentId())
                    .gluten(requestDTO.getGluten())
                    .hectoLitre(requestDTO.getHectoLitre())
                    .packageAmount(requestDTO.getPackageAmount())
                    .totalWeight(requestDTO.getTotalWeight())
                    .moisture(requestDTO.getMoisture())
                    .build();

            try {
                inboundDetails = inboundDetailsRepo.save(inboundDetails);
                InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
                inboundingDTO.setTruckNumber(shipment.get().getTruckNumber());
                inboundingDTO.setArrivalDate(shipment.get().getArrivalDate());
                inboundingDTO.setTransactionId(shipment.get().getTransactionId());
                inboundingDTO.setDriverName(shipment.get().getDriverName());
                inboundingDTO.setTruckImage(shipment.get().getTruckImage());
                inboundingDTO.setInvoiceImage(shipment.get().getInvoiceImage());
                inboundingDTO.setDriverImage(shipment.get().getDriverImage());
                return inboundingDTO;
            } catch (Exception e) {
                log.error("Error while Onboarding of product details", e);
                throw new AppException(massagesUtil.languageProcess("InboundService.saveProductDetails.AppException.message", null));
            }
        }
    }
}
