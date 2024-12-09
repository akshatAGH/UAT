/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MerchantDTO;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.Merchant;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class MerchantService {
    @Autowired
    private MerchantRepo merchantRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StateRepo stateRepo;

    public MerchantDTO createMerchant(MerchantDTO merchantDTO) throws AppException, EntityNotFoundException {
        if (!stateRepo.existsById(merchantDTO.getStateId())) {
            throw new EntityNotFoundException("State not found");
        }
        Merchant merchant = modelMapper.map(merchantDTO, Merchant.class);
        try {
            merchant = merchantRepo.save(merchant);
        } catch (Exception e) {
            log.error("Error while saving merchant", e);
            throw new AppException("Error while saving merchant");
        }
        MerchantDTO response = modelMapper.map(merchant, MerchantDTO.class);
        response.setStateName(modelMapper.map(stateRepo.findById(merchant.getState()).orElseThrow(() -> new EntityNotFoundException("State not found")), StateDTO.class));
        return response;
    }

    public List<MerchantDTO> getAllMerchant() throws AppException {
        List<Merchant> merchant = merchantRepo.findAll();
        return merchant.stream().map(m -> {
                    MerchantDTO dto = modelMapper.map(m, MerchantDTO.class);
                    dto.setStateName(modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> {
                        log.info("State not found for merchant: {}", m.getId());
                        return State.builder().build();
                    }), StateDTO.class));
                    return dto;
                }
        ).toList();
    }

    public MerchantDTO deleteMerchant(Long id) throws AppException, EntityNotFoundException {
        Merchant merchant = merchantRepo.findById(id)
                .orElseThrow(() -> new AppException("Merchant not found"));
        merchantRepo.delete(merchant);
        MerchantDTO response = modelMapper.map(merchant, MerchantDTO.class);
        StateDTO stateDTO = stateRepo.findById(merchant.getState())
                .map(state -> modelMapper.map(state, StateDTO.class))
                .orElseThrow(() -> new EntityNotFoundException("State not found"));
        response.setStateName(stateDTO);

        return response;
    }

}
