/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.ElementTemplateDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.FormDataService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/form")
@Tag(name = "Form-data APIs")
public class FormDataController {

    @Autowired
    private FormDataService formDataService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/upload")
    public ResponseEntity<Object> uploadFormData(@RequestBody ElementTemplateDTO elementTemplateDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.createDynamicForm(elementTemplateDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getFormBaseOnElement(@RequestParam(name = "elementId") Long elementId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getDynamicFormById(elementId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-template")
    public ResponseEntity<Object> getTemplateBy(@RequestParam(name = "id") Long id) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getTemplate(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllFormElement() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getAllFormElement());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateFormElement(@RequestBody ElementTemplateDTO elementTemplateDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.updateDynamicForm(elementTemplateDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

//    @DeleteMapping("/delete")
//    public ResponseEntity<Object> deleteFormElement(@RequestBody FormDeleteDTO formDeleteDTO) throws InvalidArgumentException {
//        GlobalResponse<Object> response = new GlobalResponse<>();
//        response.setStatus(HttpStatus.OK.value());
//        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
//        response.setData(formDataService.deleteForm(formDeleteDTO));
//        return ResponseEntity.ok(response);
//    }
}
