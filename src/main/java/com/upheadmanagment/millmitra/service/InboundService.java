/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class InboundService {

    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    public InboundingDTO saveProductDetails(InboundingDTO requestDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("InboundService.saveProductDetails.EntityNotFoundException.message", null));
        } else {
            InboundDetails inboundDetails = modelMapper.map(requestDTO, InboundDetails.class);

            try {
                inboundDetails = inboundDetailsRepo.save(inboundDetails);
                InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
                return inboundingDTO;
            } catch (Exception e) {
                log.error("Error while Onboarding of product details", e);
                throw new AppException(massagesUtil.languageProcess("InboundService.saveProductDetails.AppException.message", null));
            }
        }
    }

    //TODO: make a update method for InboundDetails

    public List<InboundingDTO> getALlInboundDetails() {
        List<InboundDetails> inboundDetails = inboundDetailsRepo.findAll();
        return inboundDetails.stream().map(inboundDetails1 -> modelMapper.map(inboundDetails1, InboundingDTO.class)).toList();
    }

    public InboundingDTO getInboundDetails(Long id) throws EntityNotFoundException, InvalidArgumentException {
        Optional<InboundDetails> inboundDetails = inboundDetailsRepo.findById(id);
        if (inboundDetails.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null));
        } else {
            return modelMapper.map(inboundDetails.get(), InboundingDTO.class);
        }
    }

}
