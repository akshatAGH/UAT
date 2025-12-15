/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.entity.auth.Role;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.repository.auth.RoleRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRolesRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * This class is responsible for checking if the current user has a specific role.
 * It uses Spring Security's SecurityContextHolder to get the current authentication
 * and checks the user's roles against the provided role.
 */
@Slf4j
@Component("customRoleChecker")
public class CustomRoleChecker {

    @Autowired
    private UserRolesRepo userRolesRepo;
    @Autowired
    private RoleRepo roleRepo;
    
    public boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            return false;
        }
        User user = (User) authentication.getPrincipal();
        Optional<Role> userRole = roleRepo.findByRoleName(Roles.valueOf(role));
        return userRole.filter(value -> userRolesRepo.existsByUserIdAndRoleId(user.getId(), value.getId())).isPresent();
    }


}