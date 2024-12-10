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
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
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

    @GetMapping
//    @HasRole("ADMIN")
//    @HasRole({"USER", "ADMIN"})
    public ResponseEntity<Object> Test(@RequestParam(name = "id") String id, @RequestHeader(name = "username") String username) throws AppException, InvalidArgumentException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        LocalDateTime instant = authProvider.getUser().getUpdatedAt();
        response.setData(String.valueOf(instant));
        response.setStatus(HttpStatus.OK.value());
        Object[] params = new Object[]{"01", "Sunit"};
//        response.setMessage(messageSource.languageProcess("test.message", params, Language.HINDI.getLocale()));
        try {
            response.setMessage(massagesUtil.languageProcess("MerchantService.createMerchant.AppException.message", params));
        } catch (InvalidArgumentException | MissingHeaderException e) {
            throw new RuntimeException(e);
        }
        return ResponseEntity.ok(response);
    }
}
