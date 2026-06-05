/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.features.broker_app.re_assign;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign.VisitRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.UserVisitResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.VisitResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.VisitSummaryResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.auth.Role;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserRoles;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.features.VisitPartyType;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.OrderRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.VisitRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.spec.OrderSpecification;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service class for managing Visit entities.
 * Provides methods to create, update, retrieve, and delete Visit records.
 */
@Service
@RequiredArgsConstructor
public class VisitService extends BrokerAppBaseService {

    private final VisitRepo visitRepo;
    private final OrderRepo orderRepo;
    private final RoutesRepo routesRepo;

    public VisitResponse createVisit(VisitRequest request) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();

        if (request.getVisitToType().equals(VisitPartyType.BROKER))
            request.setVisitToType(VisitPartyType.RETAILER);

        // Validate route if provided
        if (request.getRouteId() != null && routesRepo.findByIdAndDeletedFalse(request.getRouteId()).isEmpty()) {
            throw new AppException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        // Only fetch customer if visitToType is DISTRIBUTOR or TRADER
        Customer customer = null;
        if (request.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                request.getVisitToType() == VisitPartyType.TRADER) {
            customer = customerRepo.findByIdAndDeletedFalse(request.getVisitTo())
                    .orElseThrow(() -> new AppException("Customer not found"));
        }

        Visit visit;

        // VISIT START
        if (request.getId() == null) {
            visit = modelMapper.map(request, Visit.class);
            visit.setUserId(user.getId());
            visit.setDeleted(false);
            visit.setVisitStatus(VisitStatus.PENDING);
        }
        // VISIT END / REVISIT
        else {
            visit = visitRepo.findById(request.getId())
                    .orElseThrow(() -> new AppException("Visit not found"));

            // VALIDATION HERE
            validateVisitTimings(visit, request);

            visit.setVisitEnd(request.getVisitEnd());
            visit.setVisitStatus(request.getVisitStatus());

            if (request.getVisitStatus() == VisitStatus.REVISIT_SCHEDULED) {
                visit.setReVisitDate(request.getReVisitDate());
            }
        }

        Visit saved = visitRepo.save(visit);
        return mapToDTO(saved, user, customer);
    }

    public VisitResponse createVisitViaSealsHead(VisitRequest request) throws AppException, InvalidArgumentException {
        User currentUser = userAuthProvider.getUser();

        if (request.getVisitToType().equals(VisitPartyType.BROKER))
            request.setVisitToType(VisitPartyType.RETAILER);

        // Validate route if provided
        if (request.getRouteId() != null && routesRepo.findByIdAndDeletedFalse(request.getRouteId()).isEmpty()) {
            throw new AppException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        // Only fetch customer if visitToType is DISTRIBUTOR or TRADER
        Customer customer = null;
        if (request.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                request.getVisitToType() == VisitPartyType.TRADER) {
            customer = customerRepo.findByIdAndDeletedFalse(request.getVisitTo())
                    .orElseThrow(() -> new AppException("Customer not found"));
        }

        Visit visit;

        // VISIT START
        if (request.getId() == null) {
            visit = modelMapper.map(request, Visit.class);
            // If a userId is passed, only allow assignment when caller is SALE_HEAD and the target is SALE_MANAGER
            if (request.getUserId() != null) {
                boolean isSaleHead = userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());
                boolean isAssigningToSaleManager = roleRepo.findAllById(userRolesRepo.findAllByUserIdAndDeletedFalse(request.getUserId()).stream().map(UserRoles::getRoleId).toList()).stream().map(
                        Role::getRoleName
                ).toList().contains(Roles.SALE_MANAGER);
                if (!isSaleHead) {
                    throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
                }
                if (!isAssigningToSaleManager) {
                    throw new InvalidArgumentException("Assigned user must have role SALE_MANAGER");
                }
                visit.setUserId(request.getUserId());
            } else {
                // default to current user if no userId provided
                visit.setUserId(currentUser.getId());
            }
            visit.setDeleted(false);
            visit.setVisitStatus(VisitStatus.PENDING);
        }
        // VISIT END / REVISIT
        else {
            visit = visitRepo.findById(request.getId())
                    .orElseThrow(() -> new AppException("Visit not found"));

            // VALIDATION HERE
            validateVisitTimings(visit, request);

            visit.setVisitEnd(request.getVisitEnd());
            visit.setVisitStatus(request.getVisitStatus());

            if (request.getVisitStatus() == VisitStatus.REVISIT_SCHEDULED) {
                visit.setReVisitDate(request.getReVisitDate());
            }
        }

        Visit saved = visitRepo.save(visit);
        User responseUser = userRepo.findById(saved.getUserId()).orElse(User.builder().build());
        return mapToDTO(saved, responseUser, customer);
    }

