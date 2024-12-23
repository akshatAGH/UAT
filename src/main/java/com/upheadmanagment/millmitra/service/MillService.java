/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class MillService {

    @Autowired
    private MillRepo millRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;

    // Create Mill data ---------------------------------------
    public MillDTO createMill(MillDTO millDTO) throws InvalidArgumentException, AppException {
        Mill mill = modelMapper.map(millDTO, Mill.class);
        if (millRepo.millDataExist(mill.getId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("MillService.createMillDTO.InvalidArgumentException.message", null));
        }
        try {
            Mill saveMill = millRepo.save(mill);
            return modelMapper.map(saveMill, MillDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("MillService.createMillDTO.AppException.message", null));
        }
    }

    public Map<String, Object> getMill(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<Mill> millPage = millRepo.findAll(pageable);
        // Convert each Mill entity to MillDTO
        List<MillDTO> millDTOS = millPage.getContent().stream()
                .map(mill -> modelMapper.map(mill, MillDTO.class))
                .collect(Collectors.toList());
        // Return response as a Map
        return Map.of(
                "Content", millDTOS,
                "currentPage", millPage.getNumber() + 1, // Increment to make it 1-based
                "totalItems", millPage.getTotalElements(),
                "totalPages", millPage.getTotalPages()
        );
    }

    //    Update Mill -------------------------------
    public MillDTO updateMill(MillDTO millDTO) throws EntityNotFoundException {
        Mill oldMillData = millRepo.findById(millDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException  e) {
                throw new RuntimeException(e);
            }
        });
        oldMillData.setMillName(millDTO.getMillName());
        oldMillData.setMillAddress(millDTO.getMillAddress());
        oldMillData.setMillCity(millDTO.getMillCity());
        oldMillData.setMillState(millDTO.getMillState());
        Mill updatedMill = millRepo.save(oldMillData);
        return modelMapper.map(updatedMill, MillDTO.class);
    }

//    Delete Mill data---------------------------------------

    public MillDTO deleteMill(MillDTO millDTO) throws EntityNotFoundException {

        Mill mill = millRepo.findById(millDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException  e) {
                throw new RuntimeException(e);
            }
        });
        millRepo.delete(mill);

        return modelMapper.map(mill, MillDTO.class);
    }
}


