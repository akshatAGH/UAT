/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * DistributorService - Service class for managing Distributors.
 *
 * @implNote Distributor uses Party ID as primary key (shared primary key mapping).
 * @since 17-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DistributorService extends BrokerAppBaseService {

    private final PartyRepo partyRepo;

    /**
     * getAllDistributors - Retrieves all distributors.
     *
     * @return List of all distributors
     */
    public CustomResponseWithPage<List<PartyDto>, Object> getAllDistributors(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        Page<Party> partyPage = partyRepo.findAllByDistributorTrueAndDeletedFalse(pageable);

        List<PartyDto> partyList = partyPage.getContent().stream()
                .map(this::mapFromPartyEntity)
                .toList();

        return new CustomResponseWithPage<>(
                partyList,
                new Pagination(
                        partyPage.getNumber(),
                        partyPage.getTotalElements(),
                        partyPage.getTotalPages()
                ),
                null
        );
    }

    /**
     * createDistributor - Creates a distributor from an existing Party.
     * <p>
     * Logic:
     * 1. Fetch Party by ID
     * 2. Validate Party exists
     * 3. Ensure Distributor does not already exist for Party
     * 4. Create and save Distributor using shared primary key
     *
     * @param partyId ID of the Party
     */
    @Transactional
    public PartyDto createDistributor(Long partyId) {
        AtomicReference<Party> party = new AtomicReference<>(Party.builder().build());
        partyRepo.findByIdAndDeletedFalse(partyId).ifPresent(partyEntity -> {
            partyEntity.setDistributor(true);
            party.set(partyRepo.save(partyEntity));
        });
        return mapFromPartyEntity(party.get());
    }

    /**
     * deleteDistributor - Deletes a distributor by Party ID.
     *
     * @param partyId Party ID / Distributor ID
     */
    @Transactional
    public PartyDto deleteDistributor(Long partyId) {
        AtomicReference<Party> party = new AtomicReference<>(Party.builder().build());
        partyRepo.findByIdAndDeletedFalse(partyId).ifPresent(partyEntity -> {
            partyEntity.setDistributor(false);
            party.set(partyRepo.save(partyEntity));
        });
        return mapFromPartyEntity(party.get());
    }
}
