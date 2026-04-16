/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.purchase;

import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.QualityCardViewDTO;
import com.upheadmanagment.millmitra.entity.settings.purchase.QualityCardView;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.setting.purchase.QualityCardViewRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * QualityCardViewService - Service for CRUD operations on QualityCardView.
 *
 * @author SUNIT MAL
 * @since 16-04-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QualityCardViewService extends BaseService {

    private final QualityCardViewRepo qualityCardViewRepo;
    private final ModelMapper modelMapper;
    private final MassagesUtil massagesUtil;

    /**
     * getAll - Retrieves all non-deleted QualityCardView entries.
     *
     * @return list of QualityCardViewDTOs
     */
    public List<QualityCardViewDTO> getAll() {
        return qualityCardViewRepo.findAllByDeletedFalse()
                .stream()
                .map(entity -> modelMapper.map(entity, QualityCardViewDTO.class))
                .toList();
    }

    /**
     * create - Creates a new QualityCardView entry.
     *
     * @param dto the DTO containing viewElement to create
     * @return the created QualityCardViewDTO
     */
    public QualityCardViewDTO create(QualityCardViewDTO dto) {
        QualityCardView entity = modelMapper.map(dto, QualityCardView.class);
        entity.setId(null); // ensure new record
        QualityCardView saved = qualityCardViewRepo.save(entity);
        log.info("QualityCardView created with id={}, viewElement={}", saved.getId(), saved.getViewElement());
        return modelMapper.map(saved, QualityCardViewDTO.class);
    }

    /**
     * update - Updates an existing QualityCardView entry.
     *
     * @param dto the DTO with id and updated viewElement
     * @return the updated QualityCardViewDTO
     * @throws EntityNotFoundException if the record is not found
     */
    public QualityCardViewDTO update(QualityCardViewDTO dto) throws EntityNotFoundException {
        QualityCardView existing = qualityCardViewRepo.findById(dto.getId())
                .filter(e -> !e.isDeleted())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.not.found.message", null)));
        if (dto.getViewElement() != null) {
            existing.setViewElement(dto.getViewElement());
        }
        QualityCardView saved = qualityCardViewRepo.save(existing);
        log.info("QualityCardView updated id={}, viewElement={}", saved.getId(), saved.getViewElement());
        return modelMapper.map(saved, QualityCardViewDTO.class);
    }

    /**
     * delete - Soft-deletes a QualityCardView entry by id.
     *
     * @param id the id of the record to delete
     * @throws EntityNotFoundException if the record is not found
     */
    public void delete(Long id) throws EntityNotFoundException {
        QualityCardView existing = qualityCardViewRepo.findById(id)
                .filter(e -> !e.isDeleted())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.not.found.message", null)));
        existing.setDeleted(true);
        qualityCardViewRepo.save(existing);
        log.info("QualityCardView soft-deleted id={}", id);
    }
}

