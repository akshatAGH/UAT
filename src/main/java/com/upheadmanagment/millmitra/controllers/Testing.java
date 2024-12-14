/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.enums.Separator;
import com.upheadmanagment.millmitra.enums.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Locale;

@RestController
@RequestMapping("/api/mill-mitra/test")
@Tag(name = "Testing APIs")
public class Testing {

    @Autowired
    private UserAuthProvider authProvider;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private SaudaService saudaService;

    @GetMapping
    public ResponseEntity<Object> Test(@RequestParam(name = "id") String id, @RequestHeader(name = "username") String username) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        LocalDateTime instant = authProvider.getUser().getUpdatedAt();
//        response.setData(saudaService.generateSaudaId());
        response.setStatus(HttpStatus.OK.value());
        try {
            response.setMessage(massagesUtil.languageProcess("MerchantService.createMerchant.AppException.message", null));
        } catch (InvalidArgumentException  e) {
            throw new RuntimeException(e);
        }
        return ResponseEntity.ok(response);
    }
}
