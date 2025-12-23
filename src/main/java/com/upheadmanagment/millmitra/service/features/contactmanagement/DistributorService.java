/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.contactmanagement;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Distributor;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.features.contactmanagement.DistributorRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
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

    private final DistributorRepo distributorRepo;
    private final PartyRepo partyRepo;
    private final MassagesUtil massagesUtil;

    /**
     * getAllDistributors - Retrieves all distributors.
     *
     * @return List of all distributors
     */
    public CustomResponseWithPage<List<PartyDto>, Object> getAllDistributors(int page, int size, Long millId) {
        Pageable pageable = PageRequest.of(page, size);

        List<Long> millIds = null;

        if (!userAuthProvider.getUserDetails().getRoles().contains("ADMIN")) {
            millIds = userAuthProvider.getUserDetails().getMills();
        } else {
            if (millId != null) {
                millIds = List.of(millId);
            }
        }

        Page<Party> partyPage = distributorRepo.findAllActiveDistributorParties(millIds, pageable);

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
    public PartyDto createDistributor(Long partyId, Long millId) {
        AtomicReference<Party> reference = new AtomicReference<>();
        distributorRepo.findByParty_IdAndMillId(partyId, millId).ifPresentOrElse(
                distributor -> {
                    if (!distributor.isDeleted()) {
                        log.error("Party Already register as a Distributor");
                        throw new RuntimeException(
                                massagesUtil.languageProcess("global.distributor.alreadyExists", null) // TODO: Massage required
                        );
                    } else {
                        distributor.setDeleted(true);
                        distributorRepo.save(distributor);
                        reference.set(distributor.getParty());
                    }
                },
                () -> partyRepo.findByIdAndDeletedFalse(partyId).ifPresentOrElse(
                        party -> {
                            Distributor distributor = Distributor.builder().millId(millId).party(party).build();
                            distributorRepo.save(distributor);
                            reference.set(party);
                        },
                        () -> {
                            log.error("Party with id {} not found when creating distributor", partyId);
                            throw new RuntimeException(
                                    massagesUtil.languageProcess("global.party.notFound", null) // TODO: Massage required
                            );
                        }
                )
        );
        return mapFromPartyEntity(reference.get());
    }

    /**
     * deleteDistributor - Deletes a distributor by Party ID.
     *
     * @param partyId Party ID / Distributor ID
     * @throws AppException if Distributor not found
     */
    @Transactional
    public void deleteDistributor(Long partyId, Long millId) throws AppException {
        Distributor distributor = distributorRepo.findByParty_IdAndMillId(partyId, millId).orElseThrow(
                () -> {
                    log.error("Distributor with party id {} not found when deleting", partyId);
                    return new AppException(massagesUtil.languageProcess("global.distributor.notFound", null));
                }
        );
        distributor.setDeleted(true);
        distributorRepo.save(distributor);
    }
}
