/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.mychanges;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.TimeFormatRepo;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.UserInformationFromCache;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;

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
    private TimeFormatRepo timeFormatRepo;

    @GetMapping
    public ResponseEntity<Object> Test(@RequestParam(name = "toHour") int toHour, @RequestParam(name = "fromHour") int fromHour) throws EntityNotFoundException {
//        throw new NullPointerException("This is a test exception");
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(timeFormatRepo.findByFromHourGreaterThanEqualAndToHourLessThanEqualAndDeletedFalseOrderByFromHour(LocalTime.of(fromHour, 0), LocalTime.of(toHour, 0)));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}

