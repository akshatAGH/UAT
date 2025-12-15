/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.prices.PriceBookDTO;
import com.upheadmanagment.millmitra.entity.prices.PriceBook;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.PriceBookRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.setting.purchase.StateService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.StateInformationFromCache;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PriceBookService extends BaseService {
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
    @Autowired
    private StateInformationFromCache stateInformationFromCache;
    @Autowired
    private MillRepo millRepo;

    /**
     * save - Saves a new or existing PriceBook.
     * Logic: If the PriceBook exists, updates its details; otherwise, creates a new one.
     *
     * @param priceBookDTO The PriceBookDTO containing the details to save.
     * @return The saved PriceBookDTO with updated state name.
     * @throws InvalidArgumentException If the state ID is invalid.
     * @throws AppException             If an error occurs during saving.
     * @throws EntityNotFoundException  If the state is not found.
     */
    @Transactional
    public PriceBookDTO save(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        State state = stateRepo.findById(priceBookDTO.getStateId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null)));
        Mill mill = millRepo.findById(priceBookDTO.getMillId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null)));
        Optional<PriceBook> existingPriceBook = priceBookRepo.findByStateIdAndMillId(state.getId(), mill.getId());
        if (existingPriceBook.isPresent()) {
            existingPriceBook.get().setDeleted(false);
            existingPriceBook.get().setPrice(priceBookDTO.getPrice());
            PriceBookDTO responseDTO = mapper.map(priceBookRepo.save(existingPriceBook.get()), PriceBookDTO.class);
            responseDTO.setStateName(this.mapFromStateEntity(state));
            responseDTO.setMill(this.mapFromMillEntity(mill));
            return responseDTO;
        }
        PriceBookDTO responseDTO = mapper.map(priceBookRepo.save(mapper.map(priceBookDTO, PriceBook.class)), PriceBookDTO.class);
        responseDTO.setStateName(this.mapFromStateEntity(state));
        responseDTO.setMill(this.mapFromMillEntity(mill));
        return responseDTO;

    }

    /**
     * update - Updates an existing PriceBook.
     * Logic: If the ID is null, calls save; otherwise, updates the existing PriceBook.
     *
     * @param priceBookDTO The PriceBookDTO containing the updated details.
     * @return The updated PriceBookDTO with updated state name.
     * @throws InvalidArgumentException If the PriceBook ID is invalid.
     * @throws AppException             If an error occurs during updating.
     * @throws EntityNotFoundException  If the state is not found.
     */
    @Transactional
    public PriceBookDTO update(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (priceBookDTO.getId() == null) {
            return save(priceBookDTO);
        }
        PriceBook existingPriceBook = priceBookRepo.findById(priceBookDTO.getId()).orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess(
                "PriceBookService.update.InvalidArgumentException.message", null)));

        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getPrice(), existingPriceBook::setPrice);

        try {
            existingPriceBook = priceBookRepo.save(existingPriceBook);
            PriceBookDTO responseDTO = mapper.map(existingPriceBook, PriceBookDTO.class);
            responseDTO.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(responseDTO.getStateId())));
            responseDTO.setMill(this.mapFromMillEntity(millRepo.findById(priceBookDTO.getMillId()).orElse(null)));
            return responseDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("PriceBookService.update.AppException.message", null));
        }
    }

    /**
     * batchUpdate - Updates multiple PriceBooks in a batch.
     * Logic: Iterates through the list of PriceBookDTOs, saving or updating each one.
     *
     * @param priceBookRequest The list of PriceBookDTOs to update.
     * @return An empty map after processing all updates.
     * <br>
     * <blockquote> This use in Flutter Application </blockquote>
     */
    @Transactional
    public Object batchUpdate(List<PriceBookDTO> priceBookRequest) {
        for (PriceBookDTO priceBookDTO : priceBookRequest) {
            if (priceBookDTO.getId() == null) {
                try {
                    save(priceBookDTO);
                    continue;
                } catch (Exception e) {
                    log.error("Error while saving price book", e);
                    continue;
                }
            }
            PriceBook existingPriceBook = priceBookRepo.findById(priceBookDTO.getId()).orElse(null);
            if (existingPriceBook == null) {
                continue;
            }
            PartialUpdateUtil.updateIfNotNull(priceBookDTO.getPrice(), existingPriceBook::setPrice);

            existingPriceBook = priceBookRepo.save(existingPriceBook);
            PriceBookDTO responseDTO = mapper.map(existingPriceBook, PriceBookDTO.class);
            responseDTO.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(responseDTO.getStateId())));
            responseDTO.setMill(this.mapFromMillEntity(millRepo.findById(priceBookDTO.getMillId()).orElse(null)));
        }
        return Map.of();
    }

    /**
     * getAll - Retrieves all PriceBooks.
     * Logic: Fetches all non-deleted PriceBooks and their last update time.
     *
     * @return A map containing the last update time and a list of PriceBookDTOs.
     */
    public Map<String, Object> getAll() {
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();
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
        return Map.of("lastUpdateTime", formattedLastUpdateTime, "priceBooks", priceBookRepo.findAllByMillIdInAndDeletedFalse(userDetails.getMills()).stream().map(priceBook -> {
            PriceBookDTO priceBookDTO = mapper.map(priceBook, PriceBookDTO.class);

            priceBookDTO.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(priceBook.getStateId())));
            priceBookDTO.setMill(this.mapFromMillEntity(millRepo.findById(priceBookDTO.getMillId()).orElse(null)));
            return priceBookDTO;
        }).toList());
    }

    /**
     * getAllInFormat - Retrieves all PriceBooks in a specific format.
     * Logic: Maps states to PriceBooks, creating new PriceBookDTOs for states without PriceBooks.
     *
     * @return A map containing the last update time and a list of formatted PriceBookDTOs.
     */
    public Map<String, Object> getAllInFormat() {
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

        List<PriceBook> priceBooks = priceBookRepo.findAllByDeletedFalse();
        Map<Long, List<PriceBookDTO>> priceBookList = millRepo.findAllByDeletedFalse().stream()
                .collect(Collectors.toMap(
                        Mill::getId,
                        mill -> stateRepo.findAllByDeletedFalse().stream()
                                .map(state -> {
                                    PriceBook entity = priceBooks.stream()
                                            .filter(pb -> pb.getStateId().equals(state.getId()) && Objects.nonNull(pb.getMillId()) && pb.getMillId().equals(mill.getId()))
                                            .findFirst()
                                            .orElse(null);

                                    PriceBookDTO dto;
                                    if (entity != null) {
                                        dto = mapper.map(entity, PriceBookDTO.class);
                                        dto.setStateName(this.mapFromStateEntity(state));
                                        dto.setMill(this.mapFromMillEntity(mill));
                                        return dto;
                                    } else {
//                                        dto = PriceBookDTO.builder()
//                                                .stateId(state.getId())
//                                                .stateName(this.mapFromStateEntity(state))
//                                                .price(BigDecimal.ZERO)
//                                                .build();
//                                        dto.setCreatedAt(LocalDateTime.now());
//                                        dto.setUpdatedAt(LocalDateTime.now());
//                                        dto.setMill(this.mapFromMillEntity(mill));
                                        return null;
                                    }
                                }).filter(Objects::nonNull)
                                .collect(Collectors.toList())
                ));

        return Map.of("lastUpdateTime", formattedLastUpdateTime, "priceBooks", priceBookList);
    }

    /**
     * getAllInFormat - Retrieves all PriceBooks in a specific format.
     * Logic: Maps states to PriceBooks, creating new PriceBookDTOs for states without PriceBooks.
     *
     * @return A map containing the last update time and a list of formatted PriceBookDTOs.
     */
    public Map<String, Object> getAllInFormatAPK() {
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();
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

        List<PriceBook> priceBooks = priceBookRepo.findAllByDeletedFalse();

        List<Map<String, Object>> priceBookList = millRepo.findAllByIdInAndDeletedFalse(userDetails.getMills()).stream()
                .map(mill -> {
                    List<PriceBookDTO> prices = stateRepo.findAllByDeletedFalse().stream()
                            .map(state -> {
                                PriceBook entity = priceBooks.stream()
                                        .filter(pb -> pb.getStateId().equals(state.getId()) &&
                                                Objects.nonNull(pb.getMillId()) &&
                                                pb.getMillId().equals(mill.getId()))
                                        .findFirst()
                                        .orElse(null);

                                PriceBookDTO dto;
                                if (entity != null) {
                                    dto = mapper.map(entity, PriceBookDTO.class);
                                    dto.setStateName(this.mapFromStateEntity(state));
                                } else {
                                    dto = PriceBookDTO.builder()
                                            .stateId(state.getId())
                                            .stateName(this.mapFromStateEntity(state))
                                            .price(BigDecimal.ZERO)
                                            .build();
                                    dto.setCreatedAt(LocalDateTime.now());
                                    dto.setUpdatedAt(LocalDateTime.now());
                                }
                                dto.setMill(this.mapFromMillEntity(mill));
                                return dto;
                            })
                            .collect(Collectors.toList());

                    Map<String, Object> millPriceMap = new HashMap<>();
                    millPriceMap.put("millName", LanguageDetect.getFieldValue(mill, "millName"));
                    millPriceMap.put("prices", prices);

                    return millPriceMap;
                })
                .toList();

        return Map.of("lastUpdateTime", formattedLastUpdateTime, "priceBooks", priceBookList);

    }

    /**
     * delete - Marks a PriceBook as deleted.
     * Logic: Fetches the PriceBook by ID, marks it as deleted, and saves it.
     *
     * @param id The ID of the PriceBook to delete.
     * @return The deleted PriceBookDTO with updated state name.
     * @throws InvalidArgumentException If the PriceBook ID is invalid.
     * @throws AppException             If an error occurs during deletion.
     */
    @Transactional
    public PriceBookDTO delete(Long id) throws InvalidArgumentException, AppException {
        PriceBook priceBook = priceBookRepo.findById(id).orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess(
                "PriceBookService.update.InvalidArgumentException.message", null)));
        priceBook.setDeleted(true);
        priceBook = priceBookRepo.save(priceBook);
        PriceBookDTO responseDTO = mapper.map(priceBook, PriceBookDTO.class);
        responseDTO.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(responseDTO.getStateId())));
        responseDTO.setMill(this.mapFromMillEntity(millRepo.findById(priceBook.getMillId()).orElse(null)));
        return responseDTO;
    }

    /**
     * revertToPreviousVersion - Reverts a PriceBook to its previous version.
     * Logic: Fetches the previous revision of the PriceBook and saves it as the current version.
     *
     * @param id The ID of the PriceBook to revert.
     * @return The reverted PriceBookDTO with updated state name.
     * @throws AppException If no previous revision is found or an error occurs during reversion.
     */
    @Transactional
    public PriceBookDTO revertToPreviousVersion(Long id) throws AppException {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> revisions = auditReader.getRevisions(PriceBook.class, id);
        if (revisions.isEmpty() || revisions.size() < 2) {
            throw new AppException(massagesUtil.languageProcess("global.revision.notFound", null));
        }
        Number previousRevision = revisions.get(revisions.size() - 2);
        PriceBook previousVersion = auditReader.find(PriceBook.class, id, previousRevision);

        if (previousVersion != null) {
            previousVersion = priceBookRepo.save(previousVersion);
            PriceBookDTO responseDTO = mapper.map(previousVersion, PriceBookDTO.class);
            responseDTO.setStateName(this.mapFromStateEntity(stateInformationFromCache.getStateFromCache(responseDTO.getStateId())));
            responseDTO.setMill(this.mapFromMillEntity(millRepo.findById(previousVersion.getMillId()).orElse(null)));
            return responseDTO;
        } else {
            throw new AppException(massagesUtil.languageProcess("global.revision.error", null));
        }
    }
}
