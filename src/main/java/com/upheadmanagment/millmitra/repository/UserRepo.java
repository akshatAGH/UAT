/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.User;
import com.upheadmanagment.millmitra.enums.Roles;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepo extends JpaRepository<User, Long> {
    Optional<User> findByUsernameAndDeletedFalse(String username);

    List<User> findAllByDeletedFalse();

    List<User> findAllByDeletedTrue();

    List<User> findAllByActiveRoleAndDeletedFalse(Roles activeRole);

    List<User> findByIdInAndDeletedFalse(List<Long> ids);
}
