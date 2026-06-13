/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.upheadmanagment.millmitra.dto.request_response.tally.BrokerCodeDTO;
import com.upheadmanagment.millmitra.entity.tally.BrokerCode;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.tally.BrokerCodeRepo;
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
 * Service class for managing BrokerCode entities.
 * Provides methods to create, update, retrieve, and delete broker codes.
 */
@Slf4j
@Service
public class BrokerCodeService extends BaseService {

    @Autowired
    private BrokerCodeRepo brokerCodeRepo;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates or updates BrokerCode entities based on the provided list of BrokerCodeDTOs.
     * <p>
     * Logic:
     * 1. If the input list is null or empty, return an empty list.
     * 2. Normalize the names from the input DTOs to ensure case-insensitive matching.
     * 3. Fetch existing BrokerCode entities from the repository that match the normalized names.
     * 4. Create a map of existing BrokerCode entities for quick lookup by normalized name.
     * 5. Iterate through the input DTOs and determine whether to create a new entity or update an existing one:
     *    - If an entity with the same normalized name exists, update its fields using non-null values from the DTO.
     *    - If no such entity exists, create a new BrokerCode entity from the DTO.
     * 6. Save all created or updated entities to the repository.
     * 7. Map the saved entities back to BrokerCodeDTOs and return the list of DTOs.
     *
     * @param requestItems the list of BrokerCodeDTOs to be created or updated
     * @return a list of BrokerCodeDTOs representing the created or updated broker codes
     */
    @Transactional
    public List<BrokerCodeDTO> createOrUpdateBrokerCodes(List<BrokerCodeDTO> requestItems) {
        if (requestItems == null || requestItems.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> names = requestItems.stream()
                .map(r -> r.getName().strip().toLowerCase())
                .toList();

        List<BrokerCode> existingItems = brokerCodeRepo.findByNameInIgnoreCase(names);

        Map<String, BrokerCode> existingMap = existingItems.stream()
                .collect(Collectors.toMap(
                        e -> e.getName().strip().toLowerCase(),
                        e -> e
                ));

        List<BrokerCode> entitiesToSave = requestItems.stream()
                .map(request -> {
                    String key = request.getName().strip().toLowerCase();
                    BrokerCode entity;

                    if (existingMap.containsKey(key)) {
                        entity = existingMap.get(key);
                        entity.setDeleted(false);
                        PartialUpdateUtil.updateIfNotNull(request.getCode(), entity::setCode);
                    } else {
                        entity = modelMapper.map(request, BrokerCode.class);
                    }
                    return entity;
                }).collect(Collectors.toList());

        List<BrokerCode> saved = brokerCodeRepo.saveAll(entitiesToSave);

        return saved.stream()
                .map(this::mapFromBrokerCodeEntity)
                .toList();
    }

    /**
     * Retrieves all non-deleted BrokerCode entities and maps them to DTOs.
     *
     * @return the list of mapped BrokerCodeDTOs
     */
    public List<BrokerCodeDTO> getAllBrokerCodes() {
        return brokerCodeRepo.findAllByDeletedFalse().stream()
                .map(this::mapFromBrokerCodeEntity)
                .collect(Collectors.toList());
    }

    /**
     * Soft-deletes a BrokerCode by its ID.
     *
     * @param id the ID of the BrokerCode to delete
     * @return the mapped BrokerCodeDTO of the deleted entity
     */
    @Transactional
    public BrokerCodeDTO deleteBrokerCode(Long id) throws EntityNotFoundException {
        BrokerCode brokerCode = brokerCodeRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("BrokerCodeService.global.EntityNotFound.message", null)));
        brokerCode.setDeleted(true);
        return mapFromBrokerCodeEntity(brokerCodeRepo.save(brokerCode));
    }
}
