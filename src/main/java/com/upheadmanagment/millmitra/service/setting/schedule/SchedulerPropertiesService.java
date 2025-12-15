/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.schedule;

import com.upheadmanagment.millmitra.dto.request_response.setting.SchedulerPropertiesDTO;
import com.upheadmanagment.millmitra.entity.settings.SchedulerProperties;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.enums.global.CronProperty;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.setting.SchedulerPropertiesRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.CronExpressionStore;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class SchedulerPropertiesService extends BaseService {

    @Autowired
    private SchedulerPropertiesRepo schedulerPropertiesRepo;
    @Autowired
    private ModelMapper modelMapper;

    /**
     * create - Creates a new SchedulerProperties.
     * <p>
     * Logic:
     * Maps the DTO to an entity, sets the cron expression and task timing, and saves it to the database.
     *
     * @param schedulerPropertiesDTO The DTO containing the details of the SchedulerProperties to create.
     * @return The created SchedulerPropertiesDTO.
     */
    public SchedulerPropertiesDTO create(SchedulerPropertiesDTO schedulerPropertiesDTO) {
        String taskTiming = "--";
        if (schedulerPropertiesDTO.getCronProperty().equals(CronProperty.CUSTOM_TIME)) {
            CronExpressionStore.setCustomTime(schedulerPropertiesDTO.getTaskTime().toLocalTime());
            taskTiming = schedulerPropertiesDTO.getTaskTime().toLocalTime().toString();
        }
        if (schedulerPropertiesDTO.getCronProperty().equals(CronProperty.CUSTOM_DATE)) {
            CronExpressionStore.setCustomDate(schedulerPropertiesDTO.getTaskTime().toLocalTime(), schedulerPropertiesDTO.getTaskTime().toLocalDate());
            taskTiming = schedulerPropertiesDTO.getTaskTime().toLocalDate().toString() + " " + schedulerPropertiesDTO.getTaskTime().toLocalTime().toString();
        }
        if (schedulerPropertiesDTO.getCronProperty().equals(CronProperty.CUSTOM_MONTH)) {
            CronExpressionStore.setCustomMonth(schedulerPropertiesDTO.getTaskTime().toLocalDate());
            taskTiming = schedulerPropertiesDTO.getTaskTime().toLocalDate().toString();
        }

        Optional<SchedulerProperties> schedulerPropertiesOptional = schedulerPropertiesRepo.findByProperty(schedulerPropertiesDTO.getProperty());
        SchedulerProperties schedulerProperties = modelMapper.map(schedulerPropertiesDTO, SchedulerProperties.class);
        schedulerProperties.setCronExpression(schedulerPropertiesDTO.getCronProperty().getCronExpression());
        schedulerProperties.setTaskTiming(taskTiming);
        if (schedulerPropertiesOptional.isPresent()) {
            schedulerProperties.setId(schedulerPropertiesOptional.get().getId());
            schedulerProperties.setDeleted(false);
        }

        schedulerProperties = schedulerPropertiesRepo.save(schedulerProperties);

        return super.mapFromSchedulerPropertiesEntity(
                schedulerProperties
        );
    }

    /**
     * update - Updates an existing SchedulerProperties.
     * <p>
     * Logic:
     * Fetches the existing entity, updates its properties based on the provided DTO, and saves the updated entity.
     *
     * @param schedulerPropertiesDTO The DTO containing the updated details of the SchedulerProperties.
     * @return The updated SchedulerPropertiesDTO.
     * @throws AppException If the SchedulerProperties is not found or required fields are missing.
     */
    public SchedulerPropertiesDTO update(SchedulerPropertiesDTO schedulerPropertiesDTO) throws AppException {
        SchedulerProperties schedulerProperties = schedulerPropertiesRepo.findById(schedulerPropertiesDTO.getId())
                .orElseThrow(() -> {
                    log.error("SchedulerProperties with id {} not found when perform update", schedulerPropertiesDTO.getId());
                    return new AppException(massagesUtil.languageProcess("Global.SchedulerProperties.notFound", null));
                });

        PartialUpdateUtil.updateIfNotNull(schedulerPropertiesDTO.getProperty(), schedulerProperties::setProperty);

        CronProperty finalCronProperty = schedulerPropertiesDTO.getCronProperty() != null
                ? schedulerPropertiesDTO.getCronProperty()
                : schedulerProperties.getCronProperty();

        if (finalCronProperty == CronProperty.CUSTOM_TIME && schedulerPropertiesDTO.getTaskTime() == null) {
            throw new AppException(massagesUtil.languageProcess("taskTime.required", null));
        }

        if (schedulerPropertiesDTO.getTaskTime() != null && finalCronProperty != null) {
            String taskTiming = "--";
            LocalDateTime taskTime = schedulerPropertiesDTO.getTaskTime();

            switch (finalCronProperty) {
                case CUSTOM_TIME:
                    CronExpressionStore.setCustomTime(taskTime.toLocalTime());
                    taskTiming = taskTime.toLocalTime().toString();
                    break;
                case CUSTOM_DATE:
                    CronExpressionStore.setCustomDate(taskTime.toLocalTime(), taskTime.toLocalDate());
                    taskTiming = taskTime.toLocalDate() + " " + taskTime.toLocalTime();
                    break;
                case CUSTOM_MONTH:
                    CronExpressionStore.setCustomMonth(taskTime.toLocalDate());
                    taskTiming = taskTime.toLocalDate().toString();
                    break;
                default:
                    break;
            }

            schedulerProperties.setTaskTiming(taskTiming);
        }

        if (finalCronProperty != null) {
            log.info("Cron Expression: {}", finalCronProperty.getCronExpression());
            schedulerProperties.setCronExpression(finalCronProperty.getCronExpression());
        }

        PartialUpdateUtil.updateIfNotNull(schedulerPropertiesDTO.getCronProperty(), schedulerProperties::setCronProperty);

        return super.mapFromSchedulerPropertiesEntity(
                schedulerPropertiesRepo.save(schedulerProperties)
        );
    }

    /**
     * getById - Retrieves a SchedulerProperties by its ID.
     * <p>
     * Logic:
     * Fetches the SchedulerProperties entity by its ID and maps it to a DTO.
     *
     * @param id The ID of the SchedulerProperties to retrieve.
     * @return The SchedulerPropertiesDTO containing the details of the SchedulerProperties.
     * @throws AppException If the SchedulerProperties is not found.
     */
    public SchedulerPropertiesDTO getById(Long id) throws AppException {
        SchedulerProperties schedulerProperties = schedulerPropertiesRepo.findById(id).orElse(null);
        if (schedulerProperties == null) {
            log.error("SchedulerProperties with id {} not found when perform get by id.", id);
            throw new AppException(massagesUtil.languageProcess("Global.SchedulerProperties.notFound", null));
        }
        return super.mapFromSchedulerPropertiesEntity(schedulerProperties);
    }

    /**
     * getByProperty - Retrieves a SchedulerProperties by its property.
     * <p>
     * Logic:
     * Fetches the SchedulerProperties entity by its property and maps it to a DTO.
     *
     * @param property The property of the SchedulerProperties to retrieve.
     * @return The SchedulerPropertiesDTO containing the details of the SchedulerProperties.
     * @throws AppException If the SchedulerProperties is not found.
     */
    public SchedulerPropertiesDTO getByProperty(SchedulerPropertyEnum property) throws AppException {
        SchedulerProperties schedulerProperties = schedulerPropertiesRepo.findByPropertyAndDeletedFalse(property).orElse(null);
        if (schedulerProperties == null) {
            log.error("SchedulerProperties with property {} not found", property);
            throw new AppException(massagesUtil.languageProcess("Global.SchedulerProperties.notFound", null));
        }
        return super.mapFromSchedulerPropertiesEntity(schedulerProperties);
    }

    /**
     * getAll - Retrieves all SchedulerProperties.
     * <p>
     * Logic:
     * Fetches all SchedulerProperties entities from the database and maps them to DTOs.
     *
     * @return A list of SchedulerPropertiesDTOs.
     */
    public List<SchedulerPropertiesDTO> getAll() {
        return schedulerPropertiesRepo.findAll().stream()
                .map(this::mapFromSchedulerPropertiesEntity)
                .toList();
    }


}
