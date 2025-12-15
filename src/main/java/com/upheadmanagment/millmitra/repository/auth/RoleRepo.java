/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.auth;

import com.upheadmanagment.millmitra.entity.auth.Role;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepo extends JpaRepository<Role, Long> {

    @Query("SELECT COUNT(r) > 0 FROM Role r WHERE r.roleName = :roleName")
    boolean roleExist(Roles roleName);

    Optional<Role> findByRoleName(Roles roleName);

    Page<Role> findAllByDeletedFalse(Pageable pageable);

    Optional<Role> findByRoleNameAndDeletedFalse(Roles role);
}
