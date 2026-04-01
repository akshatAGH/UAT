/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.upheadmanagment.millmitra.dto.request_response.tally.CollectionDTO;
import com.upheadmanagment.millmitra.entity.tally.Collection;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.tally.CollectionRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollectionService extends BaseService {

    private final CollectionRepo collectionRepo;
    private final MassagesUtil massagesUtil;

    public CollectionDTO createCollection(CollectionDTO request) {
        Collection collection = modelMapper.map(request, Collection.class);
        Collection saved = collectionRepo.save(collection);
        return mapFromCollectionEntity(saved);
    }

    public CollectionDTO updateCollection(CollectionDTO request) throws EntityNotFoundException {
        Collection collection = collectionRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));

        PartialUpdateUtil.updateIfNotNull(request.getPartyName(), collection::setPartyName);
        PartialUpdateUtil.updateIfNotNull(request.getAmount(), collection::setAmount);
        PartialUpdateUtil.updateIfNotNull(request.getCollectionDate(), collection::setCollectionDate);
        PartialUpdateUtil.updateIfNotNull(request.getPaymentMode(), collection::setPaymentMode);
        PartialUpdateUtil.updateIfNotNull(request.getReference(), collection::setReference);
        PartialUpdateUtil.updateIfNotNull(request.getRemarks(), collection::setRemarks);

        Collection updated = collectionRepo.save(collection);
        return mapFromCollectionEntity(updated);
    }

    public List<CollectionDTO> getAllCollection() {
        return collectionRepo.findAllByDeletedFalse().stream()
                .map(this::mapFromCollectionEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public CollectionDTO deleteCollection(Long id) throws EntityNotFoundException {
        Collection collection = collectionRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));

        collection.setDeleted(true);
        Collection updatedCollection = collectionRepo.save(collection);
        return mapFromCollectionEntity(updatedCollection);
    }
}
