/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.expense;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.expense.ExpenseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseSummary;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.features.ExpenseStatus;
import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.expense.ExpenseRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpenseService extends BrokerAppBaseService {

    private final ExpenseRepo expenseRepo;

    public ExpenseResponse createExpense(ExpenseRequest request) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        Expense entity = modelMapper.map(request, Expense.class);
        entity.setDeleted(false);
        entity.setUserId(user.getId());
        entity.setExpenseStatus(ExpenseStatus.PENDING);
        if (Objects.isNull(request.getExpenseType())) {
            entity.setExpenseType(ExpenseType.OTHER_EXPENSES);
        }
        Expense saved = expenseRepo.save(entity);
        return mapToDTO(saved, user);
    }

    public ExpenseResponse updateExpense(ExpenseRequest request) throws EntityNotFoundException {
        Expense entity = expenseRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        PartialUpdateUtil.updateIfNotNull(request.getExpenseDate(), entity::setExpenseDate);
        PartialUpdateUtil.updateIfNotNull(request.getExpenseType(), entity::setExpenseType);
        PartialUpdateUtil.updateIfNotNull(request.getAmount(), entity::setAmount);
        PartialUpdateUtil.updateIfNotNull(request.getRemarks(), entity::setRemarks);
        PartialUpdateUtil.updateIfNotNull(request.getImageUrl(), entity::setImageUrl);
        PartialUpdateUtil.updateIfNotNull(request.getModeOfTravel(), entity::setModeOfTravel);
        PartialUpdateUtil.updateIfNotNull(request.getKms(), entity::setKms);
        Expense updated = expenseRepo.save(entity);
        return mapToDTO(updated, null);
    }

    @Transactional
    public ExpenseResponse approveOrRejectExpense(Long expenseId, ExpenseStatus status) throws EntityNotFoundException, InvalidArgumentException, AppException {
        boolean isAdminOrSaleHead = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) ||
                userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());

        if (!isAdminOrSaleHead) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
        }
        if (status != ExpenseStatus.APPROVED && status != ExpenseStatus.REJECTED) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.invalid.argument.message", null));
        }
        Expense entity = expenseRepo.findByIdAndDeletedFalse(expenseId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        if (entity.getExpenseStatus() != ExpenseStatus.PENDING) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("expense.already.processed.message", null));
        }

        entity.setExpenseStatus(status);
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setUpdatedBy(userAuthProvider.getUser().getId());

        Expense updated = expenseRepo.save(entity);

        User expenseOwner = userRepo.findById(entity.getUserId()).orElse(null);
        return mapToDTO(updated, expenseOwner);
    }

    public List<ExpenseResponse> getAllExpenses(ExpenseStatus expenseStatus, Long userId) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        boolean isAdminOrSaleHead =
                userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) ||
                        userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());

        Long effectiveUserId;

        if (isAdminOrSaleHead) {
            effectiveUserId = userId;
        } else {
            if (userId != null && !userId.equals(user.getId())) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("global.invalid.argument.message", null));
            }
            effectiveUserId = user.getId();
        }

        List<Expense> expenses = expenseRepo.findAllWithFilters(effectiveUserId, expenseStatus);
        Set<Long> userIds = new HashSet<>();
        for (Expense expense : expenses) {
            userIds.add(expense.getUserId());
        }
        List<Long> userIdList = userIds.stream().toList();
        List<User> users = userRepo.findByIdInAndDeletedFalse(userIdList);
        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));
        return expenses.stream()
                .map(expense -> mapToDTO(expense, userMap.get(expense.getUserId())))
                .toList();
    }

    public ExpenseSummary getExpenseSummary() throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();

        boolean isAdminOrSaleHead =
                userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) ||
                        userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());

        Long effectiveUserId = isAdminOrSaleHead ? null : user.getId();

        List<Object[]> rows = expenseRepo.getExpenseSummary(effectiveUserId);

        BigDecimal pending = BigDecimal.ZERO;
        BigDecimal approved = BigDecimal.ZERO;

        for (Object[] row : rows) {
            if (row.length != 2) continue;
            ExpenseStatus status = (ExpenseStatus) row[0];
            BigDecimal amount = (BigDecimal) row[1];

            if (status == ExpenseStatus.PENDING) pending = amount;
            if (status == ExpenseStatus.APPROVED) approved = amount;
        }
        List<ExpenseResponse> expenseResponses = getAllExpenses(ExpenseStatus.PENDING, effectiveUserId).stream().collect(
                Collectors.collectingAndThen(
                        Collectors.groupingBy(
                                ExpenseResponse::getExpenseType,
                                Collectors.reducing(
                                        BigDecimal.ZERO,
                                        ExpenseResponse::getAmount,
                                        BigDecimal::add
                                )
                        ), map -> {
                            List<ExpenseResponse> summaries = new ArrayList<>();
                            for (Map.Entry<ExpenseType, BigDecimal> entry : map.entrySet()) {
                                ExpenseResponse summary = new ExpenseResponse();
                                summary.setExpenseType(entry.getKey());
                                summary.setAmount(entry.getValue());
                                summaries.add(summary);
                            }
                            return summaries;
                        }
                )
        );

        return ExpenseSummary.builder()
                .totalExpenses(pending.add(approved))
                .pendingReimbursement(pending)
                .reimbursed(approved)
                .expenses(expenseResponses)
                .build();
    }

}
