/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign.VisitRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.VisitResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.VisitRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.HashMap;

/**
 * Service class for managing Visit entities.
 * Provides methods to create, update, retrieve, and delete Visit records.
 */
@Service
@RequiredArgsConstructor
public class VisitService extends BrokerAppBaseService {

    private final VisitRepo visitRepo;

    public VisitResponse createVisit(VisitRequest request) {
        Visit visit = modelMapper.map(request, Visit.class);
        visit.setDeleted(false);
        visit.setVisitDate(LocalDate.now());
        Visit saved = visitRepo.save(visit);
        return mapToDTO(saved);
    }

    public VisitResponse updateVisit(VisitRequest request) throws AppException {
        Visit existing = visitRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));

        // Partial updates
        PartialUpdateUtil.updateIfNotNull(request.getCurrentLocation(), existing::setCurrentLocation);
        PartialUpdateUtil.updateIfNotNull(request.getVisitTime(), existing::setVisitTime);
        PartialUpdateUtil.updateIfNotNull(request.getVisitDate(), existing::setVisitDate);
        PartialUpdateUtil.updateIfNotNull(request.getVisitStart(), existing::setVisitStart);
        PartialUpdateUtil.updateIfNotNull(request.getVisitEnd(), existing::setVisitEnd);
        PartialUpdateUtil.updateIfNotNull(request.getVisitStatus(), existing::setVisitStatus);

        Visit updated = visitRepo.save(existing);
        return mapToDTO(updated);
    }

    public VisitResponse getVisitById(Long id) throws AppException {
        Visit visit = visitRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
        return mapToDTO(visit);
    }

    public VisitResponse deleteVisit(Long id) throws AppException {
        Visit visit = visitRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
        visit.setDeleted(true);
        Visit deleted = visitRepo.save(visit);
        return mapToDTO(deleted);
    }

    public CustomResponseWithPage<List<VisitResponse>, HashMap<String, Integer>> getAllVisits(Integer page, Integer size,
                                                                                               Long userId, LocalDate visitDate, LocalDate startDate, LocalDate endDate, VisitStatus status) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<Visit> visitPage = visitRepo.findAllByDeletedFalse(userId, visitDate, startDate, endDate, status, pageable);
        List<VisitResponse> responses = visitPage.getContent().stream().map(this::mapToDTO).toList();
        HashMap<String, Integer> meta = new HashMap<>();
        meta.put("count", responses.size());
        return new CustomResponseWithPage<>(responses, new Pagination(visitPage.getNumber(), visitPage.getTotalElements(), visitPage.getTotalPages()), meta);
    }

    public CustomResponseWithPage<List<VisitResponse>, Object> getVisitsBySalesExecutiveId(Long salesExecutiveId, Integer page, Integer size) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<Visit> visitPage = visitRepo.findAllByUserIdAndDeletedFalse(salesExecutiveId, pageable);
        List<VisitResponse> responses = visitPage.getContent().stream().map(this::mapToDTO).toList();
        return new CustomResponseWithPage<>(responses, new Pagination(visitPage.getNumber(), visitPage.getTotalElements(), visitPage.getTotalPages()), null);
    }

}

