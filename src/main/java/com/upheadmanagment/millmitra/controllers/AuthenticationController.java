/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.ChangePasswordDTO;
import com.upheadmanagment.millmitra.dto.CredentialsDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SignUpDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.service.UserService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.*;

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
        return ResponseEntity.ok(response);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Object> userLogin(@RequestBody CredentialsDTO credentialsDto) throws InvalidArgumentException, EntityNotFoundException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.userLogin(credentialsDto));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @HasRole({"ADMIN"})
    @PostMapping("/user/register")
    public ResponseEntity<Object> userRegister(@RequestBody @Valid SignUpDTO signUpDto) throws InvalidArgumentException, EntityNotFoundException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.register(signUpDto));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }


    @PostMapping("/user/change-password")
    public ResponseEntity<Object> changePassword(@RequestBody ChangePasswordDTO passwordDto) throws AppException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.changePassword(passwordDto));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @HasRole({"ADMIN"})
    @PostMapping("/user/editUser")
    public ResponseEntity<GlobalResponse<Object>> editUserDetails(@RequestBody SignUpDTO signUpDTO) throws InvalidArgumentException, EntityNotFoundException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.editUserDetails(signUpDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @HasRole({"ADMIN"})
    @PostMapping("/user/forget-password")
    public ResponseEntity<GlobalResponse<Object>> forgetPassword(@RequestBody @Valid ChangePasswordDTO changePasswordDTO) throws InvalidArgumentException, EntityNotFoundException, AppException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(userService.resetPassword(changePasswordDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
