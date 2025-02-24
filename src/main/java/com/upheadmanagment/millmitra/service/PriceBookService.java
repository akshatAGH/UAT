/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.PriceBookDTO;
import com.upheadmanagment.millmitra.entity.PriceBook;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.PriceBookRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class PriceBookService {
    @Autowired
    private ModelMapper mapper;
    @Autowired
    private PriceBookRepo priceBookRepo;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private StateService stateService;
    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public PriceBookDTO save(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        State state = stateRepo.findById(priceBookDTO.getStateId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        if (priceBookRepo.existsByStateId(state.getId()))
            throw new InvalidArgumentException(massagesUtil.languageProcess("priceBookService.save.InvalidArgumentException.message", null));
        try {
            PriceBookDTO responseDTO = mapper.map(priceBookRepo.save(mapper.map(priceBookDTO, PriceBook.class)), PriceBookDTO.class);
            responseDTO.setStateName(stateService.mapFromEntity(state));
            return responseDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("PriceBookService.save.AppException.message", null));
        }
    }

    @Transactional
    public PriceBookDTO update(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException {
        PriceBook existingPriceBook = priceBookRepo.findById(priceBookDTO.getId()).orElseThrow(() -> {
            try {
                return new InvalidArgumentException(massagesUtil.languageProcess(
                        "PriceBookService.update.InvalidArgumentException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getPrice(), existingPriceBook::setPrice);

        try {
            existingPriceBook = priceBookRepo.save(existingPriceBook);
            PriceBookDTO responseDTO = mapper.map(existingPriceBook, PriceBookDTO.class);
            responseDTO.setStateName(stateService.mapFromEntity(stateService.getStateFromCache(responseDTO.getStateId())));
            return responseDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess(
                    "PriceBookService.update.AppException.message", null));
        }
    }

    @Transactional
    public Object batchUpdate(List<PriceBookDTO> priceBookRequest) {
        for (PriceBookDTO priceBookDTO : priceBookRequest) {
            PriceBook existingPriceBook = priceBookRepo.findById(priceBookDTO.getId()).orElse(null);
            if (existingPriceBook == null) {
                continue;
            }
            PartialUpdateUtil.updateIfNotNull(priceBookDTO.getPrice(), existingPriceBook::setPrice);

            existingPriceBook = priceBookRepo.save(existingPriceBook);
            PriceBookDTO responseDTO = mapper.map(existingPriceBook, PriceBookDTO.class);
            responseDTO.setStateName(stateService.mapFromEntity(stateService.getStateFromCache(responseDTO.getStateId())));
        }
        return Map.of();
    }

    public Map<String, Object> getAll() {
        LocalDateTime lastUpdateTime;
        String formattedLastUpdateTime;
        try {
            lastUpdateTime = priceBookRepo.findLastUpdateTime();
            ZonedDateTime zonedDateTime = lastUpdateTime.atZone(ZoneId.of("Asia/Kolkata"));
            formattedLastUpdateTime = zonedDateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        } catch (Exception e) {
            log.error("Error while fetching last update time", e);
            lastUpdateTime = LocalDateTime.now();
            formattedLastUpdateTime = lastUpdateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        }
        return Map.of("lastUpdateTime", formattedLastUpdateTime, "priceBooks", priceBookRepo.findAllByDeletedFalse().stream().map(priceBook -> {
            PriceBookDTO priceBookDTO = mapper.map(priceBook, PriceBookDTO.class);
            priceBookDTO.setStateName(stateService.mapFromEntity(stateService.getStateFromCache(priceBook.getStateId())));
            return priceBookDTO;
        }).toList());
    }

    @Transactional
    public PriceBookDTO delete(Long id) throws InvalidArgumentException, AppException {
        PriceBook priceBook = priceBookRepo.findById(id).orElseThrow(() -> {
            try {
                return new InvalidArgumentException(massagesUtil.languageProcess(
                        "PriceBookService.update.InvalidArgumentException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        priceBook.setDeleted(true);
        priceBook = priceBookRepo.save(priceBook);
        PriceBookDTO responseDTO = mapper.map(priceBook, PriceBookDTO.class);
        responseDTO.setStateName(stateService.mapFromEntity(stateService.getStateFromCache(responseDTO.getStateId())));
        return responseDTO;
    }

    @Transactional
    public PriceBookDTO revertToPreviousVersion(Long id) throws AppException {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> revisions = auditReader.getRevisions(PriceBook.class, id);
        if (revisions.isEmpty() || revisions.size() < 2) {
            throw new AppException("No previous version found to revert.");
        }
        Number previousRevision = revisions.get(revisions.size() - 2);
        PriceBook previousVersion = auditReader.find(PriceBook.class, id, previousRevision);

        if (previousVersion != null) {
            previousVersion = priceBookRepo.save(previousVersion);
            PriceBookDTO responseDTO = mapper.map(previousVersion, PriceBookDTO.class);
            responseDTO.setStateName(stateService.mapFromEntity(stateService.getStateFromCache(responseDTO.getStateId())));
            return responseDTO;
        } else {
            throw new AppException("Could not find the previous version.");
        }
    }
}
