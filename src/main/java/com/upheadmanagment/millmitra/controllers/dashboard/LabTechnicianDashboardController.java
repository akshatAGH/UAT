/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.dashboard;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.service.dashboard.LabTechnicianDashboardService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Dashboard controller for the {@code LAB_TECHNICIAN} role.
 * <p>
 * Provides a single endpoint that returns today's QC work-snapshot:
 * truck counts by status, averaged QC readings, claim counts, and the
 * actionable list of trucks still awaiting quality-check.
 *
 * <p><b>Base URL:</b> {@code /api/v1/mill-mitra/dashboard/lab}
 *
 * @author SUNIT MAL
 * @since 12-04-26
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/dashboard/lab")
@RequiredArgsConstructor
public class LabTechnicianDashboardController implements BaseController {

    private final LabTechnicianDashboardService labTechnicianDashboardService;

    /**
     * Returns the lab-technician dashboard for the given mill and date.
     *
     * <p>Accessible to {@code LAB_TECHNICIAN} and {@code ADMIN} roles.
     * When {@code millId} is omitted, the mills that are already associated with the
     * authenticated user's JWT token are used automatically.
     *
     * @param millId      (optional) mill filter; if absent the user's own mills are applied
     * @param requestDate the date for which data should be returned (defaults to today)
     * @return {@link GlobalResponse} wrapping a
     *         {@link com.upheadmanagment.millmitra.dto.request_response.dashboard.LabTechnicianDashboardResponse}
     * @apiNote {@code GET /api/v1/mill-mitra/dashboard/lab/get?millId={id}&requestDate={date}}
     */
    @GetMapping("/get")
    @HasRole({"LAB_TECHNICIAN", "ADMIN"})
    @TrackFeature("DASHBOARD_LAB_TECHNICIAN")
    public ResponseEntity<Object> getLabDashboard(
            @RequestParam(name = "millId", required = false) Long millId,
            @RequestParam(name = "requestDate", required = false) LocalDate requestDate) {

        LocalDate date = requestDate != null ? requestDate : LocalDate.now();
        return ResponseEntity.ok(
                GlobalResponse.of(
                        200,
                        labTechnicianDashboardService.getDashboard(millId, date.atTime(LocalTime.now())),
                        "Lab dashboard fetched successfully."
                )
        );
    }
}

