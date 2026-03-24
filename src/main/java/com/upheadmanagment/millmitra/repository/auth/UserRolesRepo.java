/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.auth;

import com.upheadmanagment.millmitra.entity.auth.UserRoles;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRolesRepo extends JpaRepository<UserRoles, Long> {
    boolean existsByUserIdAndRoleId(Long userId, Long roleId);

    Optional<UserRoles> findByUserId(Long userId);

    Optional<UserRoles> findByUserIdAndRoleId(Long userId, Long roleId);

    List<UserRoles> findAllByUserIdAndDeletedFalse(Long id);

    List<UserRoles> findAllByRoleId(Long roleId);
}
