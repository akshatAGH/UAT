/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.mychanges;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.service.ProductionService;
import com.upheadmanagment.millmitra.utils.UserInformationFromCache;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/mill-mitra/test")
@Tag(name = "Testing APIs")
public class Testing {

    @Autowired
    private UserInformationFromCache userService;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private ProductionService timeFormatRepo;

    @GetMapping
    public ResponseEntity<Object> Test() {
//        throw new NullPointerException("This is a test exception");
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
//        response.setData(timeFormatRepo.collectAllToRequestHour(LocalTime.of(10, 0).plusHours(5)));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}

