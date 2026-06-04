/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.expense;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.expense.ExpenseConfigurationRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseConfigurationResponse;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.ExpenseConfiguration;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.expense.ExpenseConfigurationRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing expense configurations (rate per KM and daily allowance).
 * Only ADMIN users can create, update, or delete expense configurations.
 *
 * @author Akshat Garg
 * @since 04-06-26
 */
@Service
@RequiredArgsConstructor
public class ExpenseConfigurationService extends BrokerAppBaseService {

    private final ExpenseConfigurationRepo expenseConfigurationRepo;

    /**
     * Create a new expense configuration for a sales person.
     * Only ADMIN users can perform this action.
     */
    public ExpenseConfigurationResponse createExpenseConfiguration(ExpenseConfigurationRequest request) throws InvalidArgumentException {
        // Check if current user is ADMIN
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        if (!isAdmin) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
        }

        // Check if configuration already exists for this user
        if (expenseConfigurationRepo.existsActiveConfigForUser(request.getUserId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("expense.config.already.exists.message", null));
        }

        ExpenseConfiguration entity = modelMapper.map(request, ExpenseConfiguration.class);
        ExpenseConfiguration saved = expenseConfigurationRepo.save(entity);
        return mapToDTO(saved);
    }

    /**
     * Update an existing expense configuration.
     * Only ADMIN users can perform this action.
     */
    public ExpenseConfigurationResponse updateExpenseConfiguration(ExpenseConfigurationRequest request) throws EntityNotFoundException, InvalidArgumentException, AppException {
        // Check if current user is ADMIN
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        if (!isAdmin) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
        }

        ExpenseConfiguration entity = expenseConfigurationRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));

        // Update fields if provided
        PartialUpdateUtil.updateIfNotNull(request.getRatePerKm(), entity::setRatePerKm);
        PartialUpdateUtil.updateIfNotNull(request.getDailyAllowance(), entity::setDailyAllowance);

        entity.setUpdatedAt(LocalDateTime.now());
        entity.setUpdatedBy(userAuthProvider.getUser().getId());
        ExpenseConfiguration updated = expenseConfigurationRepo.save(entity);
        return mapToDTO(updated);
    }

    /**
     * Get expense configuration for a specific user.
     */
    public ExpenseConfigurationResponse getConfigurationByUserId(Long userId) throws EntityNotFoundException {
        ExpenseConfiguration config = expenseConfigurationRepo.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("expense.config.notFound.message", null)));
        return mapToDTO(config);
    }

    /**
     * Get expense configuration by ID.
     */
    public ExpenseConfigurationResponse getConfigurationById(Long configId) throws EntityNotFoundException {
        ExpenseConfiguration config = expenseConfigurationRepo.findByIdAndDeletedFalse(configId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));
        return mapToDTO(config);
    }

    /**
     * Get all active expense configurations.
     */
    public List<ExpenseConfigurationResponse> getAllConfigurations() {
        List<ExpenseConfiguration> configs = expenseConfigurationRepo.findAllByDeletedFalse();
        return configs.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Delete (soft delete) an expense configuration.
     */
    public void deleteExpenseConfiguration(Long id) throws EntityNotFoundException, InvalidArgumentException, AppException {
        // Check if current user is ADMIN
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        if (!isAdmin) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
        }

        ExpenseConfiguration entity = expenseConfigurationRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));

        entity.setDeleted(true);
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setUpdatedBy(userAuthProvider.getUser().getId());
        expenseConfigurationRepo.save(entity);
    }
}

