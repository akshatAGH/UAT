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
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Retailer;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.features.contactmanagement.RetailerRepo;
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
 * RetailerService - Service class for managing Retailers.
 *
 * @implNote Retailer uses Party ID as primary key (shared primary key mapping).
 * @since 17-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RetailerService extends BrokerAppBaseService {

    private final RetailerRepo retailerRepo;
    private final PartyRepo partyRepo;
    private final SegmentationRepo segmentationRepo;
    private final BrokerRepo brokerRepo;
    private final MassagesUtil massagesUtil;

    /**
     * getAllRetailers - Retrieves all retailers.
     *
     * @return List of all retailers
     */
    public ContainWithPageInformation getAllRetailers(int page, int size) {

        Pageable pageable = PageRequest.of(page, size);

        Page<Party> partyPage =
                retailerRepo.findAllActiveRetailerParties(pageable);

        List<PartyDto> partyList = partyPage.getContent().stream()
                .map(party -> {

                    PartyDto dto = mapFromPartyEntityForPurchase(party);

                    // Brokers
                    dto.setBrokers(
                            brokerRepo
                                    .findAllByIdAndPurchaseSupplierTrue(party.getBrokerIds())
                                    .stream()
                                    .map(this::mapFromBrokerEntityForPurchase)
                                    .toList()
                    );

                    // Segments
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
     * createRetailer - Creates a retailer from an existing Party.
     * <p>
     * Logic:
     * 1. Fetch Party by ID
     * 2. Validate Party exists
     * 3. Ensure Retailer does not already exist for Party
     * 4. Create and save Retailer using shared primary key
     *
     * @param partyId ID of the Party
     * @throws AppException if Party not found or Retailer already exists
     */
    @Transactional
    public void createRetailer(Long partyId) throws AppException {

        Party party = partyRepo.findById(partyId)
                .orElseThrow(() -> {
                    log.error("Party with id {} not found when creating retailer", partyId);
                    return new AppException(
                            massagesUtil.languageProcess("global.party.notFound", null)
                    );
                });

        Optional<Retailer> existingRetailerOpt = retailerRepo.findById(partyId);

        // here checking if retailer already existing
        if (existingRetailerOpt.isPresent()) {

            Retailer existingRetailer = existingRetailerOpt.get();

            // checking if retailer is not deleted
            if (!existingRetailer.isDeleted()) {
                log.error("Retailer already exists for party id {}", partyId);
                throw new AppException(
                        massagesUtil.languageProcess("global.retailer.alreadyExists", null)
                );
            }

            existingRetailer.setDeleted(false);
            retailerRepo.save(existingRetailer);

            party.setRetailer(true);
            partyRepo.save(party);

            return;
        }

        party.setRetailer(true);
        partyRepo.save(party);

        Retailer retailer = Retailer.builder()
                .party(party)
                .build();

        retailerRepo.save(retailer);
    }

    /**
     * deleteRetailer - Deletes a retailer by Party ID.
     *
     * @param partyId Party ID / Retailer ID
     * @throws AppException if Retailer not found
     */
    @Transactional
    public void deleteRetailer(Long partyId) throws AppException {

        Retailer retailer = retailerRepo.findById(partyId)
                .orElseThrow(() -> new AppException(
                        massagesUtil.languageProcess("global.retailer.notFound", null)
                ));

        Party party = partyRepo.findById(partyId)
                .orElseThrow(() -> {
                    log.error("Party with id {} not found when deleting retailer", partyId);
                    return new AppException(
                            massagesUtil.languageProcess("global.party.notFound", null)
                    );
                });

        if (retailer.isDeleted()) {
            log.error("Retailer doesn't exists for party id {}", partyId);
            throw new AppException(
                    massagesUtil.languageProcess("global.retailer.notExist", null)
            );
        } else {
            party.setRetailer(false);
            retailer.setDeleted(true);
            retailerRepo.save(retailer);
        }
    }
}
