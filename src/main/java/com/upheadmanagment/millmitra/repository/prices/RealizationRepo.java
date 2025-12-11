/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.Realization;
import com.upheadmanagment.millmitra.enums.sales.MillType;
import com.upheadmanagment.millmitra.enums.sales.RealizationName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * RealizationRepo
 *
 * @author SUNIT MAL
 * @since 11-12-25
 */
@Repository
public interface RealizationRepo extends JpaRepository<Realization, Long> {

    /**
     * Find all realizations by mill ID.
     */
    List<Realization> findAllByMillIdAndDeletedFalse(Long millId);

    /**
     * Find all realizations.
     */
    List<Realization> findAllByDeletedFalse();

    /**
     * Find all realizations by type.
     */
    List<Realization> findAllByTypeAndDeletedFalse(MillType type);

    /**
     * Find all realizations by type and mill ID.
     */
    List<Realization> findAllByTypeAndMillIdAndDeletedFalse(MillType type, Long millId);

    /**
     * Find all realizations by type in list.
     */
    List<Realization> findAllByTypeInAndDeletedFalse(List<MillType> types);

    /**
     * Find all realizations by type in list and mill ID.
     */
    List<Realization> findAllByTypeInAndMillIdAndDeletedFalse(List<MillType> types, Long millId);

    /**
     * Find by ID and not deleted.
     */
    Optional<Realization> findByIdAndDeletedFalse(Long id);

    /**
     * Check if realization exists by name, type, and mill ID.
     */
    boolean existsByNameAndTypeAndMillIdAndDeletedFalse(RealizationName name, MillType type, Long millId);

    /**
     * Check if realization exists by name and type (without mill ID).
     */
    boolean existsByNameAndTypeAndDeletedFalse(RealizationName name, MillType type);

    /**
     * Find by name, type, and mill ID.
     */
    Optional<Realization> findByNameAndTypeAndMillIdAndDeletedFalse(RealizationName name, MillType type, Long millId);

    /**
     * Find by name and type.
     */
    Optional<Realization> findByNameAndTypeAndDeletedFalse(RealizationName name, MillType type);
}

