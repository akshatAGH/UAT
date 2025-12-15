/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.auth;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.auth.PermissionDTO;
import com.upheadmanagment.millmitra.entity.auth.Permission;
import com.upheadmanagment.millmitra.service.auth.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping(BaseController.BASE_URL + "/permissions")
public class PermissionController {

    @Autowired
    private PermissionService permissionService;

    /**
     * Creates a new permission.
     *
     * @param dto the PermissionDTO containing details for the permission to be created
     * @return ResponseEntity containing the created PermissionDTO
     * @implNote This endpoint allows the creation of a new permission in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/permissions}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping
    public ResponseEntity<PermissionDTO> createPermission(@RequestBody PermissionDTO dto) {
        return ResponseEntity.ok(permissionService.createPermission(dto));
    }

    /**
     * Retrieves all permissions.
     *
     * @return ResponseEntity containing a list of all permissions
     * @implNote This endpoint fetches all permissions available in the system.
     * @apiNote {@code GET /api/v1/mill-mitra/permissions}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/{id}")
    public ResponseEntity<Permission> getPermission(@PathVariable Long id) {
        return ResponseEntity.ok(permissionService.getPermission(id));
    }

    /**
     * Updates an existing permission.
     *
     * @param id  the ID of the permission to be updated
     * @param dto the PermissionDTO containing updated details for the permission
     * @return ResponseEntity containing the updated PermissionDTO
     * @implNote This endpoint allows the update of an existing permission in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/permissions/{id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/{id}")
    public ResponseEntity<Permission> updatePermission(@PathVariable Long id, @RequestBody PermissionDTO dto) {
        return ResponseEntity.ok(permissionService.updatePermission(id, dto));
    }

    /**
     * Deletes a permission by its ID.
     *
     * @param id the ID of the permission to be deleted
     * @return ResponseEntity with no content if deletion is successful
     * @implNote This endpoint allows the deletion of a permission from the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/permissions/{id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePermission(@PathVariable Long id) {
        permissionService.deletePermission(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Retrieves the hierarchy of permissions.
     *
     * @return ResponseEntity containing the permission hierarchy
     * @implNote This endpoint fetches the hierarchical structure of permissions in the system.
     * @apiNote {@code GET /api/v1/mill-mitra/permissions/hierarchy}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/hierarchy")
    public ResponseEntity<Object> getHierarchy() {
        return ResponseEntity.ok(permissionService.getHierarchy());
    }
}
