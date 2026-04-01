/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.controllers.features.broker_app.document;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.document.DocumentRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.document.DocumentResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.features.broker_app.document.DocumentService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * DocumentController - REST controller for managing documents in the Broker App feature.
 *
 * @author AKSHAT GARG
 * @implNote For Documentation refer to Document Feature Documentation
 * @since 06-01-26
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/document")
@RequiredArgsConstructor
public class DocumentController implements BaseController {

    private final DocumentService documentService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    @TrackFeature("DOCUMENT_CREATE")
    public ResponseEntity<Object> createDocument(@RequestBody DocumentRequest documentRequest) {
        GlobalResponse<DocumentResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(documentService.createDocument(documentRequest));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update")
    @TrackFeature("DOCUMENT_UPDATE")
    public ResponseEntity<Object> updateDocument(@RequestBody DocumentRequest documentRequest) throws EntityNotFoundException {
        GlobalResponse<DocumentResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(documentService.updateDocument(documentRequest));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllDocuments() {
        GlobalResponse<List<DocumentResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(documentService.getAllDocuments());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteDocument(@RequestParam Long documentId) throws EntityNotFoundException {
        GlobalResponse<DocumentResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(documentService.deleteDocument(documentId));
        return ResponseEntity.ok(response);
    }
}

