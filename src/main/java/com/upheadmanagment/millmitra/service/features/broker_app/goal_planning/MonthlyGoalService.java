/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.MonthlyGoalRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalResponse;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoal;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.features.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * MonthlyGoalService - Service class for managing MonthlyGoal.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonthlyGoalService extends BrokerAppBaseService {

    private final MonthlyGoalRepo monthlyGoalRepo;
    private final UserRepo userRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final MassagesUtil massagesUtil;

    /**
     * getAllMonthlyGoals - Retrieves all monthly goals with pagination and optional filters.
     *
     * @param page             The page number to retrieve (0-based).
     * @param size             The number of items per page.
     * @param salesExecutiveId Optional sales executive ID to filter.
     * @param monthOfYear      Optional month to filter.
     * @param year             Optional year to filter.
     * @return ContainWithPageInformation containing the list of monthly goals and pagination details.
     */
    public ContainWithPageInformation getAllMonthlyGoals(Integer page, Integer size, Long salesExecutiveId,
                                                         Integer monthOfYear, Integer year) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<MonthlyGoal> monthlyGoalPage;

        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            monthlyGoalPage = monthlyGoalRepo.findAllByDeletedFalse(salesExecutiveId, monthOfYear, year, pageable);
        } else {
            monthlyGoalPage = monthlyGoalRepo.findAllByDeletedFalse(salesExecutiveId, monthOfYear, year, pageable);
        }

        List<MonthlyGoalResponse> responses = monthlyGoalPage.getContent().stream()
                .map(this::mapToDTO)
                .toList();

        return new ContainWithPageInformation(
                responses,
                new Pagination(monthlyGoalPage.getNumber(), monthlyGoalPage.getTotalElements(), monthlyGoalPage.getTotalPages())
        );
    }

    /**
     * createMonthlyGoal - Creates a new monthly goal.
     *
     * @param request The MonthlyGoalRequest containing goal details.
     * @return MonthlyGoalResponse containing the created goal details.
     */
    public MonthlyGoalResponse createMonthlyGoal(MonthlyGoalRequest request) {
        MonthlyGoal monthlyGoal = modelMapper.map(request, MonthlyGoal.class);
        monthlyGoal.setDeleted(false);
        monthlyGoal = monthlyGoalRepo.save(monthlyGoal);
        return mapToDTO(monthlyGoal);
    }

    /**
     * updateMonthlyGoal - Updates an existing monthly goal.
     *
     * @param request The MonthlyGoalRequest containing updated goal details.
     * @return MonthlyGoalResponse containing the updated goal details.
     * @throws AppException If the monthly goal is not found.
     */
    public MonthlyGoalResponse updateMonthlyGoal(MonthlyGoalRequest request) throws AppException {
        MonthlyGoal monthlyGoal = monthlyGoalRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> {
                    log.error("MonthlyGoal with id {} not found when performing update", request.getId());
                    return new AppException(massagesUtil.languageProcess("global.monthlyGoal.notFound", null));
                });

        PartialUpdateUtil.updateIfNotNull(request.getSalesExecutiveId(), monthlyGoal::setSalesExecutiveId);
        PartialUpdateUtil.updateIfNotNull(request.getProductBagMappingId(), monthlyGoal::setProductBagMappingId);
        PartialUpdateUtil.updateIfNotNull(request.getTargetAmount(), monthlyGoal::setTargetAmount);
        if (request.getMonthOfYear() > 0) {
            monthlyGoal.setMonthOfYear(request.getMonthOfYear());
        }
        if (request.getYear() > 0) {
            monthlyGoal.setYear(request.getYear());
        }

        monthlyGoal = monthlyGoalRepo.save(monthlyGoal);
        return mapToDTO(monthlyGoal);
    }

    /**
     * deleteMonthlyGoal - Soft deletes a monthly goal by ID.
     *
     * @param id The ID of the monthly goal to delete.
     * @return MonthlyGoalResponse containing the deleted goal details.
     * @throws AppException If the monthly goal is not found.
     */
    public MonthlyGoalResponse deleteMonthlyGoal(Long id) throws AppException {
        MonthlyGoal monthlyGoal = monthlyGoalRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.error("MonthlyGoal with id {} not found when performing delete", id);
                    return new AppException(massagesUtil.languageProcess("global.monthlyGoal.notFound", null));
                });

        monthlyGoal.setDeleted(true);
        monthlyGoal = monthlyGoalRepo.save(monthlyGoal);
        return mapToDTO(monthlyGoal);
    }

    /**
     * getMonthlyGoalById - Retrieves a monthly goal by ID.
     *
     * @param id The ID of the monthly goal to retrieve.
     * @return MonthlyGoalResponse containing the goal details.
     * @throws AppException If the monthly goal is not found.
     */
    public MonthlyGoalResponse getMonthlyGoalById(Long id) throws AppException {
        MonthlyGoal monthlyGoal = monthlyGoalRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.error("MonthlyGoal with id {} not found", id);
                    return new AppException(massagesUtil.languageProcess("global.monthlyGoal.notFound", null));
                });

        return mapToDTO(monthlyGoal);
    }

    /**
     * mapToDTO - Maps a MonthlyGoal entity to a DTO.
     *
     * @param monthlyGoal The MonthlyGoal entity to map.
     * @return MonthlyGoalResponse containing the mapped details.
     */
    private MonthlyGoalResponse mapToDTO(MonthlyGoal monthlyGoal) {
        if (monthlyGoal == null) {
            return null;
        }
        MonthlyGoalResponse response = MonthlyGoalResponse.builder()
                .targetAmount(monthlyGoal.getTargetAmount())
                .monthOfYear(monthlyGoal.getMonthOfYear())
                .year(monthlyGoal.getYear())
                .build();

        // Set base entity fields
        response.setId(monthlyGoal.getId());
        response.setCreatedAt(monthlyGoal.getCreatedAt());
        response.setUpdatedAt(monthlyGoal.getUpdatedAt());
        response.setCreatedBy(monthlyGoal.getCreatedBy());
        response.setUpdatedBy(monthlyGoal.getUpdatedBy());

        // Map salesExecutive from User entity
        if (monthlyGoal.getSalesExecutiveId() != null) {
            userRepo.findById(monthlyGoal.getSalesExecutiveId())
                    .ifPresent(user -> response.setSalesExecutive(mapFromUserEntity(user)));
        }

        // Map productBagMapping from ProductBagMapping entity
        if (monthlyGoal.getProductBagMappingId() != null) {
            productBagMappingRepo.findByIdAndDeletedFalse(monthlyGoal.getProductBagMappingId())
                    .ifPresent(productBagMapping -> response.setProductBagMapping(mapFromProductBagMapping(productBagMapping)));
        }

        return response;
    }
}
