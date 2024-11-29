/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.SaudaDTO;
import com.upheadmanagment.millmitra.entity.Sauda;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.SaudaRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class SaudaService {
    @Autowired
    private SaudaRepo saudaRepo;
    @Autowired
    private ModelMapper modelMapper;

    public SaudaDTO createSauda(SaudaDTO saudaDTO) throws AppException {
        Sauda sauda = Sauda.builder()
                .merchantId(saudaDTO.getMerchantId())
                .price(saudaDTO.getPrice())
                .build();
        try {
            saudaRepo.save(sauda);
            return modelMapper.map(sauda, SaudaDTO.class);
        } catch (Exception e) {
            log.error("Error in creating Sauda", e);
            throw new AppException("Error in creating Sauda");
        }
    }

    public List<SaudaDTO> getAllSauda() throws AppException {
        List<Sauda> sauda = saudaRepo.findAll();
        return sauda.stream().map(s -> modelMapper.map(s, SaudaDTO.class)).toList();
    }

    public SaudaDTO getBySaudaId(String saudaId) throws AppException {
        Sauda sauda = saudaRepo.findBySaudaId(saudaId).orElseThrow(() -> new AppException("Sauda not found"));
        return modelMapper.map(sauda, SaudaDTO.class);
    }

    public SaudaDTO deleteSauda(Long id) throws AppException {
        Sauda sauda = saudaRepo.findById(id).orElseThrow(() -> new AppException("Sauda not found"));
        saudaRepo.delete(sauda);
        return modelMapper.map(sauda, SaudaDTO.class);
    }
}
