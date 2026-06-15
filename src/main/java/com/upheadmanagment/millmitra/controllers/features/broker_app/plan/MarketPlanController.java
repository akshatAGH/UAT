/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.plan;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.plan.MarketPlanRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.plan.MarketPlanResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.plan.MarketPlanService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/market-plan")
@RequiredArgsConstructor
public class MarketPlanController {

    private final MarketPlanService marketPlanService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    @TrackFeature("MARKET_PLAN_CREATE")
    public ResponseEntity<GlobalResponse<MarketPlanResponse>> createPlan(@RequestBody MarketPlanRequest request) throws InvalidArgumentException, AppException {
        GlobalResponse<MarketPlanResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.createPlan(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    @TrackFeature("MARKET_PLAN_UPDATE")
    public ResponseEntity<GlobalResponse<MarketPlanResponse>> updatePlan(@RequestBody MarketPlanRequest request) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<MarketPlanResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.updatePlan(request));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{planId}")
    @TrackFeature("MARKET_PLAN_DELETE")
    public ResponseEntity<GlobalResponse<String>> deletePlan(@PathVariable Long planId) throws EntityNotFoundException {
        GlobalResponse<String> response = new GlobalResponse<>();
        marketPlanService.deletePlan(planId);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData("Market plan deleted successfully");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{planId}")
    @TrackFeature("MARKET_PLAN_GET_BY_ID")
    public ResponseEntity<GlobalResponse<MarketPlanResponse>> getPlanById(@PathVariable Long planId) throws EntityNotFoundException {
        GlobalResponse<MarketPlanResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.getPlanById(planId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/current")
    @TrackFeature("MARKET_PLAN_GET_USER_PLANS")
    public ResponseEntity<GlobalResponse<List<MarketPlanResponse>>> getCurrentUserPlans() throws InvalidArgumentException, AppException {
        GlobalResponse<List<MarketPlanResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.getAllPlansForUser());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    @TrackFeature("MARKET_PLAN_GET_USER_PLANS_ID")
    public ResponseEntity<GlobalResponse<List<MarketPlanResponse>>> getUserPlans(@PathVariable Long userId) throws InvalidArgumentException, AppException {
        GlobalResponse<List<MarketPlanResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.getAllPlansForUser(userId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/all")
    @TrackFeature("MARKET_PLAN_GET_ALL")
    public ResponseEntity<GlobalResponse<List<MarketPlanResponse>>> getAllPlans() {
        GlobalResponse<List<MarketPlanResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.getAllPlans());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/route/{routeId}")
    @TrackFeature("MARKET_PLAN_GET_BY_ROUTE")
    public ResponseEntity<GlobalResponse<List<MarketPlanResponse>>> getPlansByRoute(@PathVariable Long routeId) throws EntityNotFoundException {
        GlobalResponse<List<MarketPlanResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.getPlansByRoute(routeId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/trader/{traderId}")
    @TrackFeature("MARKET_PLAN_GET_BY_TRADER")
    public ResponseEntity<GlobalResponse<List<MarketPlanResponse>>> getPlansByTrader(@PathVariable Long traderId) {
        GlobalResponse<List<MarketPlanResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.getPlansByTrader(traderId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/date-range")
    @TrackFeature("MARKET_PLAN_GET_BY_DATE_RANGE")
    public ResponseEntity<GlobalResponse<List<MarketPlanResponse>>> getPlansByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) throws InvalidArgumentException, AppException {
        GlobalResponse<List<MarketPlanResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(marketPlanService.getPlansByDateRange(startDate, endDate));
        return ResponseEntity.ok(response);
    }
}

