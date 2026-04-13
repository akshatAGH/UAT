/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.ElementTemplateDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inward.qc.FormDataService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/form")
public class FormDataController {

    @Autowired
    private FormDataService formDataService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Uploads form data based on the provided ElementTemplateDTO.
     *
     * @param elementTemplateDTO the DTO containing the form data to be uploaded
     * @return a ResponseEntity containing a GlobalResponse with the created form data
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the upload of form data.
     * @apiNote {@code POST /api/v1/mill-mitra/form/upload}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping("/upload")
    public ResponseEntity<Object> uploadFormData(@RequestBody ElementTemplateDTO elementTemplateDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.createDynamicForm(elementTemplateDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves a dynamic form based on the provided element ID.
     *
     * @param elementId the ID of the element for which the form is to be retrieved
     * @return a ResponseEntity containing a GlobalResponse with the dynamic form data
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if no form is found for the given element ID
     * @implNote This endpoint retrieves a dynamic form based on the element ID.
     * @apiNote {@code GET /api/v1/mill-mitra/form/get?elementId={elementId}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get") // TODO: APP USE
    public ResponseEntity<Object> getFormBaseOnElement(@RequestParam(name = "elementId") Long elementId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getDynamicFormById(elementId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves a template by its ID.
     *
     * @param id the ID of the template to be retrieved
     * @return a ResponseEntity containing a GlobalResponse with the template data
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint retrieves a template based on its ID.
     * @apiNote {@code GET /api/v1/mill-mitra/form/get-template?id={id}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get-template")
    public ResponseEntity<Object> getTemplateBy(@RequestParam(name = "id") Long id) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getTemplate(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all form elements.
     *
     * @return a ResponseEntity containing a GlobalResponse with all form elements
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint retrieves all form elements.
     * @apiNote {@code GET /api/v1/mill-mitra/form/get-all}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllFormElement() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(formDataService.getAllFormElement());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates a form element based on the provided ElementTemplateDTO.
     *
     * @param elementTemplateDTO the DTO containing the updated form data
     * @return a ResponseEntity containing a GlobalResponse with the updated form data
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if no form element is found for the given ID
     * @implNote This endpoint allows the update of an existing form element.
     * @apiNote {@code PUT /api/v1/mill-mitra/form/update}
     * @author SUNIT MAL
     * @since 24-10-23
     */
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
