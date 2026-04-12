/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.upheadmanagment.millmitra.dto.request_response.tally.StockItemDTO;
import com.upheadmanagment.millmitra.entity.tally.StockItem;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.tally.StockItemRepo;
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
 * Service class for managing StockItem entities.
 * Provides methods to create, update, retrieve, and delete stock items.
 */
@Slf4j
@Service
public class StockItemService extends BaseService {

    @Autowired
    private StockItemRepo stockItemRepo;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates or updates StockItem entities based on the provided list of StockItemDTOs.
     * <p>
     * Logic:
     * 1. If the input list is null or empty, return an empty list.
     * 2. Normalize the names from the input DTOs to ensure case-insensitive matching.
     * 3. Fetch existing StockItem entities from the repository that match the normalized names.
     * 4. Create a map of existing StockItem entities for quick lookup by normalized name.
     * 5. Iterate through the input DTOs and determine whether to create a new entity or update an existing one:
     *    - If an entity with the same normalized name exists, update its fields using non-null values from the DTO.
     *    - If no such entity exists, create a new StockItem entity from the DTO.
     * 6. Save all created or updated entities to the repository.
     * 7. Map the saved entities back to StockItemDTOs and return the list of DTOs.
     *
     * @param requestItems the list of StockItemDTOs to be created or updated
     * @return a list of StockItemDTOs representing the created or updated stock items
     */
    @Transactional
    public List<StockItemDTO> createOrUpdateStockItems(List<StockItemDTO> requestItems) {
        if (requestItems == null || requestItems.isEmpty()) {
            return Collections.emptyList();
        }

        // Normalize names
        List<String> names = requestItems.stream()
                .map(r -> r.getName().strip().toLowerCase())
                .toList();

        // Fetch all existing records with same names
        List<StockItem> existingItems = stockItemRepo.findByNameInIgnoreCase(names);

        Map<String, StockItem> existingMap = existingItems.stream()
                .collect(Collectors.toMap(
                        e -> e.getName().strip().toLowerCase(),
                        e -> e
                ));

        List<StockItem> entitiesToSave = requestItems.stream()
                .map(request -> {
                    String key = request.getName().strip().toLowerCase();
                    StockItem entity;

                    // if name exists -> UPDATE (revive if soft-deleted), otherwise -> CREATE
                    if (existingMap.containsKey(key)) {
                        entity = existingMap.get(key);
                        // Revive soft-deleted record so it becomes visible again
                        entity.setDeleted(false);
                        PartialUpdateUtil.updateIfNotNull(request.getParent(), entity::setParent);
                        PartialUpdateUtil.updateIfNotNull(request.getCategory(), entity::setCategory);
                        PartialUpdateUtil.updateIfNotNull(request.getBaseUnits(), entity::setBaseUnits);
                        PartialUpdateUtil.updateIfNotNull(request.getAdditionalUnits(), entity::setAdditionalUnits);
                    } else {
                        entity = modelMapper.map(request, StockItem.class);
                    }
                    return entity;
                }).collect(Collectors.toList());

        List<StockItem> saved = stockItemRepo.saveAll(entitiesToSave);

        return saved.stream()
                .map(this::mapFromStockItemEntity)
                .toList();
    }

    /**
     * Retrieves all non-deleted StockItem entities and maps them to DTOs.
     *
     * @return the list of mapped StockItemDTOs
     */
    public List<StockItemDTO> getAllStockItems() {
        return stockItemRepo.findAllByDeletedFalse().stream()
                .map(this::mapFromStockItemEntity)
                .collect(Collectors.toList());
    }

    /**
     * Soft-deletes a StockItem by its ID.
     * <p>
     * Logic:
     * 1. Find the StockItem entity by ID (non-deleted).
     * 2. If not found, throw an EntityNotFoundException.
     * 3. Set deleted = true and save.
     *
     * @param id the ID of the StockItem to delete
     * @return the mapped StockItemDTO of the deleted entity
     */
    @Transactional
    public StockItemDTO deleteStockItem(Long id) throws EntityNotFoundException {
        StockItem stockItem = stockItemRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("StockItemService.global.EntityNotFound.message", null)));
        stockItem.setDeleted(true);
        return mapFromStockItemEntity(stockItemRepo.save(stockItem));
    }
}

