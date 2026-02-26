/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.auth;

import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.repository.helper.UserDetailsWithRoles;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepo extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByUsernameAndDeletedFalse(String username);

    Optional<User> findByIdAndDeletedFalse(Long id);

    List<User> findAllByDeletedFalse();

    List<User> findAllByDeletedTrue();

    List<User> findAllByActiveRoleAndDeletedFalse(Roles activeRole);

    List<User> findByIdInAndDeletedFalse(List<Long> ids);

    Page<User> findByIdInAndDeletedFalse(List<Long> ids, Pageable pageable);

    @Query("SELECT new com.upheadmanagment.millmitra.repository.helper.UserDetailsWithRoles(u.id, u.email, u.firstName, u.lastName,u.username, CAST(GROUP_CONCAT(r.roleName) AS string) ) " +
            "FROM User u JOIN UserRoles ur ON u.id = ur.userId AND ur.deleted = false LEFT JOIN Role r ON ur.roleId = r.id AND r.deleted= false WHERE u.deleted = false GROUP BY u.id")
    List<UserDetailsWithRoles> findAllUsers();

    @Query(value = "SELECT u.updated FROM User u WHERE u.username = :username AND u.deleted = false")
    boolean isUpdateUser(@Param("username") String username);

    @Query("""
            SELECT u FROM User u
            JOIN UserRoles ur ON u.id = ur.userId AND ur.deleted = false
            JOIN Role r ON ur.roleId = r.id AND r.deleted = false
            JOIN UserMill um ON u.id = um.userId AND um.deleted = false
            WHERE u.deleted = false
            AND r.roleName = :roles
            AND (LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
            AND um.millId IN :millId
            """)
    Page<User> findAllBaseOnRole(
            @Param("roles") Roles roles,
            @Param("search") String search,
            @Param("millId") List<Long> millId,
            Pageable pageable);

    @Query("""
            SELECT u FROM User u
            JOIN UserRoles ur ON u.id = ur.userId AND ur.deleted = false
            JOIN Role r ON ur.roleId = r.id AND r.deleted = false
            WHERE u.deleted = false
            AND r.roleName = :roles
            AND (LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<User> findAllBaseOnRole(
            @Param("roles") Roles roles,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN UserRoles ur ON u.id = ur.userId AND ur.deleted = false
            JOIN Role r ON ur.roleId = r.id AND r.deleted = false
            JOIN UserMill um ON u.id = um.userId AND um.deleted = false
            WHERE u.deleted = false
            AND r.roleName IN :roles
            AND um.millId IN :millIds
            """)
    List<User> findAllByRolesInAndMillIdsIn(
            @Param("roles") List<Roles> roles,
            @Param("millIds") List<Long> millIds);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN UserRoles ur ON u.id = ur.userId AND ur.deleted = false
            JOIN Role r ON ur.roleId = r.id AND r.deleted = false
            WHERE u.deleted = false
            AND r.roleName IN :roles
            """)
    List<User> findAllByRolesIn(@Param("roles") List<Roles> roles);
}
