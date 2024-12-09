/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.QuestionsRequestDTO;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.service.FormDataService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/form")
@Tag(name = "Form-data APIs")
public class FormDataController {

    @Autowired
    private FormDataService formDataService;
    @Autowired
    private MassagesUtil massagesUtil;

    @HasRole({"ADMIN"})
    @PostMapping("/upload")
    public ResponseEntity<Object> uploadFormData(@RequestBody QuestionsRequestDTO questionsRequestDTO) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.uploadFormData(questionsRequestDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getFormData() throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getFormData());
        return ResponseEntity.ok(response);
    }
}
