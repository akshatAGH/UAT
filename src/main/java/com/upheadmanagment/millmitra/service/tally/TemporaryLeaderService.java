/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.upheadmanagment.millmitra.dto.request_response.tally.TemporaryLeaderDTO;
import com.upheadmanagment.millmitra.entity.tally.TemporaryLeader;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.tally.TemporaryLeaderRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service class for managing TemporaryLeader entities.
 * Provides methods to create, update, retrieve, and delete temporary leaders.
 */
@Slf4j
@Service
public class TemporaryLeaderService extends BaseService {

    @Autowired
    private TemporaryLeaderRepo temporaryLeaderRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates or updates TemporaryLeader entities based on the provided list of TemporaryLeaderDTOs.
     * <p>
     * Logic:
     * 1. If the input list is null or empty, return an empty list.
     * 2. Normalize the names from the input DTOs to ensure case-insensitive matching.
     * 3. Fetch existing TemporaryLeader entities from the repository that match the normalized names.
     * 4. Create a map of existing TemporaryLeader entities for quick lookup by normalized name.
     * 5. Iterate through the input DTOs and determine whether to create a new entity or update an existing one:
     *    - If an entity with the same normalized name exists, update its fields using non-null values from the DTO.
     *    - If no such entity exists, create a new TemporaryLeader entity from the DTO.
     * 6. Save all created or updated entities to the repository.
     * 7. Map the saved entities back to TemporaryLeaderDTOs and return the list of DTOs.
     *
     * @param requestLeaders the list of TemporaryLeaderDTOs to be created or updated
     * @return a list of TemporaryLeaderDTOs representing the created or updated temporary leaders
     */
    @Transactional
    public List<TemporaryLeaderDTO> createOrUpdateTemporaryLeaders(List<TemporaryLeaderDTO> requestLeaders) {
        if (requestLeaders == null || requestLeaders.isEmpty()) {
            return Collections.emptyList();
        }

        // Normalize names
        List<String> names = requestLeaders.stream()
                .map(r -> r.getName().strip().toLowerCase())
                .toList();

        // Fetch all existing records with same names
        List<TemporaryLeader> existingLeaders = temporaryLeaderRepo.findByNameInIgnoreCase(names);

        Map<String, TemporaryLeader> existingMap = existingLeaders.stream()
                .collect(Collectors.toMap(
                        e -> e.getName().strip().toLowerCase(),
                        e -> e
                ));

        List<TemporaryLeader> entitiesToSave = requestLeaders.stream()
                .map(request -> {
                    String key = request.getName().strip().toLowerCase();
                    TemporaryLeader entity;

                    // if name exists -> ALTER (revive if soft-deleted), otherwise -> CREATE
                    if (existingMap.containsKey(key)) {
                        entity = existingMap.get(key);
                        // Revive soft-deleted record so it becomes visible again
                        entity.setDeleted(false);
                        PartialUpdateUtil.updateIfNotNull(request.getParent(), entity::setParent);
                        PartialUpdateUtil.updateIfNotNull(request.getGstNo(), entity::setGstNo);
                        PartialUpdateUtil.updateIfNotNull(request.getPanNumber(), entity::setPanNumber);
                        PartialUpdateUtil.updateIfNotNull(request.getState(), entity::setState);
                        PartialUpdateUtil.updateIfNotNull(request.getPincode(), entity::setPincode);
                        PartialUpdateUtil.updateIfNotNull(request.getAddress(), entity::setAddress);
                    } else {
                        entity = modelMapper.map(request, TemporaryLeader.class);
                    }
                    return entity;
                }).collect(Collectors.toList());

        List<TemporaryLeader> saved = temporaryLeaderRepo.saveAll(entitiesToSave);

        return saved.stream()
                .map(this::mapFromTemporaryLeaderEntity)
                .toList();
    }

    /**
     * Maps a TemporaryLeader entity to a TemporaryLeaderDTO.
     * <p>
     * Logic:
     * 1. Collect all TemporaryLeader entities from the repository that are not deleted.
     * 2. Maps each TemporaryLeader entity to a TemporaryLeaderDTO using the mapFromTemporaryLeaderEntity method.
     * 3. Returns a list of mapped TemporaryLeaderDTOs.
     *
     * @return the list of mapped TemporaryLeaderDTO
     */
    public List<TemporaryLeaderDTO> getAllTemporaryLeader() {

        return temporaryLeaderRepo.findAllByDeletedFalse().stream()
                .map(this::mapFromTemporaryLeaderEntity)
                .collect(Collectors.toList());
    }

    /**
     * Maps a TemporaryLeader entity to a TemporaryLeaderDTO.
     * <p>
     * Logic:
     * 1. Collect TemporaryLeader entity by id from the repository that is not deleted.
     * 2. If the entity is not found, throw an EntityNotFoundException.
     * 3. Set deleted field to true to mark it as deleted.
     * 4. Save the updated TemporaryLeader entity back to the repository.
     *
     * @param id the id of the TemporaryLeader entity to retrieve
     * @return the mapped TemporaryLeaderDTO
     */
    @Transactional
    public TemporaryLeaderDTO deleteTemporaryLeader(Long id) throws EntityNotFoundException {
        TemporaryLeader temporaryLeader = temporaryLeaderRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("TemporaryLeaderService.global.EntityNotFound.message", null)));

        temporaryLeader.setDeleted(true);
        TemporaryLeader updatedTemporaryLeader = temporaryLeaderRepo.save(temporaryLeader);
        return mapFromTemporaryLeaderEntity(updatedTemporaryLeader);
    }
}
