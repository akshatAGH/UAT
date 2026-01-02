/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Trader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TraderRepo extends JpaRepository<Trader, Long> {

    @Query("""
                select t.party
                from Trader t
                where t.deleted = false
                and (:millIds is null or t.millId in :millIds)
            """)
    Page<Party> findAllActiveTraders(@Param("millIds") List<Long> millIds, Pageable pageable);

    Optional<Trader> findByParty_IdAndMillId(Long partyId, Long millId);
}
