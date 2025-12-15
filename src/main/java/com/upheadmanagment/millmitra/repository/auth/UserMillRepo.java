/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.auth;

import com.upheadmanagment.millmitra.entity.auth.UserMill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserMillRepo extends JpaRepository<UserMill, Long> {
    List<UserMill> findAllByUserIdAndDeletedFalse(Long userId);

    boolean existsByUserIdAndMillId(Long userId, Long millId);

    List<UserMill> findAllByMillIdInAndDeletedFalse(Collection<Long> millIds);

    List<UserMill> findAllByDeletedFalse();

    List<UserMill> findAllByUserIdInAndDeletedFalse(List<Long> list);

    Optional<UserMill> findByUserIdAndMillIdAndDeletedFalse(Long userId, Long millId);
}
