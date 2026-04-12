/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.tally;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.tally.CollectionDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.tally.CollectionService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/collection")
@RequiredArgsConstructor
public class CollectionController {

    private static final String successMessage = "global.success.message";
    private final CollectionService collectionService;
    private final MassagesUtil massagesUtil;

    /**
     * Create a Collection.
     * POST {BASE_URL}/collection/create
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createCollection(@Valid @RequestBody CollectionDTO collectionDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(collectionService.createCollection(collectionDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update a Collection.
     * PUT {BASE_URL}/collection/update
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateCollection(@Valid @RequestBody CollectionDTO collectionDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(collectionService.updateCollection(collectionDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all Collections.
     * GET {BASE_URL}/collection/get
     */
    @GetMapping("/get") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllCollections() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        List<CollectionDTO> list = collectionService.getAllCollection();
        response.setData(list);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Delete Collection by ID.
     * DELETE {BASE_URL}/collection/delete?id={id}
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteCollection(@Valid @RequestParam(name = "id") Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(collectionService.deleteCollection(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
