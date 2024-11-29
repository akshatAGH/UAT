/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controller;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.security.HasRole;
import com.upheadmanagment.millmitra.exception.AppException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/mill-mitra/test")
public class Testing {

    @Autowired
    private UserAuthProvider authProvider;


    @GetMapping
    @HasRole("ADMIN")
    public ResponseEntity<Object> Test(@RequestParam(name = "id") String id, @RequestHeader(name = "username") String username) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        LocalDateTime instant = authProvider.getUser().getUpdatedAt();
        response.setData(instant);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Hello World");
        return ResponseEntity.ok(response);
    }
}
