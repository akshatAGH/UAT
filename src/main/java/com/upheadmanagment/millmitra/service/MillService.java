/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.repository.ProductionLineRepo;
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
import jakarta.transaction.Transactional;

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
    private StateService stateService;
    @Autowired
    private ProductionLineRepo productionLineRepo;

    // Create Mill data ---------------------------------------
    @Transactional
    public MillDTO createMill(MillDTO millDTO) throws InvalidArgumentException, AppException {
        Mill mill = modelMapper.map(millDTO, Mill.class);
        if (millRepo.existsByMillNameAndMillCityAndDeletedFalse(mill.getMillName(),mill.getMillCity()) || millRepo.existsByMillNameHindiAndMillCityHindiAndDeletedFalse(mill.getMillNameHindi(),mill.getMillCityHindi())) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("MillService.createMillDTO.InvalidArgumentException.message", null));
        }
        try {
            Mill saveMill = millRepo.save(mill);
            return mapFromEntity(saveMill);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("MillService.createMillDTO.AppException.message", null));
        }
    }

    public ContainWithPageInformation getMill() {
        List<Mill> millPage = millRepo.findAllByDeletedFalse();

        List<MillDTO> millDTOS = millPage.stream()
                .map(this::mapFromEntity)
                .toList();

        return new ContainWithPageInformation(
                millDTOS,
                new Pagination(0, millPage.size(), 0)
        );
    }

    public ContainWithPageInformation getMillSpecificBackend(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Mill> millPage = millRepo.findAllByDeletedFalse(pageable);

        List<MillDTO> millDTOS = millPage.getContent().stream()
                .map(this::mapFromEntitySpecificBackend)
                .toList();

        return new ContainWithPageInformation(
                millDTOS,
                new Pagination(millPage.getNumber(), millPage.getTotalElements(), millPage.getTotalPages())
        );
    }

    //    Update Mill -------------------------------
    @Transactional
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
        return mapFromEntity(updatedMill);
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

        mill.setDeleted(true);
        Mill deletedMill = millRepo.save(mill);
        return mapFromEntity(deletedMill);
    }

    public MillDTO mapFromEntity(Mill mill) {
        if (mill == null) {
            return null;
        }
        MillDTO responseMill = modelMapper.map(mill, MillDTO.class);
        responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
        responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
        responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
        responseMill.setState(stateService.mapFromEntity(stateService.getStateFromCache(mill.getMillState())));
        responseMill.setMillName(responseMill.getMillName()+", "+responseMill.getMillCity());
        responseMill.setTotalProductionLine(productionLineRepo.countAllByMillIdAndDeletedFalse(mill.getId()));
        return responseMill;
    }
    public MillDTO mapFromEntitySpecificBackend(Mill mill) {
        if (mill == null) {
            return null;
        }
        MillDTO responseMill = modelMapper.map(mill, MillDTO.class);
        responseMill.setMillName(LanguageDetect.getFieldValue(responseMill, "millName"));
        responseMill.setMillAddress(LanguageDetect.getFieldValue(responseMill, "millAddress"));
        responseMill.setMillCity(LanguageDetect.getFieldValue(responseMill, "millCity"));
        responseMill.setState(stateService.mapFromEntity(stateService.getStateFromCache(mill.getMillState())));
        responseMill.setTotalProductionLine(productionLineRepo.countAllByMillIdAndDeletedFalse(mill.getId()));
        return responseMill;
    }
}

