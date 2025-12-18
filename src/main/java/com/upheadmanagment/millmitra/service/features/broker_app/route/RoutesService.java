/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.route;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.route.RoutesRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.features.broker_app.route.Routes;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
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

import java.util.List;
import java.util.Objects;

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

}

