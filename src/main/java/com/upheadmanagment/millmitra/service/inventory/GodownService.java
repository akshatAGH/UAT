/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.inventory.GodownDTO;
import com.upheadmanagment.millmitra.entity.inventory.Godown;
import com.upheadmanagment.millmitra.repository.inventory.GodownRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class GodownService extends BaseService {

    @Autowired
    private GodownRepo godownRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private UserAuthProvider userAuthProvider;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Creates a new godown record.
     *
     * @param godownDTO the godown data transfer object containing details for the godown to be created
     * @return GodownDTO the created godown details
     * @throws IllegalArgumentException if godown code already exists
     */
    @Transactional
    public GodownDTO createGodown(GodownDTO godownDTO) {
        log.info("Creating new godown with code: {}", godownDTO.getCode());

        if (godownRepo.existsByCodeAndDeletedFalse(godownDTO.getCode())) {
            throw new IllegalArgumentException("Godown with code " + godownDTO.getCode() + " already exists");
        }

        Godown godown = modelMapper.map(godownDTO, Godown.class);
        godown.setId(null);
        if (godown.getIsActive() == null) {
            godown.setIsActive(true);
        }

        Godown savedGodown = godownRepo.save(godown);
        log.info("Godown created successfully with id: {}", savedGodown.getId());

        return modelMapper.map(savedGodown, GodownDTO.class);
    }

    /**
     * Creates multiple godown records in a batch.
     *
     * @param godownDTOs list of godown data transfer objects
     * @return List of created godown DTOs
     */
    @Transactional
    public List<GodownDTO> createBatchGodown(List<GodownDTO> godownDTOs) {
        log.info("Creating batch of {} godowns", godownDTOs.size());

        List<Godown> godowns = godownDTOs.stream()
                .map(dto -> {
                    if (godownRepo.existsByCodeAndDeletedFalse(dto.getCode())) {
                        log.warn("Skipping godown with duplicate code: {}", dto.getCode());
                        return null;
                    }
                    Godown godown = modelMapper.map(dto, Godown.class);
                    godown.setId(null);
                    if (godown.getIsActive() == null) {
                        godown.setIsActive(true);
                    }
                    return godown;
                })
                .filter(godown -> godown != null)
                .collect(Collectors.toList());

        List<Godown> savedGodowns = godownRepo.saveAll(godowns);
        log.info("Batch creation completed. {} godowns created", savedGodowns.size());

        return savedGodowns.stream()
                .map(godown -> modelMapper.map(godown, GodownDTO.class))
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all godown records with optional pagination and search functionality.
     * Admin users see all godowns, non-admin users see only godowns associated with their mills.
     *
     * @param count  the number of records to retrieve (0 means no limit)
     * @param search the search term to filter godown records
     * @return List of godown DTOs
     */
    public List<GodownDTO> getAllGodown(int count, String search) {
        log.info("Fetching all godowns with count: {} and search: {}", count, search);

        List<Godown> godowns;

        // Check if user is ADMIN
        if (isUserAdmin()) {
            // ADMIN: Return all godowns
            if (StringUtils.hasText(search)) {
                if (count > 0) {
                    Pageable pageable = PageRequest.of(0, count);
                    Page<Godown> godownPage = godownRepo.collectAllBySearchingPageable(search, pageable);
                    godowns = godownPage.getContent();
                } else {
                    godowns = godownRepo.collectAllBySearching(search);
                }
            } else {
                if (count > 0) {
                    Pageable pageable = PageRequest.of(0, count);
                    Page<Godown> godownPage = godownRepo.findAllByDeletedFalse(pageable);
                    godowns = godownPage.getContent();
                } else {
                    godowns = godownRepo.findAllByDeletedFalse();
                }
            }
        } else {
            // NON-ADMIN: Filter by user's mills
            List<Long> userMills = getUserMills();
            String millJson = convertMillsToJson(userMills);

            if (StringUtils.hasText(search)) {
                godowns = godownRepo.findAllByDeletedFalseAndMillIds(millJson, search);
            } else {
                if (count > 0) {
                    Pageable pageable = PageRequest.of(0, count);
                    Page<Godown> godownPage = godownRepo.findAllByDeletedFalseAndMillIdsPageable(millJson, pageable);
                    godowns = godownPage.getContent();
                } else {
                    godowns = godownRepo.findAllByDeletedFalseAndMillIds(millJson, null);
                }
            }
        }

        log.info("Found {} godowns", godowns.size());

        return godowns.stream()
                .map(godown -> modelMapper.map(godown, GodownDTO.class))
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all active godown records.
     * Admin users see all active godowns, non-admin users see only active godowns associated with their mills.
     *
     * @return List of active godown DTOs
     */
    public List<GodownDTO> getAllActiveGodown() {
        log.info("Fetching all active godowns");

        List<Godown> godowns;

        if (isUserAdmin()) {
            // ADMIN: Return all active godowns
            godowns = godownRepo.findAllByDeletedFalseAndIsActiveTrue();
        } else {
            // NON-ADMIN: Filter by user's mills
            List<Long> userMills = getUserMills();
            String millJson = convertMillsToJson(userMills);
            godowns = godownRepo.findAllByDeletedFalseIsActiveTrueAndMillIds(millJson);
        }

        return godowns.stream()
                .map(godown -> modelMapper.map(godown, GodownDTO.class))
                .collect(Collectors.toList());
    }

    /**
     * Helper method to check if the current user has ADMIN role.
     *
     * @return true if user is ADMIN, false otherwise
     */
    private boolean isUserAdmin() {
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();
        return userDetails != null && userDetails.getRoles() != null
                && userDetails.getRoles().contains("ADMIN");
    }

    /**
     * Helper method to get the current user's mill IDs.
     *
     * @return list of mill IDs, or empty list if user not authenticated
     */
    private List<Long> getUserMills() {
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();
        if (userDetails != null && userDetails.getMills() != null) {
            return userDetails.getMills();
        }
        return List.of();
    }

    /**
     * Helper method to convert list of mills to JSON string for native query.
     *
     * @param mills list of mill IDs
     * @return JSON representation of mill IDs
     */
    private String convertMillsToJson(List<Long> mills) {
        try {
            return objectMapper.writeValueAsString(mills);
        } catch (Exception e) {
            log.error("Error converting mills to JSON", e);
            return "[]";
        }
    }

    /**
     * Retrieves a godown by its ID.
     *
     * @param id the godown ID
     * @return GodownDTO the godown details
     * @throws IllegalArgumentException if godown not found
     */
    public GodownDTO getGodownById(Long id) {
        log.info("Fetching godown with id: {}", id);

        Godown godown = godownRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new IllegalArgumentException("Godown not found with id: " + id));

        return modelMapper.map(godown, GodownDTO.class);
    }

    /**
     * Retrieves a godown by its code.
     *
     * @param code the godown code
     * @return GodownDTO the godown details
     * @throws IllegalArgumentException if godown not found
     */
    public GodownDTO getGodownByCode(String code) {
        log.info("Fetching godown with code: {}", code);

        Godown godown = godownRepo.findByCodeAndDeletedFalse(code)
                .orElseThrow(() -> new IllegalArgumentException("Godown not found with code: " + code));

        return modelMapper.map(godown, GodownDTO.class);
    }

    /**
     * Updates an existing godown record.
     *
     * @param id        the godown ID to update
     * @param godownDTO the updated godown details
     * @return GodownDTO the updated godown details
     * @throws IllegalArgumentException if godown not found
     */
    @Transactional
    public GodownDTO updateGodown(Long id, GodownDTO godownDTO) {
        log.info("Updating godown with id: {}", id);

        Godown existingGodown = godownRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new IllegalArgumentException("Godown not found with id: " + id));

        // Check if code is being changed and if new code already exists
        if (!existingGodown.getCode().equals(godownDTO.getCode())
                && godownRepo.existsByCodeAndDeletedFalse(godownDTO.getCode())) {
            throw new IllegalArgumentException("Godown with code " + godownDTO.getCode() + " already exists");
        }

        PartialUpdateUtil.updateIfNotNull(godownDTO.getName(), existingGodown::setName);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getNameHindi(), existingGodown::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getCode(), existingGodown::setCode);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getLocation(), existingGodown::setLocation);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getLocationHindi(), existingGodown::setLocationHindi);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getCapacity(), existingGodown::setCapacity);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getCapacityUnit(), existingGodown::setCapacityUnit);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getDescription(), existingGodown::setDescription);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getDescriptionHindi(), existingGodown::setDescriptionHindi);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getContactPerson(), existingGodown::setContactPerson);
        PartialUpdateUtil.updateIfNotNull(godownDTO.getContactNumber(), existingGodown::setContactNumber);
        PartialUpdateUtil.updateBooleanIfNotNull(godownDTO.getIsActive(), existingGodown::setIsActive);

        Godown savedGodown = godownRepo.save(existingGodown);
        log.info("Godown updated successfully with id: {}", savedGodown.getId());

        return modelMapper.map(savedGodown, GodownDTO.class);
    }

    /**
     * Soft deletes a godown record.
     *
     * @param id the godown ID to delete
     * @throws IllegalArgumentException if godown not found
     */
    @Transactional
    public void deleteGodown(Long id) {
        log.info("Soft deleting godown with id: {}", id);

        Godown godown = godownRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new IllegalArgumentException("Godown not found with id: " + id));

        godown.setDeleted(true);
        godownRepo.save(godown);

        log.info("Godown soft deleted successfully with id: {}", id);
    }

    /**
     * Activates or deactivates a godown.
     *
     * @param id       the godown ID
     * @param isActive the active status to set
     * @return GodownDTO the updated godown details
     * @throws IllegalArgumentException if godown not found
     */
    @Transactional
    public GodownDTO toggleGodownStatus(Long id, Boolean isActive) {
        log.info("Toggling godown status with id: {} to: {}", id, isActive);

        Godown godown = godownRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new IllegalArgumentException("Godown not found with id: " + id));

        godown.setIsActive(isActive);
        Godown savedGodown = godownRepo.save(godown);

        log.info("Godown status toggled successfully with id: {}", id);

        return modelMapper.map(savedGodown, GodownDTO.class);
    }
}

