/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dispatch;

import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchWeightDTO;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchWeight;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchWeightRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class DispatchWeightService extends BaseService {

    @Autowired
    private DispatchWeightRepo dispatchWeightRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    @Transactional
    public DispatchWeight createEmptyDispatchWeight(Long dispatchDeliveryId) {
        return dispatchWeightRepo.findByDispatchDeliveryIdAndDeletedFalse(dispatchDeliveryId)
                .orElseGet(() -> dispatchWeightRepo.save(DispatchWeight.builder()
                        .dispatchDeliveryId(dispatchDeliveryId)
                        .build()));
    }

    public DispatchWeightDTO createDispatchWeight(DispatchWeightDTO dispatchWeightDTO) throws InvalidArgumentException, AppException {
        if (dispatchWeightDTO.getDispatchDeliveryId() == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchService.badRequest.message", null));
        }
        if (dispatchWeightRepo.existsByDispatchDeliveryIdAndDeletedFalse(dispatchWeightDTO.getDispatchDeliveryId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("DispatchWeightService.createDispatchWeight.InvalidArgumentException.message",
                    new Object[]{dispatchWeightDTO.getDispatchDeliveryId()}));
        }
        try {
            DispatchWeight saved = dispatchWeightRepo.save(modelMapper.map(dispatchWeightDTO, DispatchWeight.class));
            return modelMapper.map(saved, DispatchWeightDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("DispatchWeightService.createDispatchWeight.AppException.message", null));
        }
    }

    public List<DispatchWeightDTO> getAllDispatchWeights() {
        return dispatchWeightRepo.findAllByDeletedFalse().stream()
                .map(weight -> modelMapper.map(weight, DispatchWeightDTO.class))
                .collect(Collectors.toList());
    }

    @Transactional
    public DispatchWeightDTO updateDispatchWeight(DispatchWeightDTO dispatchWeightDTO) throws EntityNotFoundException {
        DispatchWeight existing = dispatchWeightRepo.findById(dispatchWeightDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("DispatchWeightService.global.dispatchWeight.EntityNotFoundException.message",
                                new Object[]{dispatchWeightDTO.getId()})));

        PartialUpdateUtil.updateIfNotNull(dispatchWeightDTO.getDispatchDeliveryId(), existing::setDispatchDeliveryId);
        PartialUpdateUtil.updateIfNotNull(dispatchWeightDTO.getWeightTime(), existing::setWeightTime);
        PartialUpdateUtil.updateIfNotNull(dispatchWeightDTO.getGrossWeight(), existing::setGrossWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchWeightDTO.getTareWeight(), existing::setTareWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchWeightDTO.getExtraWeight(), existing::setExtraWeight);
        PartialUpdateUtil.updateIfNotNull(dispatchWeightDTO.getNetWeight(), existing::setNetWeight);

        return modelMapper.map(dispatchWeightRepo.save(existing), DispatchWeightDTO.class);
    }

    public DispatchWeightDTO deleteDispatchWeight(Long id) throws EntityNotFoundException {
        DispatchWeight dispatchWeight = dispatchWeightRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("DispatchWeightService.global.dispatchWeight.EntityNotFoundException.message",
                                new Object[]{id})));
        dispatchWeight.setDeleted(true);
        dispatchWeightRepo.save(dispatchWeight);
        return modelMapper.map(dispatchWeight, DispatchWeightDTO.class);
    }
}
