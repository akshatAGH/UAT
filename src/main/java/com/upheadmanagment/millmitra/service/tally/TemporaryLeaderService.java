/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.upheadmanagment.millmitra.dto.request_response.tally.TemporaryLeaderDTO;
import com.upheadmanagment.millmitra.entity.TemporaryLeader;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.helper.TemporaryLeaderRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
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
     * Maps a TemporaryLeader entity to a TemporaryLeaderDTO.
     * <p>
     * Logic:
     * 1. Uses ModelMapper to convert the TemporaryLeader entity to a TemporaryLeaderDTO.
     * 2. Sets the id of the DTO to the id of the entity.
     * 3. Returns the mapped TemporaryLeaderDTO.
     * <p>
     * Conditions:
     * - The TemporaryLeader entity must not be null.
     * - Same name should not be used for different TemporaryLeader entities.
     *
     * @param requestLeader the TemporaryLeader entity to map
     * @return the mapped TemporaryLeaderDTO
     */
    @Transactional
    public TemporaryLeaderDTO createTemporaryLeader(TemporaryLeaderDTO requestLeader) {
        Optional<TemporaryLeader> existLeader = temporaryLeaderRepo.findByNameIgnoreCase(requestLeader.getName().strip());
        if (existLeader.isPresent()) {
            return mapFromTemporaryLeaderEntity(existLeader.get());
        }

        TemporaryLeader temporaryLeader = modelMapper.map(requestLeader, TemporaryLeader.class);

        TemporaryLeader savedTemporaryLeader = temporaryLeaderRepo.save(temporaryLeader);
        return mapFromTemporaryLeaderEntity(savedTemporaryLeader);
    }

    /**
     * Maps a TemporaryLeader entity to a TemporaryLeaderDTO.
     * <p>
     * Logic:
     * 1. Uses ModelMapper to convert the TemporaryLeader entity to a TemporaryLeaderDTO.
     * 2. Updates the id of the DTO to the id of the entity.
     * 3. Returns the mapped TemporaryLeaderDTO.
     *
     * @param requestLeader the TemporaryLeader entity to map
     * @return the mapped TemporaryLeaderDTO
     */
    @Transactional
    public TemporaryLeaderDTO updateTemporaryLeader(TemporaryLeaderDTO requestLeader) throws EntityNotFoundException {
        TemporaryLeader temporaryLeader;
        if (requestLeader.getId() != null) {
            temporaryLeader = temporaryLeaderRepo.findByIdAndDeletedFalse(requestLeader.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("TemporaryLeaderService.global.EntityNotFound.message", null)));
        } else {
            return createTemporaryLeader(requestLeader);
        }
        PartialUpdateUtil.updateIfNotNull(requestLeader.getName(), temporaryLeader::setName);
        PartialUpdateUtil.updateIfNotNull(requestLeader.getParent(), temporaryLeader::setParent);
        PartialUpdateUtil.updateIfNotNull(requestLeader.getGstNo(), temporaryLeader::setGstNo);
        PartialUpdateUtil.updateIfNotNull(requestLeader.getPanNumber(), temporaryLeader::setPanNumber);
        PartialUpdateUtil.updateIfNotNull(requestLeader.getState(), temporaryLeader::setState);
        PartialUpdateUtil.updateIfNotNull(requestLeader.getPincode(), temporaryLeader::setPincode);
        PartialUpdateUtil.updateIfNotNull(requestLeader.getAddress(), temporaryLeader::setAddress);

        temporaryLeader = temporaryLeaderRepo.save(temporaryLeader);
        return mapFromTemporaryLeaderEntity(temporaryLeader);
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

        return temporaryLeaderRepo.findAllByDeletedFalse().stream().map(this::mapFromTemporaryLeaderEntity).collect(Collectors.toList());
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
        TemporaryLeader temporaryLeader = temporaryLeaderRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("TemporaryLeaderService.global.EntityNotFound.message", null)));

        temporaryLeader.setDeleted(true);
        TemporaryLeader updatedTemporaryLeader = temporaryLeaderRepo.save(temporaryLeader);
        return mapFromTemporaryLeaderEntity(updatedTemporaryLeader);
    }
}
