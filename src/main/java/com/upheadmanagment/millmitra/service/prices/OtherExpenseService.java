/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.prices.OtherExpenseDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.OtherExpenseResponse;
import com.upheadmanagment.millmitra.entity.prices.OtherExpense;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.sales.MillType;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.OtherExpenseRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class OtherExpenseService extends BaseService {

    @Autowired
    private OtherExpenseRepo otherExpenseRepo;

    @Autowired
    private MassagesUtil massagesUtil;

    @Autowired
    private RealizationService realizationService;

    /**
     * Get all other expenses grouped by chakki/non-chakki.
     * When {@code millId} is {@code null} the result is automatically scoped to the authenticated
     * user's mills; ADMINs always see all mills.
     */
    public OtherExpenseResponse getAllGrouped(Long millId) {
        List<OtherExpense> nonChakkiExpenses;
        List<OtherExpense> chakkiExpenses;
        List<OtherExpense> globalExpenses;

        if (millId != null) {
            Map<MillType, List<OtherExpense>> data = otherExpenseRepo.findAllByMillIdAndDeletedFalseOrderByDisplayOrderAsc(millId).stream().collect(Collectors.groupingBy(
                    OtherExpense::getType,
                    Collectors.toList()
            ));

            nonChakkiExpenses = data.getOrDefault(MillType.FLOUR_MILL, List.of());
            chakkiExpenses = data.getOrDefault(MillType.PESA_MILL, List.of());
            globalExpenses = data.getOrDefault(MillType.COMMON, List.of());
        } else {
            boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
            List<Long> userMills = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
            Map<MillType, List<OtherExpense>> data;
            if (isAdmin || userMills.isEmpty()) {
                data = otherExpenseRepo.findAllByDeletedFalseOrderByDisplayOrderAsc().stream().collect(Collectors.groupingBy(
                        OtherExpense::getType,
                        Collectors.toList()
                ));
            } else {
                data = otherExpenseRepo.findAllByMillIdInAndDeletedFalseOrderByDisplayOrderAsc(userMills).stream().collect(Collectors.groupingBy(
                        OtherExpense::getType,
                        Collectors.toList()
                ));
            }
            nonChakkiExpenses = data.getOrDefault(MillType.FLOUR_MILL, List.of());
            chakkiExpenses = data.getOrDefault(MillType.PESA_MILL, List.of());
            globalExpenses = data.getOrDefault(MillType.COMMON, List.of());
        }

        return OtherExpenseResponse.builder()
                .nonChakkiExpenses(buildExpenseGroup(nonChakkiExpenses))
                .chakkiExpenses(buildExpenseGroup(chakkiExpenses))
                .globalExpenses(buildExpenseGroup(globalExpenses))
                .build();
    }

    /**
     * Get expenses by type flag.
     * When {@code millId} is {@code null} the result is automatically scoped to the authenticated
     * user's mills; ADMINs always see all mills.
     */
    public List<OtherExpenseDTO> getByChakki(MillType type, Long millId) {
        List<OtherExpense> expenses;
        if (millId != null) {
            expenses = otherExpenseRepo.findAllByTypeInAndMillIdAndDeletedFalseOrderByDisplayOrderAsc(List.of(type, MillType.COMMON), millId);
        } else {
            boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
            List<Long> userMills = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
            if (isAdmin || userMills.isEmpty()) {
                expenses = otherExpenseRepo.findAllByTypeInAndDeletedFalseOrderByDisplayOrderAsc(List.of(type, MillType.COMMON));
            } else {
                expenses = otherExpenseRepo.findAllByTypeInAndMillIdInAndDeletedFalseOrderByDisplayOrderAsc(List.of(type, MillType.COMMON), userMills);
            }
        }
        return expenses.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    /**
     * Get all expenses for a mill.
     * When {@code millId} is {@code null} the result is automatically scoped to the authenticated
     * user's mills; ADMINs always see all mills.
     * When {@code fromDate} and {@code toDate} are provided, results are filtered by {@code createdAt}.
     */
    public List<OtherExpenseDTO> getAll(Long millId, LocalDateTime fromDate, LocalDateTime toDate) {
        boolean hasDateRange = fromDate != null && toDate != null;
        List<OtherExpense> expenses;
        if (millId != null) {
            expenses = hasDateRange
                    ? otherExpenseRepo.findAllByMillIdAndDeletedFalseAndCreatedAtBetweenOrderByDisplayOrderAsc(millId, fromDate, toDate)
                    : otherExpenseRepo.findAllByMillIdAndDeletedFalseOrderByDisplayOrderAsc(millId);
        } else {
            boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
            List<Long> userMills = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
            if (isAdmin || userMills.isEmpty()) {
                expenses = hasDateRange
                        ? otherExpenseRepo.findAllByDeletedFalseAndCreatedAtBetweenOrderByDisplayOrderAsc(fromDate, toDate)
                        : otherExpenseRepo.findAllByDeletedFalseOrderByDisplayOrderAsc();
            } else {
                expenses = hasDateRange
                        ? otherExpenseRepo.findAllByMillIdInAndDeletedFalseAndCreatedAtBetweenOrderByDisplayOrderAsc(userMills, fromDate, toDate)
                        : otherExpenseRepo.findAllByMillIdInAndDeletedFalseOrderByDisplayOrderAsc(userMills);
            }
        }
        return expenses.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    /**
     * Get expense by ID.
     */
    public OtherExpenseDTO getById(Long id) throws EntityNotFoundException {
        OtherExpense entity = otherExpenseRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));
        return mapToDTO(entity);
    }

    /**
     * Create a new expense.
     */
    @Transactional
    public OtherExpenseDTO create(OtherExpenseDTO dto) throws InvalidArgumentException {
        if (dto.getExpenseName() == null || dto.getExpenseName().isBlank()) {
            throw new InvalidArgumentException(
                    massagesUtil.languageProcess("otherExpense.nameRequired", null));
        }

        // Check for duplicate
        if (dto.getMillId() != null) {
            if (otherExpenseRepo.existsByExpenseNameAndTypeInAndMillIdAndDeletedFalse(
                    dto.getExpenseName(), (dto.getType().equals(MillType.COMMON) ? List.of(dto.getType()) : List.of(dto.getType(), MillType.COMMON)), dto.getMillId())) {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("otherExpense.alreadyExists", null));
            }
        }

        OtherExpense entity = modelMapper.map(dto, OtherExpense.class);

        entity = otherExpenseRepo.save(entity);

        // Sync realizations when expense changes
        realizationService.onOtherExpenseChange(entity.getMillId());

        return mapToDTO(entity);
    }

    /**
     * Update an expense.
     */
    @Transactional
    public OtherExpenseDTO update(OtherExpenseDTO dto) throws EntityNotFoundException {
        OtherExpense entity = otherExpenseRepo.findByIdAndDeletedFalse(dto.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        if (dto.getExpenseName() != null && !dto.getExpenseName().isBlank()) {
            entity.setExpenseName(dto.getExpenseName().toUpperCase());
        }
        PartialUpdateUtil.updateIfNotNull(dto.getPerQtlBulk(), entity::setPerQtlBulk);
        PartialUpdateUtil.updateIfNotNull(dto.getDisplayOrder(), entity::setDisplayOrder);
        PartialUpdateUtil.updateIfNotNull(dto.getType(), entity::setType);
        PartialUpdateUtil.updateIfNotNull(dto.getMillId(), entity::setMillId);

        entity = otherExpenseRepo.save(entity);

        // Sync realizations when expense changes
        realizationService.onOtherExpenseChange(entity.getMillId());

        return mapToDTO(entity);
    }

    /**
     * Batch create/update expenses.
     */
    @Transactional
    public List<OtherExpenseDTO> batchSave(List<OtherExpenseDTO> expenses) {
        return expenses.stream().map(dto -> {
            try {
                if (dto.getId() != null) {
                    return update(dto);
                } else {
                    return create(dto);
                }
            } catch (Exception e) {
                // Skip failed items, log error
                return null;
            }
        }).filter(java.util.Objects::nonNull).collect(Collectors.toList());
    }

    /**
     * Batch update expenses (only updates existing items, requires ID).
     */
    @Transactional
    public List<OtherExpenseDTO> batchUpdate(List<OtherExpenseDTO> expenses) {
        return expenses.stream().map(dto -> {
            try {
                if (dto.getId() == null) {
                    // Skip items without ID in batch update
                    return null;
                }
                return update(dto);
            } catch (Exception e) {
                // Skip failed items, log error
                return null;
            }
        }).filter(java.util.Objects::nonNull).collect(Collectors.toList());
    }

    /**
     * Delete an expense.
     */
    @Transactional
    public OtherExpenseDTO delete(Long id) throws EntityNotFoundException {
        OtherExpense entity = otherExpenseRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));
        entity.setDeleted(true);
        entity = otherExpenseRepo.save(entity);

        // Sync realizations when expense is deleted
        realizationService.onOtherExpenseChange(entity.getMillId());

        return mapToDTO(entity);
    }

    /**
     * Build expense group with total calculation.
     */
    private OtherExpenseResponse.ExpenseGroup buildExpenseGroup(List<OtherExpense> expenses) {
        List<OtherExpenseResponse.ExpenseItem> items = expenses.stream()
                .map(e -> OtherExpenseResponse.ExpenseItem.builder()
                        .id(e.getId())
                        .expenseName(e.getExpenseName())
                        .perQtlBulk(e.getPerQtlBulk())
                        .displayOrder(e.getDisplayOrder())
                        .build())
                .collect(Collectors.toList());

        BigDecimal total = expenses.stream()
                .map(e -> e.getPerQtlBulk() != null ? e.getPerQtlBulk() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return OtherExpenseResponse.ExpenseGroup.builder()
                .expenses(items)
                .totalPerQtl(total)
                .build();
    }

    /**
     * Map entity to DTO.
     */
    private OtherExpenseDTO mapToDTO(OtherExpense entity) {
        if (entity == null) {
            return null;
        }
        return modelMapper.map(entity, OtherExpenseDTO.class);
    }
}