    public VisitResponse updateVisit(VisitRequest request) throws AppException, InvalidArgumentException {
        Visit existing = visitRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));

        // Only SALE_HEAD can update a visit
//        boolean isSaleHead = userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());
//        if (!isSaleHead) {
//            throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
//        }

        // Validate route if provided
        if (request.getRouteId() != null && routesRepo.findByIdAndDeletedFalse(request.getRouteId()).isEmpty()) {
            throw new AppException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        // Partial updates
        PartialUpdateUtil.updateIfNotNull(request.getVisitTo(), existing::setVisitTo);
        PartialUpdateUtil.updateIfNotNull(request.getVisitToType(), existing::setVisitToType);
        PartialUpdateUtil.updateIfNotNull(request.getVisitLocation(), existing::setVisitLocation);
        PartialUpdateUtil.updateIfNotNull(request.getVisitStart(), existing::setVisitStart);
        PartialUpdateUtil.updateIfNotNull(request.getVisitEnd(), existing::setVisitEnd);
        PartialUpdateUtil.updateIfNotNull(request.getReVisitDate(), existing::setReVisitDate);
        PartialUpdateUtil.updateIfNotNull(request.getVisitStatus(), existing::setVisitStatus);
        PartialUpdateUtil.updateIfNotNull(request.getRouteId(), existing::setRouteId);

        Visit updated = visitRepo.save(existing);
        return mapToDTO(updated, null, null);
    }

    public VisitResponse getVisitById(Long id) throws AppException {
        Visit visit = visitRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
        User user = userRepo.findById(visit.getUserId())
                .orElseThrow(() -> new AppException("User not found"));

        // Only fetch customer if visitToType is DISTRIBUTOR or TRADER
        Customer customer = null;
        if (visit.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                visit.getVisitToType() == VisitPartyType.TRADER) {
            customer = customerRepo.findByIdAndDeletedFalse(visit.getVisitTo()).orElse(null);
        }

        return mapToDTO(visit, user, customer);
    }

    public VisitResponse deleteVisit(Long id) throws AppException, InvalidArgumentException {
        Visit visit = visitRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));

        // Only SALE_HEAD can delete a visit
        boolean isSaleHead = userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());
        if (!isSaleHead) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
        }

        visit.setDeleted(true);
        Visit deleted = visitRepo.save(visit);
        return mapToDTO(deleted, null, null);
    }

    public CustomResponseWithPage<List<VisitResponse>, HashMap<String, Integer>> getAllVisits(
            Integer page,
            Integer size,
            Long userId,
            LocalDate visitDate,
            List<String> statuses,
            Long millId) throws AppException, InvalidArgumentException, JsonProcessingException {

        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        String statusJson = (statuses != null && !statuses.isEmpty()) ? objectMapper.writeValueAsString(statuses) : null;
        Page<Visit> visitPage;

        Set<Long> visitIdsWithOrders = orderRepo.findAll(
                        OrderSpecification.collectVisitId(
                                visitDate != null ? visitDate.atStartOfDay() : null,
                                visitDate != null ? visitDate.plusDays(1).atStartOfDay() : null
                        ))
                .stream()
                .map(Order::getVisitId)
                .collect(Collectors.toSet());

        Long effectiveUserId;
        List<Long> millIds;
        boolean isAll = false;
        boolean isAllMills = false;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            effectiveUserId = userId;
            millIds = millId != null ? List.of(millId) : null;
            isAll = true;
            isAllMills = true;
        } else if (userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name())) {
            effectiveUserId = userId;
            millIds = userAuthProvider.getUserDetails().getMills();
            isAll = true;
        } else {
            effectiveUserId = userAuthProvider.getUser().getId();
            millIds = userAuthProvider.getUserDetails().getMills();
        }

        String millIdsJson = null;
        if (isAllMills) {
            if (millIds != null)
                millIdsJson = objectMapper.writeValueAsString(millIds);
        } else {
            millIdsJson = objectMapper.writeValueAsString(Objects.requireNonNullElseGet(millIds, List::of));
        }

