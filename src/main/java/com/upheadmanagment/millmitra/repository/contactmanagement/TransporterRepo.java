/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.Transporter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransporterRepo extends JpaRepository<Transporter, Long> {
    List<Transporter> findAllByFavouriteTrueAndRegionIdAndBlockFalseAndDeletedFalse(Long regionId);

    List<Transporter> findAllByIdInAndRegionIdAndBlockFalse(Collection<Long> ids, Long regionId);

    List<Transporter> findAllByIdNotInAndRegionIdAndBlockFalse(Collection<Long> ids, Long regionId);

    List<Transporter> findAllByIdNotInAndBlockFalse(Collection<Long> ids);

    List<Transporter> findAllByBlockFalseAndDeletedFalse();

    List<Transporter> findAllByRegionIdAndBlockFalseAndDeletedFalse(Long regionId);

    Optional<Transporter> findByWhatsappNumber(String whatsappNumber);

    Page<Transporter> findAllByDeletedFalse(Pageable pageable);

    @Query("SELECT t FROM Transporter t WHERE t.deleted = false AND (LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')) OR t.whatsappNumber LIKE CONCAT('%', :search, '%') OR t.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Transporter> searchAllByDeletedFalse(@Param("search") String search, Pageable pageable);

    @Query("SELECT t FROM Transporter t WHERE t.deleted = false AND (LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')) OR t.whatsappNumber LIKE CONCAT('%', :search, '%') OR t.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Transporter> searchAllByDeletedFalseList(@Param("search") String search);

    Optional<Transporter> findByIdAndDeletedFalse(Long id);

    List<Transporter> findAllByIdAndDeletedFalse(Long id);
}
