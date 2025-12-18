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
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Retailer;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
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
import java.util.concurrent.atomic.AtomicReference;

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
    private final MassagesUtil massagesUtil;

    /**
     * getAllRetailers - Retrieves all retailers.
     *
     * @return List of all retailers
     */
    public CustomResponseWithPage<List<PartyDto>, Object> getAllRetailers(int page, int size, Long millId) {
        Pageable pageable = PageRequest.of(page, size);

        List<Long> millIds = null;

        if (!userAuthProvider.getUserDetails().getRoles().contains("ADMIN")) {
            millIds = userAuthProvider.getUserDetails().getMills();
        } else {
            if (millId != null) {
                millIds = List.of(millId);
            }
        }

        Page<Party> partyPage = retailerRepo.findAllActiveRetailers(millIds, pageable);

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
     * createRetailer - Creates a retailer from an existing Party.
     * <p>
     * Logic:
     * 1. Fetch Party by ID
     * 2. Validate Party exists
     * 3. Ensure Retailer does not already exist for Party
     * 4. Create and save Retailer using shared primary key
     *
     * @param partyId ID of the Party
     */
    @Transactional
    public PartyDto createRetailer(Long partyId, Long millId) {
        AtomicReference<Party> reference = new AtomicReference<>();
        retailerRepo.findByParty_IdAndMillId(partyId, millId).ifPresentOrElse(
                retailer -> {
                    if (!retailer.isDeleted()) {
                        log.error("Party Already register as a retailer");
                        throw new RuntimeException(
                                massagesUtil.languageProcess("global.retailer.alreadyExists", null) // TODO: Massage required
                        );
                    } else {
                        retailer.setDeleted(true);
                        retailerRepo.save(retailer);
                        reference.set(retailer.getParty());
                    }
                },
                () -> partyRepo.findByIdAndDeletedFalse(partyId).ifPresentOrElse(
                        party -> {
                            Retailer retailer = Retailer.builder().millId(millId).party(party).build();
                            retailerRepo.save(retailer);
                            reference.set(party);
                        },
                        () -> {
                            log.error("Party with id {} not found when creating retailer", partyId);
                            throw new RuntimeException(
                                    massagesUtil.languageProcess("global.party.notFound", null) // TODO: Massage required
                            );
                        }
                )
        );
        return mapFromPartyEntity(reference.get());
    }

    /**
     * deleteRetailer - Deletes a retailer by Party ID.
     *
     * @param partyId Party ID / Retailer ID
     * @throws AppException if Retailer not found
     */
    @Transactional
    public void deleteRetailer(Long partyId, Long millId) throws AppException {
        Retailer retailer = retailerRepo.findByParty_IdAndMillId(partyId, millId).orElseThrow(
                () -> {
                    log.error("retailer with party id {} not found when deleting", partyId);
                    return new AppException(massagesUtil.languageProcess("global.retailer.notFound", null));
                }
        );
        retailer.setDeleted(true);
        retailerRepo.save(retailer);
    }
}
