/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.auth;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.auth.RoleDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.auth.RoleService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/role")
public class RoleController {

    @Autowired
    RoleService roleService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new role in the system.
     *
     * @param roleDTO the DTO containing details of the role to be created
     * @return ResponseEntity containing a GlobalResponse with the created role details
     * @implNote This endpoint allows the creation of a new role.
     * @apiNote {@code POST /api/v1/mill-mitra/role/create-role}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException if an application-specific error occurs
     */
    @PostMapping("/create-role")
    public ResponseEntity<Object> createRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException, AppException {
        RoleDTO createdRole = roleService.createRole(roleDTO);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(createdRole);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all roles with optional pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of roles
     * @implNote This endpoint fetches all roles, optionally paginated.
     * @apiNote {@code GET /api/v1/mill-mitra/role/get-roles?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if an error occurs while fetching the data
     */
    @GetMapping("/get-roles")
    public ResponseEntity<Object> getRoles(@RequestParam(defaultValue = "0", required = false) int page,
                                           @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(roleService.getRoles(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates an existing role in the system.
     *
     * @param roleDTO the DTO containing updated details of the role
     * @return ResponseEntity containing a GlobalResponse with the updated role details
     * @implNote This endpoint allows updating an existing role.
     * @apiNote {@code PUT /api/v1/mill-mitra/role/update-role}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if the provided role details are invalid
     */
    @PutMapping("/update-role")
    public ResponseEntity<Object> UpdateRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException {
        RoleDTO updatedRole = roleService.updateRole(roleDTO);
        GlobalResponse<RoleDTO> response = new GlobalResponse<>();
        response.setData(updatedRole);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);

    }
}
