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
import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.exception.AppException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/mill-mitra/test")
@Tag(name = "Testing APIs")
public class Testing {

    @Autowired
    private UserAuthProvider authProvider;


    @GetMapping
//    @HasRole("ADMIN")
//    @HasRole({"USER", "ADMIN"})
    public ResponseEntity<Object> Test(@RequestParam(name = "id") String id, @RequestHeader(name = "username") String username) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        LocalDateTime instant = authProvider.getUser().getUpdatedAt();
        response.setData(instant);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Hello World");
        return ResponseEntity.ok(response);
    }
}
