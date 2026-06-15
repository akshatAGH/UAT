/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.route;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.route.RoutesRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RetailerCountResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.entity.features.broker_app.route.Routes;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.VisitRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * RoutesService - Service class for managing Routes.
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoutesService extends BrokerAppBaseService {
    private final RoutesRepo routesRepo;
    private final MassagesUtil massagesUtil;
    private final UserAuthProvider userAuthProvider;
    private final VisitRepo visitRepo;
    private final BrokerRepo brokerRepo;

    /**
     * getAllRoutes - Retrieves all routes with pagination and optional millId filter.
     * <p>
     * Logic:
     * Fetches all routes from the repository where deleted is false.
     * If millId is provided, filters by millId.
     * Returns paginated results with pagination information.
     *
     * @param page   The page number to retrieve (0-based).
     * @param size   The number of items per page.
     * @param millId Optional mill ID to filter routes.
     * @return CustomResponseWithPage containing the list of routes and pagination details.
     */
    public CustomResponseWithPage<List<RoutesResponse>, Object> getAllRoutes(Integer page, Integer size, String search, Long millId) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<Routes> routesPage;

        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            if (millId != null) {
                routesPage = routesRepo.findAllByMillIdInAndDeletedFalse(List.of(millId), search, pageable);
            } else {
                routesPage = routesRepo.findAllByDeletedFalse(pageable, search);
            }
        } else {
            List<Long> assignedMillIds = userAuthProvider.getUserDetails().getMills();
            routesPage = routesRepo.findAllByMillIdInAndDeletedFalse(assignedMillIds, search, pageable);
        }

        List<RoutesResponse> routesResponses = routesPage.getContent().stream()
                .map(this::mapToDTO)
                .toList();

        return new CustomResponseWithPage<>(
                routesResponses,
                new Pagination(routesPage.getNumber(), routesPage.getTotalElements(), routesPage.getTotalPages()),
                null
        );
    }

    /**
     * createRoute - Creates a new route.
     * <p>
     * Logic:
     * Maps the provided DTO to an entity and saves it to the database.
     *
     * @param routesRequest The RoutesDTO containing route details to be created.
     * @return RoutesDTO containing the created route details.
     */
    public RoutesResponse createRoute(RoutesRequest routesRequest) {
        Routes routes = modelMapper.map(routesRequest, Routes.class);
        routes.setDeleted(false);
        routes = routesRepo.save(routes);
        return mapToDTO(routes);
    }

    /**
     * updateRoute - Updates an existing route.
     * <p>
     * Logic:
     * Finds the route by ID (excluding deleted), updates its fields if not null, and saves the updated entity.
     *
     * @param routesRequest The RoutesDTO containing updated route details.
     * @return RoutesDTO containing the updated route details.
     * @throws AppException If the route is not found.
     */
    public RoutesResponse updateRoute(RoutesRequest routesRequest) throws AppException {
        Routes routes = routesRepo.findByIdAndDeletedFalse(routesRequest.getId())
                .orElseThrow(() -> {
                    log.error("Route with id {} not found when performing update", routesRequest.getId());
                    return new AppException(massagesUtil.languageProcess("global.route.notFound", null));
                });

        PartialUpdateUtil.updateIfNotNull(routesRequest.getRouteName(), routes::setRouteName);
        PartialUpdateUtil.updateIfNotNull(routesRequest.getAreaCovered(), routes::setAreaCovered);
        PartialUpdateUtil.updateIfNotNull(routesRequest.getLatitude(), routes::setLatitude);
        PartialUpdateUtil.updateIfNotNull(routesRequest.getLongitude(), routes::setLongitude);
        if (routesRequest.getRadiusInKm() > 0) {
            routes.setRadiusInKm(routesRequest.getRadiusInKm());
        }

        routes = routesRepo.save(routes);
        return mapToDTO(routes);
    }

    /**
     * deleteRoute - Soft deletes a route by ID.
     * <p>
     * Logic:
     * Finds the route by ID (excluding deleted), marks it as DELETED, and saves the changes.
     *
     * @param id The ID of the route to delete.
     * @return RoutesDTO containing the deleted route details.
     * @throws AppException If the route is not found.
     */
    public RoutesResponse deleteRoute(Long id) throws AppException {
        Routes routes = routesRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.error("Route with id {} not found when performing delete", id);
                    return new AppException(massagesUtil.languageProcess("global.route.notFound", null));
                });

        routes.setDeleted(true);
        routes = routesRepo.save(routes);
        return mapToDTO(routes);
    }

    /**
     * Fetches all unique routes for a user based on their visits today.
     * Collects visit information and matches coordinates to available routes.
     */
    public List<RoutesResponse> getRoutesFromTodayVisits(Long salesPersonId) throws AppException {
        LocalDate today = LocalDate.now();
        try {
            // Collect all visit information for today
            LocalDateTime startOfDay = today.atStartOfDay();
            LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();
            List<Visit> todaysVisits = visitRepo.findByUserIdAndVisitStartBetweenAndDeletedFalse(
                    salesPersonId, startOfDay, endOfDay
            );

            Set<Long> uniqueRouteIds = new HashSet<>();

            // For each visit, find the matching route by coordinates
            for (Visit visit : todaysVisits) {
                if (visit.getLatitude() != null && visit.getLongitude() != null) {
                    Long matchedRouteId = findRouteByCoordinates(visit.getLatitude(), visit.getLongitude());
                    if (matchedRouteId != null) {
                        uniqueRouteIds.add(matchedRouteId);
                        log.debug("Matched visit {} to route {}", visit.getId(), matchedRouteId);
                    }
                }
            }
            // Fetch the route entities for all matched route IDs
            List<Routes> routes = routesRepo.findByIdInAndDeletedFalse(new ArrayList<>(uniqueRouteIds));
            return routes.stream()
                    .map(this::mapToDTO)
                    .toList();

        } catch (Exception e) {
            log.error("Error fetching routes from today's visits: {}", e.getMessage(), e);
            throw new AppException("Error fetching routes from today's visits: " + e.getMessage());
        }
    }

    /**
     * getRetailerCountInRoute - Gets the count of retailers within a specific route for a customer.
     * <p>
     * Logic:
     * Finds the route by ID, then counts all retailers (Brokers with associatedTrader=customerId and retailer=true and salesSupplier=true)
     * that fall within the route's geographic area (center + radius using Haversine formula).
     *
     * @param routeId    The ID of the route.
     * @param customerId The ID of the customer/distributor.
     * @return RetailerCountResponse containing the route, customer, and retailer count.
     * @throws AppException If the route is not found.
     */
    public RetailerCountResponse getRetailerCountInRoute(Long routeId, Long customerId) throws AppException {
        Routes route = routesRepo.findByIdAndDeletedFalse(routeId)
                .orElseThrow(() -> {
                    log.error("Route with id {} not found when fetching retailer count", routeId);
                    return new AppException(massagesUtil.languageProcess("global.entity.not.found.message", null));
                });

        // Validate customer/distributor exists
        if (!customerRepo.existsByIdAndDeletedFalse(customerId)) {
            log.error("Customer with id {} not found when fetching retailer count", customerId);
            throw new AppException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        // Fetch all active retailers (sales suppliers who are retailers) associated with the given customer
        List<Broker> allRetailers = brokerRepo.findAllByAssociatedTraderAndBlockFalseAndSalesSupplierTrueAndRetailerTrueAndDeletedFalse(customerId);

        // Count retailers that fall within the route's geographic area
        long retailerCount = 0;
        if (route.getLatitude() != null && route.getLongitude() != null && route.getRadiusInKm() > 0) {
            retailerCount = allRetailers.stream()
                    .filter(retailer -> retailer.getLatitude() != null && retailer.getLongitude() != null)
                    .filter(retailer -> {
                        double distanceKm = calculateHaversineDistance(
                                route.getLatitude(),
                                route.getLongitude(),
                                retailer.getLatitude(),
                                retailer.getLongitude()
                        );
                        // Check if retailer falls within route's radius (with 1 km tolerance)
                        return distanceKm <= (route.getRadiusInKm() + 1.0);
                    })
                    .count();
        }

        return RetailerCountResponse.builder()
                .routeId(routeId)
                .customerId(customerId)
                .retailerCount(retailerCount)
                .build();
    }

    // ==========================
    // ===== Helper Methods =====
    // ==========================

    /**
     * Finds a route by matching the given coordinates against all routes' geofence (center + radius)
     * Uses Haversine distance formula
     */
    private Long findRouteByCoordinates(Double latitude, Double longitude) {
        try {
            List<Routes> allRoutes = routesRepo.findAllByDeletedFalse();
            for (Routes route : allRoutes) {
                if (route.getLatitude() != null && route.getLongitude() != null) {
                    double distanceKm = calculateHaversineDistance(
                            route.getLatitude(),
                            route.getLongitude(),
                            latitude,
                            longitude
                    );

                    // Check if coordinates fall within route's radius (with 1 km tolerance)
                    if (distanceKm <= (route.getRadiusInKm() + 1.0)) {
                        log.debug("Matched coordinates ({}, {}) to route {} at distance {} km",
                                latitude, longitude, route.getId(), distanceKm);
                        return route.getId();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Error finding route by coordinates: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Calculates distance between two geographic points using Haversine formula
     */
    private double calculateHaversineDistance(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0; // Earth's radius in kilometers
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c; // Distance in kilometers
    }

}
