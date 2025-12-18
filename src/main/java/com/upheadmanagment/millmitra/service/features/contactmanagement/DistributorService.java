/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.contactmanagement;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Distributor;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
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
import java.util.Optional;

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
    private final SegmentationRepo segmentationRepo;
    private final BrokerRepo brokerRepo;

    /**
     * getAllDistributors - Retrieves all distributors.
     *
     * @return List of all distributors
     */
    public ContainWithPageInformation getAllDistributors(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        Page<Party> partyPage =
                distributorRepo.findAllActiveDistributorParties(pageable);

        List<PartyDto> partyList = partyPage.getContent().stream()
                .map(party -> {

                    PartyDto dto = mapFromPartyEntityForPurchase(party);

                    dto.setBrokers(
                            brokerRepo
                                    .findAllByIdAndPurchaseSupplierTrue(party.getBrokerIds())
                                    .stream()
                                    .map(this::mapFromBrokerEntityForPurchase)
                                    .toList()
                    );

                    if (party.getSegmentIds() != null) {
                        dto.setSegments(
                                segmentationRepo
                                        .findAllByIdAndPurchaseSupplierTrue(party.getSegmentIds())
                                        .stream()
                                        .map(this::mapFromSegmentEntityForPurchase)
                                        .toList()
                        );
                    }

                    return dto;
                })
                .toList();

        return new ContainWithPageInformation(
                partyList,
                new Pagination(
                        partyPage.getNumber(),
                        partyPage.getTotalElements(),
                        partyPage.getTotalPages()
                )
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
     * @throws AppException if Party not found or Distributor already exists
     */
    @Transactional
    public void createDistributor(Long partyId) throws AppException {

        Party party = partyRepo.findById(partyId)
                .orElseThrow(() -> {
                    log.error("Party with id {} not found when creating distributor", partyId);
                    return new AppException(
                            massagesUtil.languageProcess("global.party.notFound", null)
                    );
                });

        Optional<Distributor> existingDistributorOpt = distributorRepo.findById(partyId);

        // here checking if distributor already existing
        if (existingDistributorOpt.isPresent()) {

            Distributor existingDistributor = existingDistributorOpt.get();

            // checking if distributor is not deleted
            if (!existingDistributor.isDeleted()) {
                log.error("Distributor already exists for party id {}", partyId);
                throw new AppException(
                        massagesUtil.languageProcess("global.distributor.alreadyExists", null)
                );
            }

            existingDistributor.setDeleted(false);
            distributorRepo.save(existingDistributor);

            party.setDistributor(true);
            partyRepo.save(party);

            return;
        }

        party.setDistributor(true);
        partyRepo.save(party);

        Distributor distributor = Distributor.builder()
                .party(party)
                .build();
        distributorRepo.save(distributor);
    }

    /**
     * deleteDistributor - Deletes a distributor by Party ID.
     *
     * @param partyId Party ID / Distributor ID
     * @throws AppException if Distributor not found
     */
    @Transactional
    public void deleteDistributor(Long partyId) throws AppException {

        Distributor distributor = distributorRepo.findById(partyId)
                .orElseThrow(() -> new AppException(
                        massagesUtil.languageProcess("global.distributor.notFound", null)
                ));

        Party party = partyRepo.findById(partyId)
                .orElseThrow(() -> {
                    log.error("Party with id {} not found when deleting distributor", partyId);
                    return new AppException(
                            massagesUtil.languageProcess("global.party.notFound", null)
                    );
                });

        if (distributor.isDeleted()) {
            log.error("Distributor doesn't exists for party id {}", partyId);
            throw new AppException(
                    massagesUtil.languageProcess("global.distributor.notFound", null)
            );
        } else {
            party.setDistributor(false);
            distributor.setDeleted(true);
            distributorRepo.save(distributor);
        }
    }
}