//        if (isAll)
//            visitPage = visitRepo.findAllByFilter(effectiveUserId, visitDate, statusJson, millIdsJson, pageable);
//        else
        visitPage = visitRepo.findAllByFilter(effectiveUserId, visitDate, statusJson, millIdsJson, pageable);
//            visitPage = visitRepo.findAllByFilter(effectiveUserId, visitDate, millIdsJson, pageable);

        // Get all visits from the page
        List<Visit> visits = visitPage.getContent();

        // Extract unique user IDs in O(n) time
        Set<Long> userIds = new HashSet<>();
        Set<Long> partyIds = new HashSet<>();
        for (Visit visit : visits) {
            userIds.add(visit.getUserId());
            if (visit.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                    visit.getVisitToType() == VisitPartyType.TRADER) {
                partyIds.add(visit.getVisitTo());
            }
        }

        List<Long> userIdList = userIds.stream().toList();
        List<Long> partyIdList = partyIds.stream().toList();

        // Batch fetch users and parties in O(k) time where k is the number of unique IDs
        List<User> users = userRepo.findByIdInAndDeletedFalse(userIdList);
        List<Customer> customers = partyIdList.isEmpty() ? List.of() : customerRepo.findAllById(partyIdList);

        // Create maps for O(1) lookup
        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, Customer> customerMap = customers.stream().collect(Collectors.toMap(Customer::getId, c -> c));

        // Map visits to responses with user and party details - O(n) time
        // For DISTRIBUTOR/TRADER, pass the party; for others, mapToDTO handles the lookup internally
        List<VisitResponse> responses = visits.stream()
                .map(visit -> {
                    Customer customer = null;
                    if (visit.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                            visit.getVisitToType() == VisitPartyType.TRADER) {
                        customer = customerMap.get(visit.getVisitTo());
                    }
                    return mapToDTO(visit, userMap.get(visit.getUserId()), customer);
                })
                .peek(response -> {
                    // Set orderPlaced flag
                    response.setOrderPlaced(visitIdsWithOrders.contains(response.getId()));
                })
                .toList();

        HashMap<String, Integer> meta = new HashMap<>();
        meta.put("count", responses.size());

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(visitPage.getNumber(), visitPage.getTotalElements(), visitPage.getTotalPages()),
                meta);
    }

    private void validateVisitTimings(Visit visit, VisitRequest request) throws InvalidArgumentException {
        // end > start
        if (request.getVisitEnd() != null && visit.getVisitStart() != null) {
            if (!request.getVisitEnd().isAfter(visit.getVisitStart())) {
                throw new InvalidArgumentException("Visit end time must be after visit start time");
            }
        }

        // revisitDate > end
        if (request.getVisitStatus() == VisitStatus.REVISIT_SCHEDULED) {
            if (request.getReVisitDate() == null) {
                throw new InvalidArgumentException("Revisit date is required for REVISIT_SCHEDULED");
            }

            if (!request.getReVisitDate().isAfter(request.getVisitEnd())) {
                throw new InvalidArgumentException("Revisit date must be after visit end time");
            }
        }
    }

    /**
     * Adds geotagging information to a visit.
     * Updates the visit record with latitude, longitude, and image URLs.
     *
     * @param request The VisitRequest containing the visit ID and geotagging data
     * @return VisitResponse with updated geotagging information
     * @throws AppException             if the visit is not found
     * @throws InvalidArgumentException if the geotagging data is invalid
     */
    public VisitResponse addGeotag(VisitRequest request) throws AppException, InvalidArgumentException {
        if (request.getId() == null) {
            throw new InvalidArgumentException("Visit ID is required for geotagging");
        }

        Visit visit = visitRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new AppException("Visit not found"));

        // Update geotagging fields
        PartialUpdateUtil.updateIfNotNull(request.getLatitude(), visit::setLatitude);
        PartialUpdateUtil.updateIfNotNull(request.getLongitude(), visit::setLongitude);
        PartialUpdateUtil.updateIfNotNull(request.getImageUrls(), visit::setImageUrls);

        Visit updated = visitRepo.save(visit);
        User user = userRepo.findById(updated.getUserId())
                .orElseThrow(() -> new AppException("User not found"));

        // Only fetch customer if visitToType is DISTRIBUTOR or TRADER
        Customer customer = null;
        if (updated.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                updated.getVisitToType() == VisitPartyType.TRADER) {
            customer = customerRepo.findByIdAndDeletedFalse(updated.getVisitTo()).orElse(null);
        }

        return mapToDTO(updated, user, customer);
    }

    /**
     * Get all visits grouped by sales executive (user).
     * Groups visits by their associated user and returns them with user details.
     *
     * @param millId Optional mill ID to filter visits by specific mill
     * @return List of UserVisitResponse containing user details and their associated visits
     * @throws JsonProcessingException if JSON processing fails
     */
    public List<UserVisitResponse> getVisitsByUserGrouped(Long millId) throws JsonProcessingException {
        List<Visit> visits;

        if (millId != null) {
            // Get visits for specific mill
            String millIdsJson = objectMapper.writeValueAsString(List.of(millId));
            visits = visitRepo.findAllByFilterGrouped(millIdsJson);
        } else {
            // Get all visits
            visits = visitRepo.findAll();
        }

        // Filter out deleted visits
        visits = visits.stream().filter(v -> !v.isDeleted()).toList();

        // Group visits by userId
        Map<Long, List<Visit>> visitsByUser = visits.stream()
                .collect(Collectors.groupingBy(Visit::getUserId));

        // Fetch all unique user IDs in batch
        List<Long> userIds = new ArrayList<>(visitsByUser.keySet());
        List<User> users = userRepo.findByIdInAndDeletedFalse(userIds);
        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

        // Extract all unique party IDs for DISTRIBUTOR and TRADER visits
        Set<Long> partyIds = new HashSet<>();
        for (Visit visit : visits) {
            if (visit.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                    visit.getVisitToType() == VisitPartyType.TRADER) {
                partyIds.add(visit.getVisitTo());
            }
        }

        // Batch fetch parties
        List<Customer> customers = partyIds.isEmpty() ? List.of() : customerRepo.findAllById(new ArrayList<>(partyIds));
        Map<Long, Customer> customerMap = customers.stream().collect(Collectors.toMap(Customer::getId, c -> c));

        // Build UserVisitResponse list
        return visitsByUser.entrySet().stream()
                .map(entry -> {
                    Long userId = entry.getKey();
                    List<Visit> userVisits = entry.getValue();
                    User user = userMap.get(userId);

                    // Map visits to VisitResponse
                    List<VisitResponse> visitResponses = userVisits.stream()
                            .map(visit -> {
                                Customer customer = null;
                                if (visit.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                                        visit.getVisitToType() == VisitPartyType.TRADER) {
                                    customer = customerMap.get(visit.getVisitTo());
                                }
                                VisitResponse visitResponse = mapToDTO(visit, user, customer);
                                visitResponse.setUser(null);
                                return visitResponse;
                            })
                            .toList();

                    return UserVisitResponse.builder()
                            .user(user != null ? mapFromUserEntity(user) : null)
                            .visits(visitResponses)
                            .build();
                })
                .toList();
    }

    /**
     * Returns total visits and converted visits (visits that led to orders) for a user.
     * If caller is ADMIN or SALE_HEAD and passes userId = null, it will consider all users (isAll semantics follow existing methods).
     *
     * @param userId    optional user id to filter (admins/heads can pass null to retrieve across users)
     * @param visitDate optional visit date to filter (only visits on this date or revisit date are considered)
     * @param millId    optional mill id to filter
     * @return map with keys: "totalVisits" and "convertedVisits"
     * @throws JsonProcessingException when millIds JSON serialization fails
     */
    public VisitSummaryResponse getVisitConversionStats(Long userId, LocalDate visitDate, Long millId) throws JsonProcessingException, AppException, InvalidArgumentException {
        // Determine effective user and mill filters similar to getAllVisits
        Long effectiveUserId;
        List<Long> millIds;
        boolean isAll = false;
        boolean isAllMills = false;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            effectiveUserId = userId;
            millIds = millId != null ? List.of(millId) : null;
            isAll = true;
            isAllMills = true;
        } else if (userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name())) {
            effectiveUserId = userId;
            millIds = userAuthProvider.getUserDetails().getMills();
            isAll = true;
        } else {
            effectiveUserId = userAuthProvider.getUser().getId();
            millIds = userAuthProvider.getUserDetails().getMills();
        }

        String millIdsJson = null;
        if (isAllMills) {
            if (millIds != null)
                millIdsJson = objectMapper.writeValueAsString(millIds);
        } else {
            millIdsJson = objectMapper.writeValueAsString(Objects.requireNonNullElseGet(millIds, List::of));
        }

        // Fetch visits using the existing repository filters (unpaged)
        Page<Visit> visitPage;
        if (isAll)
            visitPage = visitRepo.findAllByFilter(effectiveUserId, visitDate, null, millIdsJson, Pageable.unpaged());
        else
            visitPage = visitRepo.findAllByFilter(effectiveUserId, visitDate, millIdsJson, Pageable.unpaged());
        List<Visit> visits = visitPage.getContent();

        // Determine which visits have associated orders. Use OrderRepo helper to collect visitIds in the same date range.
        LocalDateTime fromDate = null;
        LocalDateTime toDate = null;
        if (visitDate != null) {
            fromDate = visitDate.atStartOfDay();
            toDate = visitDate.plusDays(1).atStartOfDay();
        }
        Set<Long> visitIdsWithOrders = orderRepo.findAllVisitIdsByDateRange(fromDate, toDate);

        int convertedVisits = 0;
        for (Visit v : visits) {
            if (v.getId() != null && visitIdsWithOrders.contains(v.getId())) {
                convertedVisits++;
            }
        }

        // Prepare response
        VisitSummaryResponse response = new VisitSummaryResponse();

        // Prepare counts
        HashMap<String, Integer> cr = new HashMap<>();
        cr.put("totalVisitsCount", visits.size());
        cr.put("convertedVisitsCount", convertedVisits);

        // Prepare visit responses
        HashMap<String, List<VisitResponse>> vr = new HashMap<>();
        List<VisitResponse> totalVisitResponses = visits.stream()
                .map(visit -> {
                    Customer customer = null;
                    if (visit.getVisitToType() == VisitPartyType.DISTRIBUTOR ||
                            visit.getVisitToType() == VisitPartyType.TRADER) {
                        customer = customerRepo.findByIdAndDeletedFalse(visit.getVisitTo()).orElse(null);
                    }
                    VisitResponse visitResponse = mapToDTO(visit, null, customer);
                    visitResponse.setOrderPlaced(visitIdsWithOrders.contains(visit.getId()));
                    return visitResponse;
                })
                .toList();
        List<VisitResponse> convertedVisitResponses = totalVisitResponses.stream()
                .filter(VisitResponse::isOrderPlaced)
                .toList();
        vr.put("totalVisits", totalVisitResponses);
        vr.put("convertedVisits", convertedVisitResponses);

        response.setCounts(cr);
        response.setVisits(vr);
        return response;
    }

}
