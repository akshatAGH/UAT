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
import com.upheadmanagment.millmitra.entity.features.contactmanagement.Trader;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.features.contactmanagement.TraderRepo;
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
 * TraderService - Service class for managing Retailers.
 *
 * @implNote Trader uses Party ID as primary key (shared primary key mapping).
 * @since 17-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TraderService extends BrokerAppBaseService {

    private final TraderRepo traderRepo;
    private final PartyRepo partyRepo;
    private final MassagesUtil massagesUtil;

    /**
     * getAllTraders - Retrieves a paginated list of all active Traders.
     * @param page
     * @param size
     * @param millId
     * @return
     */
    public CustomResponseWithPage<List<PartyDto>, Object> getAllTraders(int page, int size, Long millId) {
        Pageable pageable = PageRequest.of(page, size);

        List<Long> millIds = null;

        if (!userAuthProvider.getUserDetails().getRoles().contains("ADMIN")) {
            millIds = userAuthProvider.getUserDetails().getMills();
        } else {
            if (millId != null) {
                millIds = List.of(millId);
            }
        }

        Page<Party> partyPage = traderRepo.findAllActiveTraders(millIds, pageable);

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
     * createTrader - Creates a trader from an existing Party.
     * <p>
     * Logic:
     * 1. Fetch Party by ID
     * 2. Validate Party exists
     * 3. Ensure Trader does not already exist for Party
     * 4. Create and save Trader using shared primary key
     *
     * @param partyId ID of the Party
     */
    @Transactional
    public PartyDto createTrader(Long partyId, Long millId) {
        AtomicReference<Party> reference = new AtomicReference<>();
        traderRepo.findByParty_IdAndMillId(partyId, millId).ifPresentOrElse(
                trader -> {
                    if (!trader.isDeleted()) {
                        log.error("Party Already register as a trader");
                        throw new RuntimeException(
                                massagesUtil.languageProcess("global.trader.alreadyExists", null)
                        );
                    } else {
                        trader.setDeleted(true);
                        traderRepo.save(trader);
                        reference.set(trader.getParty());
                    }
                },
                () -> partyRepo.findByIdAndDeletedFalse(partyId).ifPresentOrElse(
                        party -> {
                            Trader trader = Trader.builder().millId(millId).party(party).build();
                            traderRepo.save(trader);
                            reference.set(party);
                        },
                        () -> {
                            log.error("Party with id {} not found when creating trader", partyId);
                            throw new RuntimeException(
                                    massagesUtil.languageProcess("global.party.notFound", null)
                            );
                        }
                )
        );
        return mapFromPartyEntity(reference.get());
    }

    /**
     * deleteTrader - Deletes a trader by Party ID.
     *
     * @param partyId Party ID / Trader ID
     * @throws AppException if Trader not found
     */
    @Transactional
    public void deleteTrader(Long partyId, Long millId) throws AppException {
        Trader trader = traderRepo.findByParty_IdAndMillId(partyId, millId).orElseThrow(
                () -> {
                    log.error("trader with party id {} not found when deleting", partyId);
                    return new AppException(massagesUtil.languageProcess("global.trader.notFound", null));
                }
        );
        trader.setDeleted(true);
        traderRepo.save(trader);
    }
}
