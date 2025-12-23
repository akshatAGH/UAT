/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Retailer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RetailerRepo extends JpaRepository<Retailer, Long> {

    @Query("""
                select r.party
                from Retailer r
                where r.deleted = false
                and (:millIds is null or r.millId in :millIds)
            """)
    Page<Party> findAllActiveRetailers(@Param("millIds") List<Long> millIds, Pageable pageable);

    Optional<Retailer> findByParty_IdAndMillId(Long partyId, Long millId);
}
