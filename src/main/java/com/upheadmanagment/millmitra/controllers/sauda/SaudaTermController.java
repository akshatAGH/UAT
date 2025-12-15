/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sauda;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaTermDTO;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaTermService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping(BaseController.BASE_URL + "/SaudaTerm")
public class SaudaTermController {

    @Autowired
    SaudaTermService saudaTermService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a SaudaTermDTO by the specified Bhaav Response ID.
     *
     * @param bhaavResponseId the ID of the Bhaav Response to fetch the SaudaTerm for
     * @return ResponseEntity containing a GlobalResponse with the SaudaTermDTO data
     * @implNote This endpoint fetches SaudaTerm details based on Bhaav Response ID.
     * @apiNote {@code GET /api/v1/mill-mitra/SaudaTerm/get-by-bhaav-response-id?bhaavResponseId={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws EntityNotFoundException if no SaudaTerm is found for the given Bhaav Response ID
     * @throws InvalidArgumentException if the provided Bhaav Response ID is invalid
     */
    @GetMapping("/get-by-bhaav-response-id")
    public ResponseEntity<GlobalResponse<SaudaTermDTO>> getByBhaavResponseId(@RequestParam(name = "bhaavResponseId", required = true) Long bhaavResponseId) throws EntityNotFoundException, InvalidArgumentException {
        SaudaTermDTO saudaTermDTO = saudaTermService.getByBhaavResponseId(bhaavResponseId);

        // Creating response object
        GlobalResponse<SaudaTermDTO> response = new GlobalResponse<>();
        response.setData(saudaTermDTO);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        // Returning the response
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all Sauda terms including PaymentTerm, Weightment, FinalWeightment, Packing, and Freight.
     *
     * @return Map containing all Sauda terms categorized by their type
     * @implNote This endpoint fetches all Sauda terms and returns them in a structured format.
     * @apiNote {@code GET /api/v1/mill-mitra/SaudaTerm/get-sauda-term}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-sauda-term")
    public Map<String, Object> getAllSaudaTermEnums() {
        return Map.of(
                "PaymentTerm", getPaymentTerms(),
                "Weightment", getWeightmentTerms(),
                "FinalWeightment", getFinalWeightmentTerms(),
                "Packing", getPackingTerms(),
                "Freight", getFreightTerms()
        );
    }

    /**
     * Edits an existing Sauda term by its ID.
     *
     * @param saudaTermDTO the DTO containing updated details for the Sauda term
     * @return ResponseEntity containing a GlobalResponse with the updated Sauda term details
     * @implNote This endpoint allows the update of an existing Sauda term in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/SaudaTerm/edit-sauda-term}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws EntityNotFoundException if no Sauda term is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     */
    @PutMapping("/edit-sauda-term")
    public ResponseEntity<GlobalResponse<Object>> editSaudaTermById(@RequestBody SaudaTermDTO saudaTermDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(saudaTermService.updateSaudaTerm(saudaTermDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }


    // Helper method to get PaymentTerm with descriptions
    private Map<String, String> getPaymentTerms() {
        return Arrays.stream(SaudaTermEnums.PaymentTerm.values())
                .collect(Collectors.toMap(Enum::name, SaudaTermEnums.PaymentTerm::getDescription));
    }

    // Helper method to get Weightment terms
    private String[] getWeightmentTerms() {
        return Arrays.stream(SaudaTermEnums.Weightment.values())
                .map(Enum::name)
                .toArray(String[]::new);
    }

    // Helper method to get FinalWeightment terms
    private String[] getFinalWeightmentTerms() {
        return Arrays.stream(SaudaTermEnums.FinalWeightment.values())
                .map(Enum::name)
                .toArray(String[]::new);
    }

    // Helper method to get Packing terms
    private String[] getPackingTerms() {
        return Arrays.stream(SaudaTermEnums.Packing.values())
                .map(Enum::name)
                .toArray(String[]::new);
    }

    // Helper method to get Freight terms
    private String[] getFreightTerms() {
        return Arrays.stream(SaudaTermEnums.Freight.values())
                .map(Enum::name)
                .toArray(String[]::new);
    }

}
