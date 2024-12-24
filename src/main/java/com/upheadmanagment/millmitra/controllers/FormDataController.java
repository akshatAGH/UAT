/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.ElementTemplateDTO;
import com.upheadmanagment.millmitra.dto.FormDeleteDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.QuestionsTemplateDTO;
import com.upheadmanagment.millmitra.entity.UserAnswers;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.FormDataService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
        response.setData(formDataService.uploadFormData(elementTemplateDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getFormBaseOnElement(@RequestParam(name = "elementId") Long elementId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getFromById(elementId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllFormElement() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getAllFormElement());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateFormElement(@RequestBody ElementTemplateDTO elementTemplateDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.updateForm(elementTemplateDTO));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteFormElement(@RequestBody FormDeleteDTO formDeleteDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.deleteForm(formDeleteDTO));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/collect/form/{elementTemplateId}")
    public ResponseEntity<Object> collectFormWithAnswer(
            @PathVariable Long elementTemplateId,
            @RequestBody(required = false) List<UserAnswers> userAnswers) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();

        try {
            ElementTemplateDTO collectedForm = formDataService.collectFormWithAnswer(elementTemplateId, userAnswers);

            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            response.setData(collectedForm);

            return ResponseEntity.ok(response);
        } catch (EntityNotFoundException e) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            response.setMessage(e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (InvalidArgumentException e) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            response.setMessage(e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            response.setMessage("An unexpected error occurred.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }


}
