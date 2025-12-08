/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.upheadmanagment.millmitra.dto.request_response.setting.production.TimeFormatDTO;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.settings.production.TimeFormat;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.setting.TimeFormatRepo;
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

    /**
     * getAllTimeFormats - Retrieves all time formats with pagination.
     * <p>
     * Logic: Fetches a paginated list of time formats and maps them to DTOs.
     *
     * @param page The page number to retrieve.
     * @param size The number of items per page.
     * @return A `ContainWithPageInformation` object containing the list of time formats and pagination details.
     */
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

    /**
     * createTimeFormat - Creates a new time format.
     * <p>
     * Logic: Maps the DTO to an entity, sets the time range, and saves it to the repository.
     *
     * @param timeFormatDTO The DTO containing time format details.
     * @return The created `TimeFormatDTO`.
     */
    public TimeFormatDTO createTimeFormat(TimeFormatDTO timeFormatDTO) {
        TimeFormat timeFormat = modelMapper.map(timeFormatDTO, TimeFormat.class);
        timeFormat.setFromHour(timeFormatDTO.getFromHourInput());
        timeFormat.setToHour(timeFormatDTO.getToHourInput());
        TimeFormat savedTimeFormat = timeFormatRepo.save(timeFormat);
        return mapFromEntity(savedTimeFormat);
    }

    /**
     * deleteTimeFormat - Marks a time format as deleted.
     * <p>
     * Logic: Finds the time format by ID, marks it as deleted, and saves the updated entity.
     *
     * @param id The ID of the time format to delete.
     * @return The updated `TimeFormatDTO`.
     * @throws EntityNotFoundException If the time format with the given ID is not found.
     */
    public TimeFormatDTO deleteTimeFormat(Long id) throws EntityNotFoundException {
        TimeFormat timeFormat = timeFormatRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("TimeFormatService.global.EntityNotFoundException.message", null)));
        timeFormat.setDeleted(true);
        timeFormat = timeFormatRepo.save(timeFormat);
        return mapFromEntity(timeFormat);
    }

    /**
     * editTimeFormat - Updates an existing time format.
     * <p>
     * Logic: Finds the time format by ID, updates the fields if not null, and saves the updated entity.
     *
     * @param timeFormatDTO The DTO containing updated time format details.
     * @return The updated `TimeFormatDTO`.
     * @throws EntityNotFoundException If the time format with the given ID is not found.
     */
    public TimeFormatDTO editTimeFormat(TimeFormatDTO timeFormatDTO) throws EntityNotFoundException {
        TimeFormat timeFormat = timeFormatRepo.findById(timeFormatDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("TimeFormatService.global.EntityNotFoundException.message", null)));
        PartialUpdateUtil.updateIfNotNull(timeFormatDTO.getFromHourInput(), timeFormat::setFromHour);
        PartialUpdateUtil.updateIfNotNull(timeFormatDTO.getToHourInput(), timeFormat::setToHour);
        TimeFormat updatedTimeFormat = timeFormatRepo.save(timeFormat);
        return mapFromEntity(updatedTimeFormat);
    }

    /**
     * mapFromEntity - Maps a `TimeFormat` entity to a `TimeFormatDTO`.
     * <p>
     * Logic: Uses the `ModelMapper` to map the entity to a DTO.
     *
     * @param timeFormat The `TimeFormat` entity to map.
     * @return The mapped `TimeFormatDTO`.
     */
    //-------------
    public TimeFormatDTO mapFromEntity(TimeFormat timeFormat) {
        return modelMapper.map(timeFormat, TimeFormatDTO.class);
    }
}
