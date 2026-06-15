/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.plan;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.plan.MarketPlanRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.plan.MarketPlanResponse;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.features.broker_app.plan.MarketPlan;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.plan.MarketPlanRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@Service
@RequiredArgsConstructor
public class MarketPlanService extends BrokerAppBaseService {
    
    private final MarketPlanRepo marketPlanRepo;

    /**
     * Create a new market plan
     */
    @Transactional
    public MarketPlanResponse createPlan(MarketPlanRequest request) throws InvalidArgumentException, AppException {
        User user = userAuthProvider.getUser();

        MarketPlan entity = modelMapper.map(request, MarketPlan.class);
        entity.setDeleted(false);
        entity.setId(null); // Ensure it's a new entity

        MarketPlan saved = marketPlanRepo.save(entity);
        log.info("Market plan created with ID: {}", saved.getId());

        return mapToDTO(saved, user);
    }

    /**
     * Update an existing market plan
     */
    @Transactional
    public MarketPlanResponse updatePlan(MarketPlanRequest request) throws EntityNotFoundException, InvalidArgumentException {
        if (request.getId() == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

        MarketPlan entity = marketPlanRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));

        PartialUpdateUtil.updateIfNotNull(request.getUserId(), entity::setUserId);
        PartialUpdateUtil.updateIfNotNull(request.getRouteId(), entity::setRouteId);
        PartialUpdateUtil.updateIfNotNull(request.getPlannedDate(), entity::setPlannedDate);
        PartialUpdateUtil.updateIfNotNull(request.getAssociatedTrader(), entity::setAssociatedTrader);
        PartialUpdateUtil.updateIfNotNull(request.getRetailerCount(), entity::setRetailerCount);

        MarketPlan updated = marketPlanRepo.save(entity);
        log.info("Market plan updated with ID: {}", updated.getId());

        return mapToDTO(updated, null);
    }

    /**
     * Delete a market plan (soft delete)
     */
    @Transactional
    public void deletePlan(Long planId) throws EntityNotFoundException {
        MarketPlan entity = marketPlanRepo.findByIdAndDeletedFalse(planId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));

        entity.setDeleted(true);
        marketPlanRepo.save(entity);
        log.info("Market plan soft deleted with ID: {}", planId);
    }

    /**
     * Get a single market plan by ID
     */
    public MarketPlanResponse getPlanById(Long planId) throws EntityNotFoundException {
        MarketPlan entity = marketPlanRepo.findByIdAndDeletedFalse(planId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));

        return mapToDTO(entity, null);
    }

    /**
     * Get all market plans for the current user
     */
    public List<MarketPlanResponse> getAllPlansForUser() throws InvalidArgumentException, AppException {
        User user = userAuthProvider.getUser();
        List<MarketPlan> plans = marketPlanRepo.findAllByUserIdAndDeletedFalse(user.getId());

        return plans.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all market plans for a specific user (for admin)
     */
    public List<MarketPlanResponse> getAllPlansForUser(Long userId) throws InvalidArgumentException, AppException {
        List<MarketPlan> plans = marketPlanRepo.findAllByUserIdAndDeletedFalse(userId);

        return plans.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all market plans
     */
    public List<MarketPlanResponse> getAllPlans() {
        List<MarketPlan> plans = marketPlanRepo.findAllByDeletedFalse();

        return plans.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get market plans by route ID
     */
    public List<MarketPlanResponse> getPlansByRoute(Long routeId) throws EntityNotFoundException {
        List<MarketPlan> plans = marketPlanRepo.findByRouteIdAndDeletedFalse(routeId);

        if (plans.isEmpty()) {
            log.warn("No market plans found for route ID: {}", routeId);
        }

        return plans.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get market plans by date range for the current user
     */
    public List<MarketPlanResponse> getPlansByDateRange(LocalDate startDate, LocalDate endDate) throws InvalidArgumentException, AppException {
        User user = userAuthProvider.getUser();

        if (startDate.isAfter(endDate)) {
            throw new InvalidArgumentException("Start date must be before end date");
        }

        List<MarketPlan> plans = marketPlanRepo.findByUserIdAndDateRange(user.getId(), startDate, endDate);

        return plans.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get market plans by trader/distributor ID
     */
    public List<MarketPlanResponse> getPlansByTrader(Long traderId) {
        List<MarketPlan> plans = marketPlanRepo.findByAssociatedTraderAndDeletedFalse(traderId);

        return plans.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }


}

