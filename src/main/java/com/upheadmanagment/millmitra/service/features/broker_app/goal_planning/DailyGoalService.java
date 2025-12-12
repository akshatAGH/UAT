/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.DailyGoalProductRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.DailyGoalRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.DailyGoalProductResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.DailyGoalResponse;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.DailyGoal;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.DailyGoalProducts;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.DailyGoalProductsRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.DailyGoalRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * DailyGoalService - Service class for managing DailyGoal.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyGoalService extends BrokerAppBaseService {

    private final DailyGoalRepo dailyGoalRepo;
    private final DailyGoalProductsRepo dailyGoalProductsRepo;
    private final UserRepo userRepo;
    private final RoutesRepo routesRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final MassagesUtil massagesUtil;

    /**
     * getAllDailyGoals - Retrieves all daily goals with pagination and optional filters.
     *
     * @param page             The page number to retrieve (0-based).
     * @param size             The number of items per page.
     * @param salesExecutiveId Optional sales executive ID to filter.
     * @param goalDate         Optional specific date to filter.
     * @param startDate        Optional start date for range filtering.
     * @param endDate          Optional end date for range filtering.
     * @return ContainWithPageInformation containing the list of daily goals and pagination details.
     */
    public ContainWithPageInformation getAllDailyGoals(Integer page, Integer size, Long salesExecutiveId,
                                                       LocalDate goalDate, LocalDate startDate, LocalDate endDate) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<DailyGoal> dailyGoalPage;

        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            dailyGoalPage = dailyGoalRepo.findAllByDeletedFalse(salesExecutiveId, goalDate, startDate, endDate, pageable);
        } else {
            dailyGoalPage = dailyGoalRepo.findAllByDeletedFalse(salesExecutiveId, goalDate, startDate, endDate, pageable);
        }

        List<DailyGoalResponse> responses = dailyGoalPage.getContent().stream()
                .map(this::mapToDTO)
                .toList();

        return new ContainWithPageInformation(
                responses,
                new Pagination(dailyGoalPage.getNumber(), dailyGoalPage.getTotalElements(), dailyGoalPage.getTotalPages())
        );
    }

    /**
     * createDailyGoal - Creates a new daily goal with products.
     *
     * @param request The DailyGoalRequest containing goal details.
     * @return DailyGoalResponse containing the created goal details.
     */
    @Transactional
    public DailyGoalResponse createDailyGoal(DailyGoalRequest request) {
        DailyGoal dailyGoal = DailyGoal.builder()
                .salesExecutiveId(request.getSalesExecutiveId())
                .targetAmount(request.getTargetAmount())
                .goalDate(request.getGoalDate())
                .build();
        dailyGoal.setDeleted(false);

        // Save the daily goal first
        dailyGoal = dailyGoalRepo.save(dailyGoal);

        // Create and save products
        if (request.getProducts() != null && !request.getProducts().isEmpty()) {
            List<DailyGoalProducts> products = new ArrayList<>();
            for (DailyGoalProductRequest productRequest : request.getProducts()) {
                DailyGoalProducts product = DailyGoalProducts.builder()
                        .dailyGoal(dailyGoal)
                        .productBagMappingId(productRequest.getProductBagMappingId())
                        .quantity(productRequest.getQuantity())
                        .build();
                product.setDeleted(false);
                products.add(product);
            }
            dailyGoalProductsRepo.saveAll(products);
            dailyGoal.setProducts(products);
        }

        return mapToDTO(dailyGoal);
    }

    /**
     * updateDailyGoal - Updates an existing daily goal.
     *
     * @param request The DailyGoalRequest containing updated goal details.
     * @return DailyGoalResponse containing the updated goal details.
     * @throws AppException If the daily goal is not found.
     */
    @Transactional
    public DailyGoalResponse updateDailyGoal(DailyGoalRequest request) throws AppException {
        DailyGoal dailyGoal = dailyGoalRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> {
                    log.error("DailyGoal with id {} not found when performing update", request.getId());
                    return new AppException(massagesUtil.languageProcess("global.dailyGoal.notFound", null));
                });

        PartialUpdateUtil.updateIfNotNull(request.getSalesExecutiveId(), dailyGoal::setSalesExecutiveId);
        PartialUpdateUtil.updateIfNotNull(request.getRouteId(), dailyGoal::setRouteId);
        PartialUpdateUtil.updateIfNotNull(request.getTargetAmount(), dailyGoal::setTargetAmount);
        PartialUpdateUtil.updateIfNotNull(request.getGoalDate(), dailyGoal::setGoalDate);

        // Update products if provided
        if (request.getProducts() != null) {
            // Clear existing products
            if (dailyGoal.getProducts() != null) {
                dailyGoal.getProducts().clear();
            } else {
                dailyGoal.setProducts(new ArrayList<>());
            }

            // Add new products
            for (DailyGoalProductRequest productRequest : request.getProducts()) {
                DailyGoalProducts product = DailyGoalProducts.builder()
                        .dailyGoal(dailyGoal)
                        .productBagMappingId(productRequest.getProductBagMappingId())
                        .quantity(productRequest.getQuantity())
                        .build();
                product.setDeleted(false);
                dailyGoal.getProducts().add(product);
            }
        }

        dailyGoal = dailyGoalRepo.save(dailyGoal);
        return mapToDTO(dailyGoal);
    }

    /**
     * deleteDailyGoal - Soft deletes a daily goal by ID.
     *
     * @param id The ID of the daily goal to delete.
     * @return DailyGoalResponse containing the deleted goal details.
     * @throws AppException If the daily goal is not found.
     */
    @Transactional
    public DailyGoalResponse deleteDailyGoal(Long id) throws AppException {
        DailyGoal dailyGoal = dailyGoalRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.error("DailyGoal with id {} not found when performing delete", id);
                    return new AppException(massagesUtil.languageProcess("global.dailyGoal.notFound", null));
                });

        dailyGoal.setDeleted(true);
        // Also soft delete associated products
        if (dailyGoal.getProducts() != null) {
            dailyGoal.getProducts().forEach(product -> product.setDeleted(true));
        }
        dailyGoal = dailyGoalRepo.save(dailyGoal);
        return mapToDTO(dailyGoal);
    }

    /**
     * getDailyGoalById - Retrieves a daily goal by ID.
     *
     * @param id The ID of the daily goal to retrieve.
     * @return DailyGoalResponse containing the goal details.
     * @throws AppException If the daily goal is not found.
     */
    public DailyGoalResponse getDailyGoalById(Long id) throws AppException {
        DailyGoal dailyGoal = dailyGoalRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.error("DailyGoal with id {} not found", id);
                    return new AppException(massagesUtil.languageProcess("global.dailyGoal.notFound", null));
                });

        return mapToDTO(dailyGoal);
    }

    /**
     * mapToDTO - Maps a DailyGoal entity to a DTO.
     *
     * @param dailyGoal The DailyGoal entity to map.
     * @return DailyGoalResponse containing the mapped details.
     */
    private DailyGoalResponse mapToDTO(DailyGoal dailyGoal) {
        if (dailyGoal == null) {
            return null;
        }
        DailyGoalResponse response = DailyGoalResponse.builder()
                .targetAmount(dailyGoal.getTargetAmount())
                .goalDate(dailyGoal.getGoalDate())
                .build();

        // Set base entity fields
        response.setId(dailyGoal.getId());
        response.setCreatedAt(dailyGoal.getCreatedAt());
        response.setUpdatedAt(dailyGoal.getUpdatedAt());
        response.setCreatedBy(dailyGoal.getCreatedBy());
        response.setUpdatedBy(dailyGoal.getUpdatedBy());

        // Map salesExecutive from User entity
        if (dailyGoal.getSalesExecutiveId() != null) {
            userRepo.findById(dailyGoal.getSalesExecutiveId())
                    .ifPresent(user -> response.setSalesExecutive(mapFromUserEntity(user)));
        }

        // Map route from Routes entity
        if (dailyGoal.getRouteId() != null) {
            routesRepo.findByIdAndDeletedFalse(dailyGoal.getRouteId())
                    .ifPresent(route -> response.setRoute(mapToDTO(route)));
        }

        // Map products
        if (dailyGoal.getProducts() != null) {
            List<DailyGoalProductResponse> productResponses = dailyGoal.getProducts().stream()
                    .filter(p -> !p.isDeleted())
                    .map(this::mapProductToDTO)
                    .toList();
            response.setProducts(productResponses);
        }

        return response;
    }

    /**
     * mapProductToDTO - Maps a DailyGoalProducts entity to a DTO.
     *
     * @param product The DailyGoalProducts entity to map.
     * @return DailyGoalProductResponse containing the mapped details.
     */
    private DailyGoalProductResponse mapProductToDTO(DailyGoalProducts product) {
        if (product == null) {
            return null;
        }
        DailyGoalProductResponse response = DailyGoalProductResponse.builder()
                .quantity(product.getQuantity())
                .build();

        // Set base entity fields
        response.setId(product.getId());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());
        response.setCreatedBy(product.getCreatedBy());
        response.setUpdatedBy(product.getUpdatedBy());

        // Set dailyGoalId
        if (product.getDailyGoal() != null) {
            response.setDailyGoalId(product.getDailyGoal().getId());
        }

        // Map productBagMapping from ProductBagMapping entity
        if (product.getProductBagMappingId() != null) {
            productBagMappingRepo.findByIdAndDeletedFalse(product.getProductBagMappingId())
                    .ifPresent(pbm -> response.setProductBagMapping(mapFromProductBagMapping(pbm)));
        }

        return response;
    }
}
