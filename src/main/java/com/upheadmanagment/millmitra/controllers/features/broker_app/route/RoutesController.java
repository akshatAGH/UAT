/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.route;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.route.RoutesRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RetailerCountResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.features.broker_app.route.RoutesService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * RoutesController
 *
 * @author AKSHAT GARG
 * @implNote For Documentation refer to Routes Feature Documentation [docs/features/Routes.md]
 * @since 09-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/routes")
@RequiredArgsConstructor
public class RoutesController implements BaseController {

    private final RoutesService routesService;
    private final MassagesUtil massagesUtil;

    /**
     * getAllRoutes - Retrieves all routes with pagination and optional millId filter.
     *
     * @param page   The page number (0-based, default 0).
     * @param size   The number of items per page (default 10).
     * @param millId Optional mill ID to filter routes.
     * @return ResponseEntity containing paginated list of routes.
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllRoutes(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(routesService.getAllRoutes(page, size, search, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * createRoute - Creates a new route.
     *
     * @param routesRequest The RoutesDTO containing route details to be created.
     * @return ResponseEntity containing the created route.
     */
    @PostMapping("/create")
    @TrackFeature("ROUTE_CREATE")
    public ResponseEntity<Object> createRoute(@RequestBody RoutesRequest routesRequest) {
        GlobalResponse<RoutesResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(routesService.createRoute(routesRequest));
        return ResponseEntity.ok(response);
    }

    /**
     * updateRoute - Updates an existing route.
     *
     * @param routesRequest The RoutesDTO containing updated route details.
     * @return ResponseEntity containing the updated route.
     * @throws AppException If the route is not found.
     */
    @PutMapping("/update")
    @TrackFeature("ROUTE_UPDATE")
    public ResponseEntity<GlobalResponse<RoutesResponse>> updateRoute(@RequestBody RoutesRequest routesRequest) throws AppException {
        GlobalResponse<RoutesResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(routesService.updateRoute(routesRequest));
        return ResponseEntity.ok(response);
    }

    /**
     * deleteRoute - Soft deletes a route by ID.
     *
     * @param id The ID of the route to delete.
     * @return ResponseEntity containing the deleted route.
     * @throws AppException If the route is not found.
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<RoutesResponse>> deleteRoute(@RequestParam Long id) throws AppException {
        GlobalResponse<RoutesResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(routesService.deleteRoute(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/routes-from-today-visits")
    public ResponseEntity<GlobalResponse<List<RoutesResponse>>> getRoutesFromTodayVisits(@RequestParam Long salesPersonId) throws AppException {
        GlobalResponse<List<RoutesResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(routesService.getRoutesFromTodayVisits(salesPersonId));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/retailer-count")
    public ResponseEntity<GlobalResponse<RetailerCountResponse>> getRetailerCount(
            @RequestParam Long routeId,
            @RequestParam Long customerId) throws AppException {
        GlobalResponse<RetailerCountResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(routesService.getRetailerCountInRoute(routeId, customerId));
        return ResponseEntity.ok(response);
    }
}

