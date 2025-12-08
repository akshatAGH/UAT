/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.dto.request_response.inventory.RequisitionIdParameterDTO;
import com.upheadmanagment.millmitra.entity.settings.RequisitionIdParameter;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.inventory.RequisitionIdParameterRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class RequisitionIdParameterService {

    @Autowired
    private RequisitionIdParameterRepo requisitionIdParameterRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * createRequisitionIdParameter - Creates a new requisition ID parameter.
     * <p>
     * Logic:
     * This method validates the suffix, random value, and field separator, then maps the DTO to an entity and saves it.
     *
     * @param requisitionIdParameterDTO The DTO containing requisition ID parameter details.
     * @return The created requisition ID parameter as a DTO.
     * @throws AppException             If an error occurs while saving the entity.
     * @throws InvalidArgumentException If the suffix, random value, or separator is invalid.
     */
    public RequisitionIdParameterDTO createRequisitionIdParameter(RequisitionIdParameterDTO requisitionIdParameterDTO) throws AppException, InvalidArgumentException {
        if (!isValidSuffixFiledType(requisitionIdParameterDTO.getSuffix()) || !isValidSuffixFiledType(requisitionIdParameterDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Suffix-or-RandomValue.message", null));
        }
        if (!validSeparator(requisitionIdParameterDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Separator.message", null));
        }

        RequisitionIdParameter requisitionIdParameter = modelMapper.map(requisitionIdParameterDTO, RequisitionIdParameter.class);
        requisitionIdParameter.setFieldSeparator(Separator.valueOf(requisitionIdParameterDTO.getFieldSeparator().name()));

        try {
            requisitionIdParameter = requisitionIdParameterRepo.save(requisitionIdParameter);
        } catch (Exception e) {
            log.error("Error while saving RequisitionIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("RequisitionIdParameterService.create.AppException.message", null));
        }
        return modelMapper.map(requisitionIdParameter, RequisitionIdParameterDTO.class);
    }

    /**
     * getAllRequisitionIdParameters - Retrieves all requisition ID parameters.
     * <p>
     * Logic:
     * This method fetches all requisition ID parameters from the repository and maps them to DTOs.
     *
     * @return A list of all requisition ID parameters as DTOs.
     */
    public List<RequisitionIdParameterDTO> getAllRequisitionIdParameters() {
        return requisitionIdParameterRepo.findAll().stream()
                .map(entity -> modelMapper.map(entity, RequisitionIdParameterDTO.class))
                .toList();
    }

    /**
     * updateRequisitionIdParameter - Updates an existing requisition ID parameter.
     * <p>
     * Logic:
     * This method validates the suffix, random value, and field separator, retrieves the entity by ID, updates its fields, and saves it.
     *
     * @param requisitionIdParameterDTO The DTO containing updated requisition ID parameter details.
     * @return The updated requisition ID parameter as a DTO.
     * @throws EntityNotFoundException  If the entity is not found.
     * @throws AppException             If an error occurs while updating the entity.
     * @throws InvalidArgumentException If the suffix, random value, or separator is invalid.
     */
    public RequisitionIdParameterDTO updateRequisitionIdParameter(RequisitionIdParameterDTO requisitionIdParameterDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        RequisitionIdParameter existingEntity = requisitionIdParameterRepo.findById(requisitionIdParameterDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("RequisitionIdParameterService.global.EntityNotFoundException.message", null)));

        if (!isValidSuffixFiledType(requisitionIdParameterDTO.getSuffix()) || !isValidSuffixFiledType(requisitionIdParameterDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Suffix-or-RandomValue.message", null));
        }
        if (!validSeparator(requisitionIdParameterDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("RequisitionIdParameterService.create.InvalidArgumentException.Separator.message", null));
        }

        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getPrefix(), existingEntity::setPrefix);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getRandomValue(), existingEntity::setRandomValue);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getSuffix(), existingEntity::setSuffix);
        PartialUpdateUtil.updateIfNotNull(Separator.valueOf(requisitionIdParameterDTO.getFieldSeparator().name()), existingEntity::setFieldSeparator);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getSuffixLength(), existingEntity::setSuffixLength);
        PartialUpdateUtil.updateIfNotNull(requisitionIdParameterDTO.getValueLength(), existingEntity::setValueLength);
        existingEntity.setLastSuffixSequence(null);

        try {
            existingEntity = requisitionIdParameterRepo.save(existingEntity);
        } catch (Exception e) {
            log.error("Error while updating RequisitionIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("RequisitionIdParameterService.create.AppException.message", null));
        }

        return modelMapper.map(existingEntity, RequisitionIdParameterDTO.class);
    }

    /**
     * deleteRequisitionIdParameter - Deletes a requisition ID parameter.
     * <p>
     * Logic:
     * This method retrieves the entity by ID and deletes it from the repository.
     *
     * @param id The ID of the requisition ID parameter to be deleted.
     * @throws EntityNotFoundException If the entity is not found.
     */
    public void deleteRequisitionIdParameter(Long id) throws EntityNotFoundException {
        RequisitionIdParameter requisitionIdParameter = requisitionIdParameterRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("RequisitionIdParameterService.global.EntityNotFoundException.message", null)));
        requisitionIdParameterRepo.delete(requisitionIdParameter);
    }

    /**
     * validSeparator - Validates the field separator.
     * <p>
     * Logic:
     * This method checks if the provided separator is valid by comparing it with predefined values.
     *
     * @param separatorValue The separator to be validated.
     * @return True if the separator is valid, otherwise false.
     */
    private boolean validSeparator(Separator separatorValue) {
        for (Separator separator : Separator.values()) {
            if (separator.equals(separatorValue)) {
                return true;
            }
        }
        return false;
    }

    /**
     * isValidSuffixFiledType - Validates the suffix field type.
     * <p>
     * Logic:
     * This method checks if the provided suffix field type is valid by comparing it with predefined values.
     *
     * @param suffixValue The suffix field type to be validated.
     * @return True if the suffix field type is valid, otherwise false.
     */
    private boolean isValidSuffixFiledType(SuffixFiledType suffixValue) {
        for (SuffixFiledType suffixFiledType : SuffixFiledType.values()) {
            if (suffixFiledType.equals(suffixValue)) {
                return true;
            }
        }
        return false;
    }
}
