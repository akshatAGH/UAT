/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.auth;

import com.upheadmanagment.millmitra.entity.auth.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


import java.util.List;
import java.util.Optional;

@Repository
public interface PermissionRepo extends JpaRepository<Permission, Long> {
    List<Permission> findByParentIsNullAndDeletedFalse();
    List<Permission> findByParent(Permission parent);

    Optional<Permission> findByIdAndDeletedFalse(Long id);
}
