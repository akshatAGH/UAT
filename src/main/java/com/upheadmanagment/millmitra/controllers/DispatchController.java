///*
// * Copyright (c) Uphead Management 2025.  All rights reserved.
// * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
// * including photocopying, recording, or other electronic or mechanical methods.
// */
//
//package com.upheadmanagment.millmitra.controllers;
//
//import com.upheadmanagment.millmitra.dto.GlobalResponse;
//import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
//import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
//import com.upheadmanagment.millmitra.service.DispatchService;
//import com.upheadmanagment.millmitra.utils.MassagesUtil;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.RestController;
//
//@Slf4j
//@RestController
//@RequestMapping("/api/v1/mill-mitra/dispatch")
//@Tag(name = "Dispatch APIs")
//public class DispatchController {
//    @Autowired
//    private DispatchService dispatchService;
//    @Autowired
//    private MassagesUtil massagesUtil;
//
//    @GetMapping("/get")
//    public ResponseEntity<GlobalResponse<Object>> getDynamicForm() throws InvalidArgumentException, EntityNotFoundException {
//        GlobalResponse<Object> response = new GlobalResponse<>();
//        response.setData(dispatchService.getPurchaseForm());
//        response.setStatus(HttpStatus.OK.value());
//        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
//        return new ResponseEntity<>(response, HttpStatus.OK);
//
//    }
//}
