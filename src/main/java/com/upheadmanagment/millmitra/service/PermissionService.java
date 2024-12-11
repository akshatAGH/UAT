/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.PermissionDTO;
import com.upheadmanagment.millmitra.dto.PermissionHierarchyDTO;
import com.upheadmanagment.millmitra.entity.Permission;
import com.upheadmanagment.millmitra.repository.PermissionRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PermissionService {

    @Autowired
    private ModelMapper mapper;
    @Autowired
    private PermissionRepo permissionRepo;

    // Create Permission
    public PermissionDTO createPermission(PermissionDTO dto) {
        Permission permission = new Permission();
        permission.setName(dto.getName());
        permission.setIsLeaf(dto.isLeaf());
        permission.setAccessKey(dto.getAccessKey());

        if (dto.getParentId() != null) {
            Permission parent = permissionRepo.findById(dto.getParentId())
                    .orElseThrow(() -> new IllegalArgumentException("Parent not found"));
            permission.setParent(parent);
        }
        return mapper.map(permissionRepo.save(permission), PermissionDTO.class);
    }

    // Read Permission by ID
    public Permission getPermission(Long id) {
        return permissionRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
    }

    // Update Permission
    public Permission updatePermission(Long id, PermissionDTO dto) {
        Permission permission = permissionRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));

        permission.setName(dto.getName());
        permission.setIsLeaf(dto.isLeaf());
        permission.setAccessKey(dto.getAccessKey());

        if (dto.getParentId() != null) {
            Permission parent = permissionRepo.findById(dto.getParentId())
                    .orElseThrow(() -> new IllegalArgumentException("Parent not found"));
            permission.setParent(parent);
        } else {
            permission.setParent(null);
        }

        return permissionRepo.save(permission);
    }

    // Delete Permission
    public void deletePermission(Long id) {
        Permission permission = permissionRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        permissionRepo.delete(permission);
    }

    // Get Full Hierarchy
    public Map<String, Object> getHierarchy() {
        List<Permission> rootPermissions = permissionRepo.findByParentIsNull();
        Map<String, Object> result = new LinkedHashMap<>();
        for (Permission root : rootPermissions) {
            result.put(root.getName(), buildHierarchy(root));
        }
        return result;
    }

    private Object buildHierarchy(Permission permission) {
        PermissionHierarchyDTO permissionData = mapper.map(permission, PermissionHierarchyDTO.class);

        if (!permission.getIsLeaf()) {
            Map<String, Object> children = new HashMap<>();
            List<Permission> childPermissions = permissionRepo.findByParent(permission);
            for (Permission child : childPermissions) {
                children.put(child.getName(), buildHierarchy(child));
            }
            permissionData.setLeafNode(children);
        }
        return  permissionData;
    }
}
