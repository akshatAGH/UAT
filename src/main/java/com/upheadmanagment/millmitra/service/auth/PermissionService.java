/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.auth;

import com.upheadmanagment.millmitra.dto.request_response.auth.PermissionDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.PermissionHierarchyDTO;
import com.upheadmanagment.millmitra.entity.auth.Permission;
import com.upheadmanagment.millmitra.repository.auth.PermissionRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PermissionService {

    @Autowired
    private ModelMapper mapper;
    @Autowired
    private PermissionRepo permissionRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * createPermission - Creates a new permission.
     * Logic: Maps the provided DTO to a Permission entity, sets its parent if applicable, and saves it to the repository.
     *
     * @param dto The PermissionDTO containing the details of the permission to be created.
     * @return The created PermissionDTO.
     * @throws IllegalArgumentException If the parent permission ID is invalid.
     */
    @Transactional
    public PermissionDTO createPermission(PermissionDTO dto) {
        Permission permission = new Permission();
        permission.setName(dto.getName());
        permission.setIsLeaf(dto.isLeaf());
        permission.setAccessKey(dto.getAccessKey());

        if (dto.getParentId() != null) {
            Permission parent = permissionRepo.findById(dto.getParentId())
                    .orElseThrow(() -> new IllegalArgumentException(massagesUtil.languageProcess("PermissionService.global.parent.IllegalArgumentException.message", null)));
            permission.setParent(parent);
        }
        return mapper.map(permissionRepo.save(permission), PermissionDTO.class);
    }

    /**
     * getPermission - Retrieves a permission by its ID.
     * Logic: Fetches a permission from the repository by ID, ensuring it is not marked as deleted.
     *
     * @param id The ID of the permission to retrieve.
     * @return The Permission entity.
     * @throws IllegalArgumentException If the permission ID is invalid or the permission is deleted.
     */
    public Permission getPermission(Long id) {
        return permissionRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new IllegalArgumentException(massagesUtil.languageProcess("PermissionService.global.permission.IllegalArgumentException.message", null)));
    }

    /**
     * updatePermission - Updates an existing permission.
     * Logic: Fetches the permission by ID, updates its details, sets or clears its parent, and saves it back to the repository.
     *
     * @param id  The ID of the permission to update.
     * @param dto The PermissionDTO containing the updated details.
     * @return The updated Permission entity.
     * @throws IllegalArgumentException If the permission ID or parent ID is invalid.
     */
    @Transactional
    public Permission updatePermission(Long id, PermissionDTO dto) {
        Permission permission = permissionRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(massagesUtil.languageProcess("PermissionService.global.permission.IllegalArgumentException.message", null)));

        permission.setName(dto.getName());
        permission.setIsLeaf(dto.isLeaf());
        permission.setAccessKey(dto.getAccessKey());

        if (dto.getParentId() != null) {
            Permission parent = permissionRepo.findById(dto.getParentId())
                    .orElseThrow(() -> new IllegalArgumentException("PermissionService.global.parent.IllegalArgumentException.message", null));
            permission.setParent(parent);
        } else {
            permission.setParent(null);
        }

        return permissionRepo.save(permission);
    }

    /**
     * deletePermission - Marks a permission as deleted.
     * Logic: Fetches the permission by ID, marks it as deleted, and saves the updated entity.
     *
     * @param id The ID of the permission to delete.
     * @throws IllegalArgumentException If the permission ID is invalid.
     */
    @Transactional
    public void deletePermission(Long id) {
        Permission permission = permissionRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(massagesUtil.languageProcess("PermissionService.global.permission.IllegalArgumentException.message", null)));
        permission.setDeleted(true);
        permissionRepo.save(permission);
    }

    /**
     * getHierarchy - Retrieves the full hierarchy of permissions.
     * Logic: Fetches all root permissions, recursively builds their hierarchy, and returns it as a map.
     *
     * @return A map representing the hierarchy of permissions.
     */
    public Map<String, Object> getHierarchy() {
        List<Permission> rootPermissions = permissionRepo.findByParentIsNullAndDeletedFalse();
        Map<String, Object> result = new LinkedHashMap<>();
        for (Permission root : rootPermissions) {
            result.put(root.getName(), buildHierarchy(root));
        }
        return result;
    }

    /**
     * buildHierarchy - Builds the hierarchy for a given permission.
     * Logic: Maps the permission to a DTO, recursively processes its children if it is not a leaf node, and returns the hierarchy.
     *
     * @param permission The Permission entity for which the hierarchy is to be built.
     * @return An object representing the hierarchy of the given permission.
     */
    private PermissionHierarchyDTO buildHierarchy(Permission permission) {
        PermissionHierarchyDTO permissionData = mapper.map(permission, PermissionHierarchyDTO.class);

        if (!permission.getIsLeaf()) {
            Map<String, Object> children = new HashMap<>();
            List<Permission> childPermissions = permissionRepo.findByParent(permission);
            for (Permission child : childPermissions) {
                children.put(child.getName(), buildHierarchy(child));
            }
            permissionData.setLeafNode(children);
        }
        return permissionData;
    }
}
