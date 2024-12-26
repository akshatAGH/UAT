/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.RoleService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/role")
@Tag(name = "Role APIs")
public class RoleController {

    @Autowired
    RoleService roleService;
    @Autowired
    private MassagesUtil massagesUtil;


    @PostMapping("/create-role")
    public ResponseEntity<Object> createRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException, AppException {
        RoleDTO createdRole = roleService.createRole(roleDTO);
        GlobalResponse<Object> response =new GlobalResponse<>();
        response.setData(createdRole);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get-roles")
    public ResponseEntity<Object> getRoles(@RequestParam(defaultValue = "0",required = false) int page,
                                                                       @RequestParam(defaultValue = "10",required = false) int size) throws InvalidArgumentException {
        Map<String, Object> rolesResponse = roleService.getRoles(page, size);
        GlobalResponse<Map<String, Object>> response=new GlobalResponse<>();
        response.setData(rolesResponse);
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setStatus(HttpStatus.OK.value());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update-role")
    public ResponseEntity<Object> UpdateRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException {
        RoleDTO updatedRole=roleService.updateRole(roleDTO);
        GlobalResponse<RoleDTO> response=new GlobalResponse<>();
        response.setData(updatedRole);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);

    }
}
