/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.PermissionDTO;
import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.Permission;
import com.upheadmanagment.millmitra.entity.Role;
import com.upheadmanagment.millmitra.entity.RolePermission;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.PermissionRepo;
import com.upheadmanagment.millmitra.repository.RolePermissionRepo;
import com.upheadmanagment.millmitra.repository.RoleRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RoleService {

    @Autowired
    private RoleRepo roleRepo;

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private PermissionRepo permissionRepo;
    @Autowired
    private RolePermissionRepo rolePermissionRepo;

    //Create Role----------------------
    public RoleDTO createRole(RoleDTO roleDTO) throws InvalidArgumentException, AppException {
        Role role = modelMapper.map(roleDTO, Role.class);
        try {
            role.setRoleName(Roles.valueOf(roleDTO.getRoleName().toUpperCase()));
        } catch (Exception e) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RoleService.global.InvalidArgumentException.message", new Object[]{roleDTO.getRoleName()}));
        }
        if (roleRepo.roleExist(role.getRoleName())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RoleService.createRole.InvalidArgumentException.exist.message", new Object[]{roleDTO.getRoleName()}));
        }
        try {
            Role saveRole = roleRepo.save(role);
            RoleDTO response = modelMapper.map(saveRole, RoleDTO.class);
            response.setPermissionDTOList(assignPermission(saveRole.getId(), roleDTO.getPermissionId()));
            return response;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("RoleService.createRole.AppException.message", null));
        }
    }

    private List<PermissionDTO> assignPermission(Long roleId, List<Long> permissionIds) throws InvalidArgumentException {
        List<Permission> validPermissions = permissionRepo.findAllById(permissionIds);
        if (validPermissions.isEmpty()) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RoleService.assignPermission.InvalidArgumentException.noValidPermissions", null));
        }

        RolePermission rolePermission = rolePermissionRepo.findByRoleId(roleId).orElse(
                RolePermission.builder()
                        .roleId(roleId)
                        .build()
        );
        rolePermission.setPermissionId(validPermissions.stream().map(Permission::getId).toList());
        rolePermissionRepo.save(rolePermission);
        return validPermissions.stream()
                .map(permission -> modelMapper.map(permission, PermissionDTO.class))
                .collect(Collectors.toList());
    }


    public ContainWithPageInformation getRoles(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Role> rolesPage = roleRepo.findAll(pageable);

        // Convert each Role entity to RoleDTO
        List<RoleDTO> roleDTOs = rolesPage.getContent().stream()
                .map(role -> modelMapper.map(role, RoleDTO.class))
                .toList();

        // Return response as a ContainWithPageInformation object
        return new ContainWithPageInformation(
                roleDTOs,
                new Pagination(rolesPage.getNumber(), rolesPage.getTotalElements(), rolesPage.getTotalPages())
        );
    }


    //    Update Role -----------------------
    public RoleDTO updateRole(RoleDTO roleDTO) throws InvalidArgumentException {
        Roles rolesName;
        try {
            rolesName = Roles.valueOf(roleDTO.getRoleName().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RoleService.global.InvalidArgumentException.message", new Object[]{roleDTO.getRoleName()}));
        }
        Role odlRole = roleRepo.findById(roleDTO.getId()).orElseThrow(() -> {
            try {
                return new InvalidArgumentException(massagesUtil.languageProcess("RoleService.updateRole.InvalidArgumentException.message", new Object[]{roleDTO.getId()}));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        odlRole.setRoleName(rolesName);
        Role updatedRole = roleRepo.save(odlRole);
        RoleDTO response = modelMapper.map(updatedRole, RoleDTO.class);
        response.setPermissionDTOList(assignPermission(odlRole.getId(), roleDTO.getPermissionId()));
        return response;
    }


}
