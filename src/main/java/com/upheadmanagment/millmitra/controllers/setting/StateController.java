/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;


import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.setting.purchase.StateService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/state")
public class StateController {

    @Autowired
    StateService stateService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a paginated list of all states.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of states
     * @throws InvalidArgumentException if the provided pagination parameters are invalid
     * @implNote This endpoint fetches all states with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/state/getAll}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/getAll") // TODO: APP USE
    public ResponseEntity<Object> getAllStates(@RequestParam(defaultValue = "0", required = false) int page,
                                               @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(stateService.getAllStates(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new state in the system.
     *
     * @param stateDTO the StateDTO containing details of the state to be created
     * @return ResponseEntity containing a GlobalResponse with the created state details
     * @throws InvalidArgumentException if the provided state details are invalid
     * @implNote This endpoint allows the creation of a new state.
     * @apiNote {@code POST /api/v1/mill-mitra/state/createState}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PostMapping("/createState")
    @TrackFeature("STATE_CREATE")
    public ResponseEntity<GlobalResponse<Object>> createState(@RequestBody StateDTO stateDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.createState(stateDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);

    }

    /**
     * Deletes a state by its ID.
     *
     * @param id the ID of the state to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if no state is found for the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint deletes a state based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/state/deleteState?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @DeleteMapping("/deleteState")
    public ResponseEntity<GlobalResponse<Object>> deleteState(@RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.deleteState(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Edits an existing state by its ID.
     *
     * @param stateDTO the StateDTO containing updated details of the state
     * @return ResponseEntity containing a GlobalResponse with the updated state details
     * @throws EntityNotFoundException  if no state is found for the given ID
     * @throws InvalidArgumentException if the provided state details are invalid
     * @implNote This endpoint allows editing an existing state.
     * @apiNote {@code PUT /api/v1/mill-mitra/state/editState}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/editState")
    @TrackFeature("STATE_EDIT")
    public ResponseEntity<GlobalResponse<Object>> editStateById(@RequestBody StateDTO stateDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.editState(stateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
