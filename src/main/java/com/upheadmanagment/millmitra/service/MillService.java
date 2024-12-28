/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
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

    @Autowired
    private StateRepo stateRepo;

    // Create Mill data ---------------------------------------
    public MillDTO createMill(MillDTO millDTO) throws InvalidArgumentException, AppException {
        Mill mill = modelMapper.map(millDTO, Mill.class);
        if (millRepo.millDataExist(mill.getId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("MillService.createMillDTO.InvalidArgumentException.message", null));
        }
        try {
            Mill saveMill = millRepo.save(mill);
            MillDTO responseMill = modelMapper.map(saveMill, MillDTO.class);
            responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
            responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
            responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
            StateDTO millState = modelMapper.map(stateRepo.findById(saveMill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
            responseMill.setState(millState);
            return responseMill;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("MillService.createMillDTO.AppException.message", null));
        }
    }

    public Map<String, Object> getMill(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Mill> millPage = millRepo.findAll(pageable);
        List<MillDTO> millDTOS = millPage.getContent().stream()
                .map(mill -> {
                    MillDTO responseMill = modelMapper.map(mill, MillDTO.class);
                    responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
                    responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
                    responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
                    StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                    responseMill.setState(millState);
                    return responseMill;
                })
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
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillName(), oldMillData::setMillName);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillNameHindi(), oldMillData::setMillNameHindi);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillAddress(), oldMillData::setMillAddress);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillAddressHindi(), oldMillData::setMillAddressHindi);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillCity(), oldMillData::setMillCity);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillCityHindi(), oldMillData::setMillCityHindi);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillState(), oldMillData::setMillState);

        Mill updatedMill = millRepo.save(oldMillData);

        MillDTO responseMill = modelMapper.map(updatedMill, MillDTO.class);
        responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
        responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
        responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
        StateDTO millState = modelMapper.map(stateRepo.findById(updatedMill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
        responseMill.setState(millState);
        return responseMill;

    }

//    Delete Mill data---------------------------------------

    public MillDTO deleteMill(Long id) throws EntityNotFoundException {

        Mill mill = millRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        millRepo.delete(mill);
        MillDTO responseMill = modelMapper.map(mill, MillDTO.class);
        responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
        responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
        responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
        StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
        responseMill.setState(millState);
        return responseMill;
    }
}


