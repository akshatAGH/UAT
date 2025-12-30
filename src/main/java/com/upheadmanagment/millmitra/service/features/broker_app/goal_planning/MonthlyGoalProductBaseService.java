/*
 * Copyright (c) Uphead Management 2025. All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.MonthlyGoalProductBaseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalProductBaseResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoal;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoalProductBase;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalProductBaseRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * MonthlyGoalProductBaseService - Service class for managing MonthlyGoalProductBase.
 *
 * @author SUNIT MAL
 * @since 12-29-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonthlyGoalProductBaseService extends BrokerAppBaseService {

    private final MonthlyGoalProductBaseRepo monthlyGoalProductBaseRepo;
    private final MonthlyGoalRepo monthlyGoalRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final MassagesUtil massagesUtil;

    /**
     * Retrieves all monthly goal products grouped by product.
     */
    public CustomResponseWithPage<List<MonthlyGoalProductBaseResponse>, Object>
    getAllMonthlyGoalProductsByProduct(
            Integer page,
            Integer size,
            Long productBagMappingId,
            Integer monthOfYear,
            Integer year
    ) {

        LocalDate now = LocalDate.now();
        int targetMonth = Objects.nonNull(monthOfYear) ? monthOfYear : now.getMonthValue();
        int targetYear = Objects.nonNull(year) ? year : now.getYear();

        int previousMonth = targetMonth == 1 ? 12 : targetMonth - 1;
        int previousYear = targetMonth == 1 ? targetYear - 1 : targetYear;

        List<ProductBagMapping> productBagMappings =
                productBagMappingRepo.findAllByDeletedFalse();

        if (Objects.nonNull(productBagMappingId)) {
            productBagMappings = productBagMappings.stream()
                    .filter(pbm -> pbm.getId().equals(productBagMappingId))
                    .toList();
        }

        int totalElements = productBagMappings.size();
        int totalPages = 0;
        int currentPage = 0;

        if (Objects.nonNull(page) && Objects.nonNull(size) && size > 0) {
            totalPages = (int) Math.ceil((double) totalElements / size);
            currentPage = page;

            int fromIndex = page * size;
            int toIndex = Math.min(fromIndex + size, totalElements);

            productBagMappings = fromIndex < totalElements
                    ? productBagMappings.subList(fromIndex, toIndex)
                    : new ArrayList<>();
        }

        if (productBagMappings.isEmpty()) {
            return new CustomResponseWithPage<>(
                    new ArrayList<>(),
                    new Pagination(currentPage, totalElements, totalPages),
                    null
            );
        }

        List<Long> productBagMappingIds = productBagMappings.stream()
                .map(ProductBagMapping::getId)
                .toList();

        List<MonthlyGoal> monthlyGoals =
                monthlyGoalRepo.findAllByMonthOfYearAndYearAndDeletedFalse(targetMonth, targetYear);

        List<MonthlyGoal> previousMonthlyGoals =
                monthlyGoalRepo.findAllByMonthOfYearAndYearAndDeletedFalse(previousMonth, previousYear);

        List<Long> monthlyGoalIds = monthlyGoals.stream()
                .map(MonthlyGoal::getId)
                .toList();

        List<Long> previousMonthlyGoalIds = previousMonthlyGoals.stream()
                .map(MonthlyGoal::getId)
                .toList();

        List<MonthlyGoalProductBase> currentMonthProductGoals =
                monthlyGoalProductBaseRepo.findAllByProductBagMappingIdInAndDeletedFalse(productBagMappingIds)
                        .stream()
                        .filter(pg -> monthlyGoalIds.contains(pg.getMonthlyGoalId()))
                        .toList();

        List<MonthlyGoalProductBase> previousMonthProductGoals =
                monthlyGoalProductBaseRepo.findAllByProductBagMappingIdInAndDeletedFalse(productBagMappingIds)
                        .stream()
                        .filter(pg -> previousMonthlyGoalIds.contains(pg.getMonthlyGoalId()))
                        .toList();

        Map<Long, MonthlyGoalProductBase> currentGoalsMap =
                currentMonthProductGoals.stream()
                        .collect(Collectors.toMap(
                                MonthlyGoalProductBase::getProductBagMappingId,
                                Function.identity(),
                                (a, b) -> a
                        ));

        Map<Long, MonthlyGoalProductBase> previousGoalsMap =
                previousMonthProductGoals.stream()
                        .collect(Collectors.toMap(
                                MonthlyGoalProductBase::getProductBagMappingId,
                                Function.identity(),
                                (a, b) -> a
                        ));

        List<MonthlyGoalProductBaseResponse> responses = productBagMappings.stream()
                .map(pbm -> buildMonthlyGoalProductBaseResponse(pbm, currentGoalsMap, previousGoalsMap))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(currentPage, totalElements, totalPages),
                null
        );
    }

    private MonthlyGoalProductBaseResponse buildMonthlyGoalProductBaseResponse(
            ProductBagMapping productBagMapping,
            Map<Long, MonthlyGoalProductBase> currentGoalsMap,
            Map<Long, MonthlyGoalProductBase> previousGoalsMap
    ) {

        MonthlyGoalProductBase currentGoal =
                currentGoalsMap.get(productBagMapping.getId());
        MonthlyGoalProductBase previousGoal =
                previousGoalsMap.get(productBagMapping.getId());

        if (currentGoal != null) {
            MonthlyGoalProductBaseResponse response = mapToDTO(currentGoal);
            response.setProductBagMapping(mapFromProductBagMapping(productBagMapping));
            response.setPreviousMonthTargetAmount(
                    previousGoal != null ? previousGoal.getTargetAmount() : null
            );
            return response;
        }

        return MonthlyGoalProductBaseResponse.builder()
                .monthlyGoalId(null)
                .productBagMapping(mapFromProductBagMapping(productBagMapping))
                .targetAmount(null)
                .previousMonthTargetAmount(
                        previousGoal != null ? previousGoal.getTargetAmount() : null
                )
                .build();
    }

    public MonthlyGoalProductBaseResponse createMonthlyGoalProductBase(
            MonthlyGoalProductBaseRequest request
    ) throws AppException {

        monthlyGoalRepo.findByIdAndDeletedFalse(request.getMonthlyGoalId())
                .orElseThrow(() -> new AppException(
                        massagesUtil.languageProcess("global.monthlyGoal.notFound", null)
                ));

        MonthlyGoalProductBase entity =
                modelMapper.map(request, MonthlyGoalProductBase.class);

        entity.setDeleted(false);
        return mapToDTO(monthlyGoalProductBaseRepo.save(entity));
    }

    public List<MonthlyGoalProductBaseResponse> updateMonthlyGoalProductBase(
            List<MonthlyGoalProductBaseRequest> requests
    ) {

        List<MonthlyGoalProductBaseResponse> responses = new ArrayList<>();

        for (MonthlyGoalProductBaseRequest request : requests) {
            try {
                MonthlyGoalProductBaseResponse response =
                        processMonthlyGoalProductBaseRequest(request);
                if (response != null) {
                    responses.add(response);
                }
            } catch (Exception e) {
                log.warn(
                        "Error processing monthlyGoalId={}, productBagMappingId={}",
                        request.getMonthlyGoalId(),
                        request.getProductBagMappingId(),
                        e
                );
            }
        }
        return responses;
    }

    private MonthlyGoalProductBaseResponse processMonthlyGoalProductBaseRequest(
            MonthlyGoalProductBaseRequest request
    ) throws AppException {

        if (request.getId() == null) {

            Optional<MonthlyGoalProductBase> existing =
                    monthlyGoalProductBaseRepo
                            .findByMonthlyGoalIdAndProductBagMappingIdAndDeletedFalse(
                                    request.getMonthlyGoalId(),
                                    request.getProductBagMappingId()
                            );

            if (existing.isPresent()) {
                return null;
            }

            monthlyGoalRepo.findByIdAndDeletedFalse(request.getMonthlyGoalId())
                    .orElseThrow(() -> new AppException(
                            massagesUtil.languageProcess("global.monthlyGoal.notFound", null)
                    ));

            MonthlyGoalProductBase entity =
                    modelMapper.map(request, MonthlyGoalProductBase.class);
            entity.setDeleted(false);

            return mapToDTO(monthlyGoalProductBaseRepo.save(entity));
        }

        MonthlyGoalProductBase entity =
                monthlyGoalProductBaseRepo.findByIdAndDeletedFalse(request.getId())
                        .orElseThrow(() -> new AppException(
                                massagesUtil.languageProcess(
                                        "global.monthlyGoalProductBase.notFound",
                                        null
                                )
                        ));

        PartialUpdateUtil.updateIfNotNull(
                request.getMonthlyGoalId(),
                entity::setMonthlyGoalId
        );
        PartialUpdateUtil.updateIfNotNull(
                request.getProductBagMappingId(),
                entity::setProductBagMappingId
        );
        PartialUpdateUtil.updateIfNotNull(
                request.getTargetAmount(),
                entity::setTargetAmount
        );

        return mapToDTO(monthlyGoalProductBaseRepo.save(entity));
    }

    public MonthlyGoalProductBaseResponse deleteMonthlyGoalProductBase(Long id)
            throws AppException {

        MonthlyGoalProductBase entity =
                monthlyGoalProductBaseRepo.findByIdAndDeletedFalse(id)
                        .orElseThrow(() -> new AppException(
                                massagesUtil.languageProcess(
                                        "global.monthlyGoalProductBase.notFound",
                                        null
                                )
                        ));

        entity.setDeleted(true);
        return mapToDTO(monthlyGoalProductBaseRepo.save(entity));
    }

    public MonthlyGoalProductBaseResponse getMonthlyGoalProductBaseById(Long id)
            throws AppException {

        MonthlyGoalProductBase entity =
                monthlyGoalProductBaseRepo.findByIdAndDeletedFalse(id)
                        .orElseThrow(() -> new AppException(
                                massagesUtil.languageProcess(
                                        "global.monthlyGoalProductBase.notFound",
                                        null
                                )
                        ));

        return mapToDTO(entity);
    }

    public List<MonthlyGoalProductBaseResponse>
    getAllMonthlyGoalProductsByMonthlyGoal(Long monthlyGoalId)
            throws AppException {

        monthlyGoalRepo.findByIdAndDeletedFalse(monthlyGoalId)
                .orElseThrow(() -> new AppException(
                        massagesUtil.languageProcess("global.monthlyGoal.notFound", null)
                ));

        return monthlyGoalProductBaseRepo
                .findAllByMonthlyGoalIdAndDeletedFalse(monthlyGoalId)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }
}
