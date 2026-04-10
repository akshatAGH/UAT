/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PoNumberParamsDTO;
import com.upheadmanagment.millmitra.entity.settings.sales.PoNumberParams;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.sauda.sales.PoNumberParamsRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * PoNumberParamsService – Manages admin-configurable settings for PO number auto-generation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PoNumberParamsService {

    private final PoNumberParamsRepo poNumberParamsRepo;
    private final ModelMapper modelMapper;
    private final MassagesUtil massagesUtil;

    /**
     * createPoNumberParams - Creates new PO number parameters.
     *
     * @param dto the PoNumberParamsDTO containing the settings
     * @return the created PoNumberParamsDTO
     */
    public PoNumberParamsDTO createPoNumberParams(PoNumberParamsDTO dto) throws AppException, InvalidArgumentException {
        if (dto.getFieldSeparator() != null && !isValidSeparator(dto.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("PoNumberParamsService.create.InvalidArgumentException.Separator.message", null));
        }
        PoNumberParams entity = modelMapper.map(dto, PoNumberParams.class);
        if (entity.getFieldSeparator() == null) entity.setFieldSeparator(Separator.DASH);
        if (entity.getSequenceLength() == null) entity.setSequenceLength(2L);
        entity.setLastSuffixSequence(null);
        try {
            entity = poNumberParamsRepo.save(entity);
        } catch (Exception e) {
            log.error("Error while saving PoNumberParams", e);
            throw new AppException(massagesUtil.languageProcess("PoNumberParamsService.create.AppException.message", null));
        }
        return modelMapper.map(entity, PoNumberParamsDTO.class);
    }

    /**
     * getAllPoNumberParams - Retrieves all non-deleted PO number parameter records.
     *
     * @return list of PoNumberParamsDTOs
     */
    public List<PoNumberParamsDTO> getAllPoNumberParams() {
        return poNumberParamsRepo.findAllByDeletedFalse()
                .stream()
                .map(e -> modelMapper.map(e, PoNumberParamsDTO.class))
                .toList();
    }

    /**
     * updatePoNumberParams - Updates an existing PO number parameters record.
     *
     * @param dto the DTO with updated fields (id required)
     * @return the updated PoNumberParamsDTO
     */
    public PoNumberParamsDTO updatePoNumberParams(PoNumberParamsDTO dto) throws EntityNotFoundException, AppException, InvalidArgumentException {
        PoNumberParams entity = poNumberParamsRepo.findById(dto.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PoNumberParamsService.global.EntityNotFoundException.message", null)));

        if (dto.getFieldSeparator() != null && !isValidSeparator(dto.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("PoNumberParamsService.create.InvalidArgumentException.Separator.message", null));
        }

        PartialUpdateUtil.updateIfNotNull(dto.getPrefix(), entity::setPrefix);
        PartialUpdateUtil.updateIfNotNull(dto.getFieldSeparator(), entity::setFieldSeparator);
        PartialUpdateUtil.updateIfNotNull(dto.getSequenceLength(), entity::setSequenceLength);
        // Reset sequence so it starts fresh with new settings
        entity.setLastSuffixSequence(null);

        try {
            entity = poNumberParamsRepo.save(entity);
        } catch (Exception e) {
            log.error("Error while updating PoNumberParams", e);
            throw new AppException(massagesUtil.languageProcess("PoNumberParamsService.update.AppException.message", null));
        }
        return modelMapper.map(entity, PoNumberParamsDTO.class);
    }

    /**
     * deletePoNumberParams - Soft-deletes a PO number parameters record.
     *
     * @param id the ID of the record to delete
     */
    public void deletePoNumberParams(Long id) throws EntityNotFoundException {
        PoNumberParams entity = poNumberParamsRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PoNumberParamsService.global.EntityNotFoundException.message", null)));
        entity.setDeleted(true);
        poNumberParamsRepo.save(entity);
    }

    private boolean isValidSeparator(Separator separatorValue) {
        for (Separator sep : Separator.values()) {
            if (sep.equals(separatorValue)) return true;
        }
        return false;
    }
}

