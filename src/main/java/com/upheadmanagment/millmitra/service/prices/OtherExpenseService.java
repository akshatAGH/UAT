/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.prices.OtherExpenseDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.OtherExpenseResponse;
import com.upheadmanagment.millmitra.entity.prices.OtherExpense;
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
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OtherExpenseService extends BaseService {

    @Autowired
    private OtherExpenseRepo otherExpenseRepo;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Get all other expenses grouped by chakki/non-chakki.
     */
    public OtherExpenseResponse getAllGrouped(Long millId) {
        List<OtherExpense> nonChakkiExpenses;
        List<OtherExpense> chakkiExpenses;

        if (millId != null) {
            nonChakkiExpenses = otherExpenseRepo.findAllByChakkiAndMillIdAndDeletedFalseOrderByDisplayOrderAsc(false, millId);
            chakkiExpenses = otherExpenseRepo.findAllByChakkiAndMillIdAndDeletedFalseOrderByDisplayOrderAsc(true, millId);
        } else {
            nonChakkiExpenses = otherExpenseRepo.findAllByChakkiAndDeletedFalseOrderByDisplayOrderAsc(false);
            chakkiExpenses = otherExpenseRepo.findAllByChakkiAndDeletedFalseOrderByDisplayOrderAsc(true);
        }

        return OtherExpenseResponse.builder()
                .nonChakkiExpenses(buildExpenseGroup(nonChakkiExpenses))
                .chakkiExpenses(buildExpenseGroup(chakkiExpenses))
                .build();
    }

    /**
     * Get expenses by chakki flag.
     */
    public List<OtherExpenseDTO> getByChakki(boolean chakki, Long millId) {
        List<OtherExpense> expenses;
        if (millId != null) {
            expenses = otherExpenseRepo.findAllByChakkiAndMillIdAndDeletedFalseOrderByDisplayOrderAsc(chakki, millId);
        } else {
            expenses = otherExpenseRepo.findAllByChakkiAndDeletedFalseOrderByDisplayOrderAsc(chakki);
        }
        return expenses.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    /**
     * Get all expenses for a mill.
     */
    public List<OtherExpenseDTO> getAll(Long millId) {
        List<OtherExpense> expenses;
        if (millId != null) {
            expenses = otherExpenseRepo.findAllByMillIdAndDeletedFalseOrderByChakkiAscDisplayOrderAsc(millId);
        } else {
            expenses = otherExpenseRepo.findAllByDeletedFalseOrderByChakkiAscDisplayOrderAsc();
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
        if (dto.getChakki() == null) {
            throw new InvalidArgumentException(
                    massagesUtil.languageProcess("otherExpense.chakkiRequired", null));
        }

        // Check for duplicate
        if (dto.getMillId() != null) {
            if (otherExpenseRepo.existsByExpenseNameAndChakkiAndMillIdAndDeletedFalse(
                    dto.getExpenseName(), dto.getChakki(), dto.getMillId())) {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("otherExpense.alreadyExists", null));
            }
        }

        OtherExpense entity = OtherExpense.builder()
                .millId(dto.getMillId())
                .expenseName(dto.getExpenseName().toUpperCase())
                .perQtlBulk(dto.getPerQtlBulk() != null ? dto.getPerQtlBulk() : BigDecimal.ZERO)
                .chakki(dto.getChakki())
                .displayOrder(dto.getDisplayOrder())
                .build();

        entity = otherExpenseRepo.save(entity);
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
        if (dto.getChakki() != null) {
            entity.setChakki(dto.getChakki());
        }
        PartialUpdateUtil.updateIfNotNull(dto.getMillId(), entity::setMillId);

        entity = otherExpenseRepo.save(entity);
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
        OtherExpenseDTO dto = OtherExpenseDTO.builder()
                .millId(entity.getMillId())
                .expenseName(entity.getExpenseName())
                .perQtlBulk(entity.getPerQtlBulk())
                .chakki(entity.isChakki())
                .displayOrder(entity.getDisplayOrder())
                .build();
        dto.setId(entity.getId());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }
}

