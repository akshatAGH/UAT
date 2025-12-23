/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.MonthlyGoalRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoal;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.service.setting.MillService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final MassagesUtil massagesUtil;
    private final MillService millService;
    private final ProductBagMappingRepo productBagMappingRepo;

    /**
     * getAllMonthlyGoals - Retrieves all monthly goals with pagination and optional filters.
     * For each sales executive, if monthly goal data exists, it maps the data;
     * otherwise, returns a response with null values but keeps monthOfYear and year.
     * Also includes previous month's target amount.
     *
     * @param page             The page number to retrieve (0-based).
     * @param size             The number of items per page.
     * @param salesExecutiveId Optional sales executive ID to filter.
     * @param monthOfYear      Optional month to filter.
     * @param year             Optional year to filter.
     * @return CustomResponseWithPage containing the list of monthly goals and pagination details.
     */
    public CustomResponseWithPage<List<MonthlyGoalResponse>, Object> getAllMonthlyGoals(Integer page, Integer size, Long salesExecutiveId,
                                                                                        Integer monthOfYear, Integer year) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();

        // Default to current month and year if not provided
        LocalDate now = LocalDate.now();
        int targetMonth = Objects.nonNull(monthOfYear) ? monthOfYear : now.getMonthValue();
        int targetYear = Objects.nonNull(year) ? year : now.getYear();

        // Calculate previous month and year
        int previousMonth = targetMonth == 1 ? 12 : targetMonth - 1;
        int previousYear = targetMonth == 1 ? targetYear - 1 : targetYear;

        // Get all sales executives based on user role
        Page<User> salesExecutivePage;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            salesExecutivePage = userRepo.findAllBaseOnRole(
                    Roles.SALE_MANAGER,
                    "",
                    pageable
            );
        } else {
            salesExecutivePage = userRepo.findAllBaseOnRole(
                    Roles.SALE_MANAGER,
                    "",
                    userAuthProvider.getUserDetails().getMills(),
                    pageable
            );
        }

        List<User> salesExecutives = salesExecutivePage.getContent();

        // Filter by salesExecutiveId if provided
        if (Objects.nonNull(salesExecutiveId)) {
            salesExecutives = salesExecutives.stream()
                    .filter(se -> se.getId().equals(salesExecutiveId))
                    .toList();
        }

        if (salesExecutives.isEmpty()) {
            return new CustomResponseWithPage<>(
                    new ArrayList<>(),
                    new Pagination(0, 0L, 0),
                    null
            );
        }

        List<Long> salesExecutiveIds = salesExecutives.stream().map(User::getId).toList();

        // Fetch current month goals for these sales executives
        List<MonthlyGoal> currentMonthGoals = monthlyGoalRepo
                .findAllBySalesExecutiveIdInAndMonthOfYearAndYearAndDeletedFalse(salesExecutiveIds, targetMonth, targetYear);

        // Fetch previous month goals for these sales executives
        List<MonthlyGoal> previousMonthGoals = monthlyGoalRepo
                .findAllBySalesExecutiveIdInAndMonthOfYearAndYearAndDeletedFalse(salesExecutiveIds, previousMonth, previousYear);

        // Create a map for quick lookup of current month goals by salesExecutiveId
        Map<Long, MonthlyGoal> currentGoalsMap = currentMonthGoals.stream()
                .collect(Collectors.toMap(MonthlyGoal::getSalesExecutiveId, Function.identity(), (a, b) -> a));

        // Create a map for quick lookup of previous month goals by salesExecutiveId
        Map<Long, MonthlyGoal> previousGoalsMap = previousMonthGoals.stream()
                .collect(Collectors.toMap(MonthlyGoal::getSalesExecutiveId, Function.identity(), (a, b) -> a));

        // Build response for each sales executive
        List<MonthlyGoalResponse> responses = salesExecutives.stream()
                .map(salesExecutive -> buildMonthlyGoalResponse(salesExecutive, currentGoalsMap, previousGoalsMap, targetMonth, targetYear))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(salesExecutivePage.getNumber(), salesExecutivePage.getTotalElements(), salesExecutivePage.getTotalPages()),
                null
        );
    }

    /**
     * getAllMonthlyGoalsByProduct - Retrieves all monthly goals with pagination and optional filters based on productBagMapping.
     * For each productBagMapping, if monthly goal data exists, it maps the data;
     * otherwise, returns a response with null values but keeps monthOfYear and year.
     * Also includes previous month's target amount.
     *
     * @param page                The page number to retrieve (0-based).
     * @param size                The number of items per page.
     * @param productBagMappingId Optional productBagMapping ID to filter.
     * @param monthOfYear         Optional month to filter.
     * @param year                Optional year to filter.
     * @return CustomResponseWithPage containing the list of monthly goals and pagination details.
     */
    public CustomResponseWithPage<List<MonthlyGoalResponse>, Object> getAllMonthlyGoalsByProduct(Integer page, Integer size, Long productBagMappingId,
                                                                                                 Integer monthOfYear, Integer year) {
        // Default to current month and year if not provided
        LocalDate now = LocalDate.now();
        int targetMonth = Objects.nonNull(monthOfYear) ? monthOfYear : now.getMonthValue();
        int targetYear = Objects.nonNull(year) ? year : now.getYear();

        // Calculate previous month and year
        int previousMonth = targetMonth == 1 ? 12 : targetMonth - 1;
        int previousYear = targetMonth == 1 ? targetYear - 1 : targetYear;

        // Get all productBagMappings
        List<com.upheadmanagment.millmitra.entity.settings.ProductBagMapping> productBagMappings =
                productBagMappingRepo.findAllByDeletedFalse();

        // Filter by productBagMappingId if provided
        if (Objects.nonNull(productBagMappingId)) {
            productBagMappings = productBagMappings.stream()
                    .filter(pbm -> pbm.getId().equals(productBagMappingId))
                    .toList();
        }

        // Apply pagination manually
        int totalElements = productBagMappings.size();
        int totalPages = 0;
        int currentPage = 0;

        if (Objects.nonNull(page) && Objects.nonNull(size) && size > 0) {
            totalPages = (int) Math.ceil((double) totalElements / size);
            currentPage = page;
            int fromIndex = page * size;
            int toIndex = Math.min(fromIndex + size, totalElements);
            if (fromIndex < totalElements) {
                productBagMappings = productBagMappings.subList(fromIndex, toIndex);
            } else {
                productBagMappings = new ArrayList<>();
            }
        }

        if (productBagMappings.isEmpty()) {
            return new CustomResponseWithPage<>(
                    new ArrayList<>(),
                    new Pagination(currentPage, totalElements, totalPages),
                    null
            );
        }

        List<Long> productBagMappingIds = productBagMappings.stream()
                .map(com.upheadmanagment.millmitra.entity.settings.ProductBagMapping::getId)
                .toList();

        // Fetch current month goals for these productBagMappings
        List<MonthlyGoal> currentMonthGoals = monthlyGoalRepo
                .findAllByProductBagMappingIdInAndMonthOfYearAndYearAndDeletedFalse(productBagMappingIds, targetMonth, targetYear);

        // Fetch previous month goals for these productBagMappings
        List<MonthlyGoal> previousMonthGoals = monthlyGoalRepo
                .findAllByProductBagMappingIdInAndMonthOfYearAndYearAndDeletedFalse(productBagMappingIds, previousMonth, previousYear);

        // Create a map for quick lookup of current month goals by productBagMappingId
        Map<Long, MonthlyGoal> currentGoalsMap = currentMonthGoals.stream()
                .collect(Collectors.toMap(MonthlyGoal::getProductBagMappingId, Function.identity(), (a, b) -> a));

        // Create a map for quick lookup of previous month goals by productBagMappingId
        Map<Long, MonthlyGoal> previousGoalsMap = previousMonthGoals.stream()
                .collect(Collectors.toMap(MonthlyGoal::getProductBagMappingId, Function.identity(), (a, b) -> a));

        // Build response for each productBagMapping
        List<MonthlyGoalResponse> responses = productBagMappings.stream()
                .map(productBagMapping -> buildMonthlyGoalResponseByProduct(productBagMapping, currentGoalsMap, previousGoalsMap, targetMonth, targetYear))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(currentPage, totalElements, totalPages),
                null
        );
    }

    /**
     * buildMonthlyGoalResponseByProduct - Builds a MonthlyGoalResponse for a productBagMapping.
     *
     * @param productBagMapping The productBagMapping entity.
     * @param currentGoalsMap   Map of current month goals by productBagMappingId.
     * @param previousGoalsMap  Map of previous month goals by productBagMappingId.
     * @param monthOfYear       The target month.
     * @param year              The target year.
     * @return MonthlyGoalResponse containing the goal details.
     */
    private MonthlyGoalResponse buildMonthlyGoalResponseByProduct(
            com.upheadmanagment.millmitra.entity.settings.ProductBagMapping productBagMapping,
            Map<Long, MonthlyGoal> currentGoalsMap,
            Map<Long, MonthlyGoal> previousGoalsMap,
            int monthOfYear, int year) {

        MonthlyGoal currentGoal = currentGoalsMap.get(productBagMapping.getId());
        MonthlyGoal previousGoal = previousGoalsMap.get(productBagMapping.getId());

        if (currentGoal != null) {
            // Goal exists - map all data
            MonthlyGoalResponse response = mapToDTO(currentGoal);
            response.setProductBagMapping(mapFromProductBagMapping(productBagMapping));
            response.setPreviousMonthTargetAmount(previousGoal != null ? previousGoal.getTargetAmount() : null);
            return response;
        } else {
            // Goal does not exist - return response with null values but keep monthOfYear and year
            return MonthlyGoalResponse.builder()
                    .salesExecutive(null)
                    .party(null)
                    .productBagMapping(mapFromProductBagMapping(productBagMapping))
                    .targetAmount(null)
                    .previousMonthTargetAmount(previousGoal != null ? previousGoal.getTargetAmount() : null)
                    .monthOfYear(monthOfYear)
                    .year(year)
                    .build();
        }
    }

    /**
     * buildMonthlyGoalResponse - Builds a MonthlyGoalResponse for a sales executive.
     *
     * @param salesExecutive   The sales executive user.
     * @param currentGoalsMap  Map of current month goals by salesExecutiveId.
     * @param previousGoalsMap Map of previous month goals by salesExecutiveId.
     * @param monthOfYear      The target month.
     * @param year             The target year.
     * @return MonthlyGoalResponse containing the goal details.
     */
    private MonthlyGoalResponse buildMonthlyGoalResponse(User salesExecutive, Map<Long, MonthlyGoal> currentGoalsMap,
                                                         Map<Long, MonthlyGoal> previousGoalsMap, int monthOfYear, int year) {
        MonthlyGoal currentGoal = currentGoalsMap.get(salesExecutive.getId());
        MonthlyGoal previousGoal = previousGoalsMap.get(salesExecutive.getId());

        // Map sales executive to UserDTO
        UserDTO salesExecutiveDTO = modelMapper.map(salesExecutive, UserDTO.class);
        salesExecutiveDTO.setMill(millRepo.findAllById(
                userMillRepo.findAllByUserIdAndDeletedFalse(salesExecutive.getId()).stream()
                        .map(UserMill::getMillId).toList()
        ).stream().map(millService::mapFromMillEntity).toList());
        salesExecutiveDTO.setRole(collectRoleBase(salesExecutive));

        if (currentGoal != null) {
            // Goal exists - map all data
            MonthlyGoalResponse response = mapToDTO(currentGoal);
            response.setSalesExecutive(salesExecutiveDTO);
            response.setPreviousMonthTargetAmount(previousGoal != null ? previousGoal.getTargetAmount() : null);
            return response;
        } else {
            // Goal does not exist - return response with null values but keep monthOfYear and year
            return MonthlyGoalResponse.builder()
                    .salesExecutive(salesExecutiveDTO)
                    .party(null)
                    .productBagMapping(null)
                    .targetAmount(null)
                    .previousMonthTargetAmount(previousGoal != null ? previousGoal.getTargetAmount() : null)
                    .monthOfYear(monthOfYear)
                    .year(year)
                    .build();
        }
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
     * updateMonthlyGoal - Batch updates monthly goals.
     * If id is null, creates a new entry (only one target per sales executive per month).
     * If id is provided, updates the existing entry.
     * If any error occurs during batch processing, skip that item and continue with the rest.
     *
     * @param requests List of MonthlyGoalRequest containing goal details.
     * @return List of MonthlyGoalResponse containing the processed goal details (successful ones only).
     */
    public List<MonthlyGoalResponse> updateMonthlyGoal(List<MonthlyGoalRequest> requests) {
        List<MonthlyGoalResponse> responses = new ArrayList<>();

        for (MonthlyGoalRequest request : requests) {
            try {
                MonthlyGoalResponse response = processMonthlyGoalRequest(request);
                if (response != null) {
                    responses.add(response);
                }
            } catch (Exception e) {
                // Log the error and skip this request
                log.warn("Error processing monthly goal request for salesExecutiveId: {}, monthOfYear: {}, year: {}. Error: {}",
                        request.getSalesExecutiveId(), request.getMonthOfYear(), request.getYear(), e.getMessage());
                // Continue with next request - don't revert
            }
        }

        return responses;
    }

    /**
     * processMonthlyGoalRequest - Processes a single monthly goal request.
     * If id is null, creates a new entry (checks for duplicate first).
     * If id is provided, updates the existing entry.
     *
     * @param request The MonthlyGoalRequest to process.
     * @return MonthlyGoalResponse containing the processed goal details.
     * @throws AppException If the monthly goal is not found when updating.
     */
    private MonthlyGoalResponse processMonthlyGoalRequest(MonthlyGoalRequest request) throws AppException {
        if (request.getId() == null) {
            // Create new - but check if sales executive already has a target for this month/year
            Optional<MonthlyGoal> existingGoal = monthlyGoalRepo
                    .findBySalesExecutiveIdAndMonthOfYearAndYearAndDeletedFalse(
                            request.getSalesExecutiveId(),
                            request.getMonthOfYear(),
                            request.getYear()
                    );

            if (existingGoal.isPresent()) {
                log.warn("Sales executive {} already has a target for month {} year {}. Skipping creation.",
                        request.getSalesExecutiveId(), request.getMonthOfYear(), request.getYear());
                return null; // Skip this request - duplicate entry
            }

            // Create new monthly goal using modelMapper
            MonthlyGoal monthlyGoal = modelMapper.map(request, MonthlyGoal.class);
            monthlyGoal.setDeleted(false);
            monthlyGoal = monthlyGoalRepo.save(monthlyGoal);
            return mapToDTO(monthlyGoal);
        } else {
            // Update existing
            MonthlyGoal monthlyGoal = monthlyGoalRepo.findByIdAndDeletedFalse(request.getId())
                    .orElseThrow(() -> {
                        log.error("MonthlyGoal with id {} not found when performing update", request.getId());
                        return new AppException(massagesUtil.languageProcess("global.monthlyGoal.notFound", null));
                    });

            PartialUpdateUtil.updateIfNotNull(request.getSalesExecutiveId(), monthlyGoal::setSalesExecutiveId);
            PartialUpdateUtil.updateIfNotNull(request.getPartyId(), monthlyGoal::setPartyId);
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
     * getAllMonthlyGoalsByParty - Retrieves all monthly goals with pagination and optional filters based on party.
     * For each party, if monthly goal data exists, it maps the data;
     * otherwise, returns a response with null values but keeps monthOfYear and year.
     * Also includes previous month's target amount.
     *
     * @param page        The page number to retrieve (0-based).
     * @param size        The number of items per page.
     * @param partyId     Optional party ID to filter.
     * @param monthOfYear Optional month to filter.
     * @param year        Optional year to filter.
     * @return CustomResponseWithPage containing the list of monthly goals and pagination details.
     */
    public CustomResponseWithPage<List<MonthlyGoalResponse>, Object> getAllMonthlyGoalsByParty(Integer page, Integer size, Long partyId,
                                                                                               Integer monthOfYear, Integer year) {
        // Default to current month and year if not provided
        LocalDate now = LocalDate.now();
        int targetMonth = Objects.nonNull(monthOfYear) ? monthOfYear : now.getMonthValue();
        int targetYear = Objects.nonNull(year) ? year : now.getYear();

        // Calculate previous month and year
        int previousMonth = targetMonth == 1 ? 12 : targetMonth - 1;
        int previousYear = targetMonth == 1 ? targetYear - 1 : targetYear;

        // Get all parties
        List<Party> parties =
                partyRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse();

        // Filter by partyId if provided
        if (Objects.nonNull(partyId)) {
            parties = parties.stream()
                    .filter(p -> p.getId().equals(partyId))
                    .toList();
        }

        // Apply pagination manually
        int totalElements = parties.size();
        int totalPages = 0;
        int currentPage = 0;

        if (Objects.nonNull(page) && Objects.nonNull(size) && size > 0) {
            totalPages = (int) Math.ceil((double) totalElements / size);
            currentPage = page;
            int fromIndex = page * size;
            int toIndex = Math.min(fromIndex + size, totalElements);
            if (fromIndex < totalElements) {
                parties = parties.subList(fromIndex, toIndex);
            } else {
                parties = new ArrayList<>();
            }
        }

        if (parties.isEmpty()) {
            return new CustomResponseWithPage<>(
                    new ArrayList<>(),
                    new Pagination(currentPage, totalElements, totalPages),
                    null
            );
        }

        List<Long> partyIds = parties.stream()
                .map(Party::getId)
                .toList();

        // Fetch current month goals for these parties
        List<MonthlyGoal> currentMonthGoals = monthlyGoalRepo
                .findAllByPartyIdInAndMonthOfYearAndYearAndDeletedFalse(partyIds, targetMonth, targetYear);

        // Fetch previous month goals for these parties
        List<MonthlyGoal> previousMonthGoals = monthlyGoalRepo
                .findAllByPartyIdInAndMonthOfYearAndYearAndDeletedFalse(partyIds, previousMonth, previousYear);

        // Create a map for quick lookup of current month goals by partyId
        Map<Long, MonthlyGoal> currentGoalsMap = currentMonthGoals.stream()
                .collect(Collectors.toMap(MonthlyGoal::getPartyId, Function.identity(), (a, b) -> a));

        // Create a map for quick lookup of previous month goals by partyId
        Map<Long, MonthlyGoal> previousGoalsMap = previousMonthGoals.stream()
                .collect(Collectors.toMap(MonthlyGoal::getPartyId, Function.identity(), (a, b) -> a));

        // Build response for each party
        List<MonthlyGoalResponse> responses = parties.stream()
                .map(party -> buildMonthlyGoalResponseByParty(party, currentGoalsMap, previousGoalsMap, targetMonth, targetYear))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(currentPage, totalElements, totalPages),
                null
        );
    }

    /**
     * buildMonthlyGoalResponseByParty - Builds a MonthlyGoalResponse for a party.
     *
     * @param party            The party entity.
     * @param currentGoalsMap  Map of current month goals by partyId.
     * @param previousGoalsMap Map of previous month goals by partyId.
     * @param monthOfYear      The target month.
     * @param year             The target year.
     * @return MonthlyGoalResponse containing the goal details.
     */
    private MonthlyGoalResponse buildMonthlyGoalResponseByParty(
            Party party,
            Map<Long, MonthlyGoal> currentGoalsMap,
            Map<Long, MonthlyGoal> previousGoalsMap,
            int monthOfYear, int year) {

        MonthlyGoal currentGoal = currentGoalsMap.get(party.getId());
        MonthlyGoal previousGoal = previousGoalsMap.get(party.getId());

        if (currentGoal != null) {
            // Goal exists - map all data
            MonthlyGoalResponse response = mapToDTO(currentGoal);
            response.setParty(mapFromPartyEntity(party));
            response.setPreviousMonthTargetAmount(previousGoal != null ? previousGoal.getTargetAmount() : null);
            return response;
        } else {
            // Goal does not exist - return response with null values but keep monthOfYear and year
            return MonthlyGoalResponse.builder()
                    .salesExecutive(null)
                    .party(mapFromPartyEntity(party))
                    .productBagMapping(null)
                    .targetAmount(null)
                    .previousMonthTargetAmount(previousGoal != null ? previousGoal.getTargetAmount() : null)
                    .monthOfYear(monthOfYear)
                    .year(year)
                    .build();
        }
    }
}
