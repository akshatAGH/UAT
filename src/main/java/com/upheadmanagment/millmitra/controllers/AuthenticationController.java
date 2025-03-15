/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.ChangePasswordDTO;
import com.upheadmanagment.millmitra.dto.CredentialsDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SignUpDTO;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.UserService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/mill-mitra")
@Tag(name = "Authentication APIs")
public class AuthenticationController {

    @Autowired
    private UserService userService;
    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/user/get-all")
    public ResponseEntity<Object> getAllUsers() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.findAllUser());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/user/get/profile")
    public ResponseEntity<Object> getUserProfile() throws InvalidArgumentException, EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.getUserProfile());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Object> userLogin(@RequestBody CredentialsDTO credentialsDto, @RequestHeader(name = "FCM-Token", required = false) String fcmToken) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.userLogin(credentialsDto, fcmToken));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/user/splash-screen")
    public ResponseEntity<Object> userLogin(@RequestBody SplashScreenRequest splashScreenRequest) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        userService.fcmTokenCollect(splashScreenRequest.username, splashScreenRequest.fcmToken, splashScreenRequest.activeRole);
        response.setData(Map.of());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/user/register")
    public ResponseEntity<Object> userRegister(@RequestBody @Valid SignUpDTO signUpDto) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.register(signUpDto));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/logout/fcm-token")
    public ResponseEntity<Object> logoutFcmToken() throws InvalidArgumentException, EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.logoutFcmToken());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/user/change-password")
    public ResponseEntity<Object> changePassword(@RequestBody ChangePasswordDTO passwordDto) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.changePassword(passwordDto));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/user/editUser")
    public ResponseEntity<GlobalResponse<Object>> editUserDetails(@RequestBody SignUpDTO signUpDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.editUserDetails(signUpDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/user/forget-password")
    public ResponseEntity<GlobalResponse<Object>> forgetPassword(@RequestBody @Valid ChangePasswordDTO changePasswordDTO) throws InvalidArgumentException, EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.resetPassword(changePasswordDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/user/block-user")
    public ResponseEntity<Object> blockUser(@RequestParam(name = "userId") Long userId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.blockUser(userId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/user/unblock-user")
    public ResponseEntity<Object> unblockUser(@RequestParam(name = "userId") Long userId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.unblockUser(userId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/user/get-all-block-user")
    public ResponseEntity<Object> getAllBlockUsers() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.findAllBlockUser());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    public record SplashScreenRequest(String username, String fcmToken, Roles activeRole) {
    }
}
