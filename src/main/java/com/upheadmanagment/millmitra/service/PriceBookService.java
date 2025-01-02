/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.PriceBookDTO;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.PriceBook;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.PriceBookRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class PriceBookService {
    @Autowired
    private ModelMapper mapper;
    @Autowired
    private PriceBookRepo priceBookRepo;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    public PriceBookDTO save(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        State state = stateRepo.findById(priceBookDTO.getStateId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        if (priceBookRepo.existsByStateId(state.getId()))
            throw new InvalidArgumentException(massagesUtil.languageProcess("priceBookService.save.InvalidArgumentException.message", null));
        try {
            PriceBookDTO responseDTO = mapper.map(priceBookRepo.save(mapper.map(priceBookDTO, PriceBook.class)), PriceBookDTO.class);
            StateDTO stateDTO = mapper.map(state, StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(state, "stateName"));
            responseDTO.setStateName(stateDTO);
            return responseDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("PriceBookService.save.AppException.message", null));
        }
    }

    public PriceBookDTO update(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException {
        PriceBook existingPriceBook = priceBookRepo.findById(priceBookDTO.getId()).orElseThrow(() -> {
            try {
                return new InvalidArgumentException(massagesUtil.languageProcess(
                        "PriceBookService.update.InvalidArgumentException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getPrice(), existingPriceBook::setPrice);

        try {
            existingPriceBook = priceBookRepo.save(existingPriceBook);
            PriceBookDTO responseDTO = mapper.map(existingPriceBook, PriceBookDTO.class);

            StateDTO stateDTO = mapper.map(
                    stateRepo.findById(responseDTO.getStateId()).orElse(State.builder().build()),
                    StateDTO.class
            );
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            responseDTO.setStateName(stateDTO);

            return responseDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess(
                    "PriceBookService.update.AppException.message", null));
        }
    }

    public Map<String, Object> getAll() {
        LocalDateTime lastUpdateTime;
        String formattedLastUpdateTime;
        try {
            lastUpdateTime = priceBookRepo.findLastUpdateTime();
            ZonedDateTime zonedDateTime = lastUpdateTime.atZone(ZoneId.of("Asia/Kolkata"));
            formattedLastUpdateTime = zonedDateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        } catch (Exception e) {
            log.error("Error while fetching last update time", e);
            lastUpdateTime = LocalDateTime.now();
            formattedLastUpdateTime = lastUpdateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        }
        return Map.of("lastUpdateTime", formattedLastUpdateTime, "priceBooks", priceBookRepo.findAll().stream().map(priceBook -> {
            PriceBookDTO priceBookDTO = mapper.map(priceBook, PriceBookDTO.class);
            StateDTO stateDTO = mapper.map(stateRepo.findById(priceBook.getStateId()).orElse(State.builder().build()), StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            priceBookDTO.setStateName(stateDTO);
            return priceBookDTO;
        }).toList());
    }
}
