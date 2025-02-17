/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.TimeFormatDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.TimeFormat;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.TimeFormatRepo;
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
import java.util.stream.Collectors;

@Slf4j
@Service
public class TimeFormatService {

    @Autowired
    private TimeFormatRepo timeFormatRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;


    public ContainWithPageInformation getAllTimeFormats(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<TimeFormat> timeFormatPage = timeFormatRepo.findAll(pageable);

        List<TimeFormatDTO> timeFormatDTOs = timeFormatPage.getContent().stream()
                .map(this::mapFromEntity)
                .collect(Collectors.toList());

        return new ContainWithPageInformation(
                timeFormatDTOs,
                new Pagination(timeFormatPage.getNumber(), timeFormatPage.getTotalElements(), timeFormatPage.getTotalPages())
        );
    }

    public TimeFormatDTO createTimeFormat(TimeFormatDTO timeFormatDTO) {
        TimeFormat timeFormat = modelMapper.map(timeFormatDTO, TimeFormat.class);
        timeFormat.setFromHour(timeFormatDTO.getFromHourInput());
        timeFormat.setToHour(timeFormatDTO.getToHourInput());
        TimeFormat savedTimeFormat = timeFormatRepo.save(timeFormat);
        return mapFromEntity(savedTimeFormat);
    }

    public TimeFormatDTO deleteTimeFormat(Long id) throws EntityNotFoundException {
        TimeFormat timeFormat = timeFormatRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TimeFormatService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        timeFormat.setDeleted(true);
        timeFormat = timeFormatRepo.save(timeFormat);
        return mapFromEntity(timeFormat);
    }

    public TimeFormatDTO editTimeFormat(TimeFormatDTO timeFormatDTO) throws EntityNotFoundException {
        TimeFormat timeFormat = timeFormatRepo.findById(timeFormatDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TimeFormatService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        PartialUpdateUtil.updateIfNotNull(timeFormatDTO.getFromHourInput(), timeFormat::setFromHour);
        PartialUpdateUtil.updateIfNotNull(timeFormatDTO.getToHourInput(), timeFormat::setToHour);
        TimeFormat updatedTimeFormat = timeFormatRepo.save(timeFormat);
        return mapFromEntity(updatedTimeFormat);
    }

    //-------------
    public TimeFormatDTO mapFromEntity(TimeFormat timeFormat) {
        return modelMapper.map(timeFormat, TimeFormatDTO.class);
    }
}
