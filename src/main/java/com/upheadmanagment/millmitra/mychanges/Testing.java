/// *
// * Copyright (c) Uphead Management 2025.  All rights reserved.
// * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
// * including photocopying, recording, or other electronic or mechanical methods.
// */
//
//package com.upheadmanagment.millmitra.mychanges;
//
//import com.upheadmanagment.millmitra.configration.UserAuthProvider;
//import com.upheadmanagment.millmitra.dto.GlobalResponse;
//import com.upheadmanagment.millmitra.exception.AppException;
//import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
//import com.upheadmanagment.millmitra.utils.MassagesUtil;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.cache.Cache;
//import org.springframework.cache.CacheManager;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.RestController;
//
//import java.time.LocalDateTime;
//
//@Slf4j
//@RestController
//@RequestMapping("/api/mill-mitra/test")
//@Tag(name = "Testing APIs")
//public class Testing {
//
//    @Autowired
//    private UserAuthProvider authProvider;
//    @Autowired
//    private MassagesUtil massagesUtil;
//    @Autowired
//    private CacheManager cacheManager;
//
//    @Autowired
//
//    @GetMapping
//    public ResponseEntity<Object> Test(@RequestParam Long text) throws AppException, InvalidArgumentException {
//        Cache cache = cacheManager.getCache("state");
//        if (cache != null && cache.get(text) != null) {
//            log.info("Cache HIT: {}", cache.get(text).get());
//        } else {
//            log.info("Cache MISS");
//        }
//        GlobalResponse<Object> response = new GlobalResponse<>();
//        LocalDateTime instant = authProvider.getUser().getUpdatedAt();
////        response.setData(OptionType.getNotContains(text));
//        response.setStatus(HttpStatus.OK.value());
//        try {
//            response.setMessage(massagesUtil.languageProcess("BrokerService.createBroker.AppException.message", null));
//        } catch (InvalidArgumentException e) {
//            throw new RuntimeException(e);
//        }
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//
//}
//
