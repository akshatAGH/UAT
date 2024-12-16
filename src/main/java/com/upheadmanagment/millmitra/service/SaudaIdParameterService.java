/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.SaudaIdParameterDTO;
import com.upheadmanagment.millmitra.entity.SaudaIdParameter;
import com.upheadmanagment.millmitra.enums.Separator;
import com.upheadmanagment.millmitra.enums.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.SaudaIdParameterRepo;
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

@Slf4j
@Service
public class SaudaIdParameterService {

    @Autowired
    private SaudaIdParameterRepo saudaIdParameterRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;

    //    Create Sauda Id Parameter-----------------------------------------
    public SaudaIdParameterDTO createSaudaIdParameter(SaudaIdParameterDTO saudaIdParameterDTO) throws AppException, InvalidArgumentException {
        // Validate Separator value
        if (!isValidSeparator(String.valueOf(saudaIdParameterDTO.getSeparator()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSeparator.invalidSeparator.message", new Object[]{saudaIdParameterDTO.getSeparator()}));
        }

        // Validate SuffixFiledType values (for suffix and randomValue)
        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getSuffix()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSuffix.invalidSeparator.message", new Object[]{saudaIdParameterDTO.getSuffix()}));
        }

        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getRandomValue()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getRandomValue.validSuffixFiledType.message", new Object[]{saudaIdParameterDTO.getRandomValue()}));
        }

        // Map DTO to entity
        SaudaIdParameter saudaIdParameter = modelMapper.map(saudaIdParameterDTO, SaudaIdParameter.class);

        try {
            // Save entity to the database
            saudaIdParameter = saudaIdParameterRepo.save(saudaIdParameter);
        } catch (Exception e) {
            log.error("Error while saving SaudaIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("SaudaIdParameterService.createSaudaIdParameter.AppException.message", null));
        }

        // Map entity back to DTO and return
        return modelMapper.map(saudaIdParameter, SaudaIdParameterDTO.class);
    }

    //Get All ====================================================
    public Map<String, Object> getAllSaudaIdParameters(int page, int size) throws AppException {
        Pageable pageable = PageRequest.of(page, size);
        Page<SaudaIdParameter> saudaIdParametersPage = saudaIdParameterRepo.findAll(pageable);

        List<SaudaIdParameterDTO> saudaIdParameterDTOs = saudaIdParametersPage.getContent().stream().map(entity -> modelMapper.map(entity, SaudaIdParameterDTO.class)).toList();

        return Map.of("Content", saudaIdParameterDTOs, "currentPage", saudaIdParametersPage.getNumber() + 1, "totalItems", saudaIdParametersPage.getTotalElements(), "totalPages", saudaIdParametersPage.getTotalPages());
    }


    // Update ---------------=================================-------------------------------------
    public SaudaIdParameterDTO updateSaudaIdParameter(SaudaIdParameterDTO saudaIdParameterDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        // Check if the provided ID exists
        SaudaIdParameter existingSaudaIdParameter = saudaIdParameterRepo.findById(saudaIdParameterDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaIdParameterService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        // Validate Separator value
        if (!isValidSeparator(String.valueOf(saudaIdParameterDTO.getSeparator()))){
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSeparator.invalidSeparator.message",new Object[]{saudaIdParameterDTO.getSeparator()}));
        }

        // Validate SuffixFiledType values (for suffix and randomValue)
        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getSuffix()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSuffix.validSuffixFiledType.message", new Object[]{saudaIdParameterDTO.getSuffix()}));
        }

        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getRandomValue()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getRandomValue.validSuffixFiledType.message", new Object[]{saudaIdParameterDTO.getRandomValue()}));
        }

        // Update the entity with the new values
        existingSaudaIdParameter.setPrefix(saudaIdParameterDTO.getPrefix());
        existingSaudaIdParameter.setRandomValue(saudaIdParameterDTO.getRandomValue());
        existingSaudaIdParameter.setSuffix(saudaIdParameterDTO.getSuffix());
        existingSaudaIdParameter.setFieldSeparator(saudaIdParameterDTO.getSeparator());
        existingSaudaIdParameter.setSuffixLength(saudaIdParameterDTO.getSuffixLength());
        existingSaudaIdParameter.setValueLength(saudaIdParameterDTO.getValueLength());
        existingSaudaIdParameter.setLastSuffixSequence(null);

        try {
            // Save the updated entity to the database
            existingSaudaIdParameter = saudaIdParameterRepo.save(existingSaudaIdParameter);
        } catch (Exception e) {
            log.error("Error while updating SaudaIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("SaudaIdParameterService.updateSaudaIdParameter.AppException.message", null));
        }

        // Map the updated entity back to DTO and return
        return modelMapper.map(existingSaudaIdParameter, SaudaIdParameterDTO.class);
    }

    //    Delete
    public SaudaIdParameterDTO deleteSaudaIdParameter(SaudaIdParameterDTO saudaIdParameterDTO) throws EntityNotFoundException {
        SaudaIdParameter saudaIdParameter = saudaIdParameterRepo.findById(saudaIdParameterDTO.id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaIdParameterService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        saudaIdParameterRepo.delete(saudaIdParameter);
        return modelMapper.map(saudaIdParameter, SaudaIdParameterDTO.class);
    }

    // Helper method to validate Separator
    private boolean isValidSeparator(String separatorValue) {
        for (Separator separator : Separator.values()) {
            if (separator.name().equals(separatorValue)) {
                return true;
            }
        }
        return false;
    }

    // Helper method to validate SuffixFiledType
    private boolean isValidSuffixFiledType(String suffixValue) {
        for (SuffixFiledType suffixFiledType : SuffixFiledType.values()) {
            if (suffixFiledType.name().equals(suffixValue)) {
                return true;
            }
        }
        return false;
    }
}

