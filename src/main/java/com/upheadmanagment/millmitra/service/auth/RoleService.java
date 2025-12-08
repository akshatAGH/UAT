/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.auth;

import com.upheadmanagment.millmitra.dto.request_response.auth.PermissionDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.RoleDTO;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.auth.Permission;
import com.upheadmanagment.millmitra.entity.auth.Role;
import com.upheadmanagment.millmitra.entity.auth.RolePermission;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.auth.PermissionRepo;
import com.upheadmanagment.millmitra.repository.auth.RolePermissionRepo;
import com.upheadmanagment.millmitra.repository.auth.RoleRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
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

    /**
     * createRole - Creates a new role.
     * <p>
     * Logic:
     * This method maps the DTO to an entity, validates the role name, checks for duplicates, and saves the role.
     * It also assigns permissions to the role.
     *
     * @param roleDTO The DTO containing role details.
     * @return The created role as a RoleDTO.
     * @throws InvalidArgumentException If the role name is invalid or already exists.
     * @throws AppException             If an error occurs while saving the role.
     */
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

    /**
     * assignPermission - Assigns permissions to a role.
     * <p>
     * Logic:
     * This method retrieves valid permissions by their IDs, creates or updates the RolePermission entity, and saves it.
     *
     * @param roleId        The ID of the role to assign permissions to.
     * @param permissionIds The list of permission IDs to assign.
     * @return A list of assigned permissions as PermissionDTOs.
     */
    private List<PermissionDTO> assignPermission(Long roleId, List<Long> permissionIds) {
        List<Permission> validPermissions = permissionRepo.findAllById(permissionIds);
        if (validPermissions.isEmpty()) {
            return List.of();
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

    /**
     * getRoles - Retrieves all roles with paginations.
     * <p>
     * Logic:
     * This method fetches all non-deleted roles from the repository, maps them to DTOs, and includes pagination details.
     *
     * @param page The page number to retrieve.
     * @param size The number of items per page.
     * @return A ContainWithPageInformation object containing the list of roles and pagination details.
     */
    public ContainWithPageInformation getRoles(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Role> rolesPage = roleRepo.findAllByDeletedFalse(pageable);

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

    /**
     * updateRole - Updates an existing role.
     * <p>
     * Logic:
     * This method validates the role name, retrieves the role by ID, updates its fields, and saves the changes.
     * It also reassigns permissions to the role.
     *
     * @param roleDTO The DTO containing updated role details.
     * @return The updated role as a RoleDTO.
     * @throws InvalidArgumentException If the role name is invalid or the role is not found.
     */
    //    Update Role -----------------------
    public RoleDTO updateRole(RoleDTO roleDTO) throws InvalidArgumentException {
        Roles rolesName;
        try {
            rolesName = Roles.valueOf(roleDTO.getRoleName().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RoleService.global.InvalidArgumentException.message", new Object[]{roleDTO.getRoleName()}));
        }
        Role odlRole = roleRepo.findById(roleDTO.getId()).orElseThrow(() -> {
            return new InvalidArgumentException(massagesUtil.languageProcess("RoleService.updateRole.InvalidArgumentException.message", new Object[]{roleDTO.getId()}));
        });
        odlRole.setRoleName(rolesName);
        Role updatedRole = roleRepo.save(odlRole);
        RoleDTO response = modelMapper.map(updatedRole, RoleDTO.class);
        response.setPermissionDTOList(assignPermission(odlRole.getId(), roleDTO.getPermissionId()));
        return response;
    }


}
