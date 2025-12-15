/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.purchase;

import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaIdParameterDTO;
import com.upheadmanagment.millmitra.entity.settings.purchase.SaudaIdParameter;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaIdParameterRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class SaudaIdParameterService {

    @Autowired
    private SaudaIdParameterRepo saudaIdParameterRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * createSaudaIdParameter - Creates a new SaudaIdParameter.
     * <p>
     * Logic:
     * Validates the input DTO, maps it to an entity, and saves it to the database.
     *
     * @param saudaIdParameterDTO The DTO containing the details of the SaudaIdParameter to create.
     * @return The created SaudaIdParameter as a DTO.
     * @throws AppException             If an error occurs while saving the entity.
     * @throws InvalidArgumentException If the input values are invalid.
     */
    public SaudaIdParameterDTO createSaudaIdParameter(SaudaIdParameterDTO saudaIdParameterDTO) throws AppException, InvalidArgumentException {
        // Validate Separator value
        if (!validSeparator(String.valueOf(saudaIdParameterDTO.getFieldSeparator()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSeparator.invalidSeparator.message", new Object[]{saudaIdParameterDTO.getFieldSeparator()}));
        }
        // Validate SuffixFiledType values (for suffix and randomValue)
        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getSuffix()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSuffix.invalidSeparator.message", new Object[]{saudaIdParameterDTO.getSuffix()}));
        }

        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getRandomValue()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getRandomValue.validSuffixFiledType.message", new Object[]{saudaIdParameterDTO.getRandomValue()}));
        }

        // Map DTO to entity
        SaudaIdParameter saudaIdParameter = modelMapper.map(saudaIdParameterDTO, SaudaIdParameter.class);
        saudaIdParameter.setFieldSeparator(Separator.valueOf(saudaIdParameterDTO.getFieldSeparator()));

        try {
            // Save entity to the database
            saudaIdParameter = saudaIdParameterRepo.save(saudaIdParameter);
        } catch (Exception e) {
            log.error("Error while saving SaudaIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("SaudaIdParameterService.createSaudaIdParameter.AppException.message", null));
        }

        // Map entity back to DTO and return
        return modelMapper.map(saudaIdParameter, SaudaIdParameterDTO.class);
    }

    /**
     * getAllSaudaIdParameters - Retrieves all SaudaIdParameters.
     * <p>
     * Logic:
     * Fetches all SaudaIdParameter entities from the database and maps them to DTOs.
     *
     * @return A list of all SaudaIdParameters as DTOs.
     */
    //Get All ====================================================
    public List<SaudaIdParameterDTO> getAllSaudaIdParameters() {
        List<SaudaIdParameter> saudaIdParametersPage = saudaIdParameterRepo.findAll();

        return saudaIdParametersPage.stream().map(entity -> modelMapper.map(entity, SaudaIdParameterDTO.class)).toList();
    }

    /**
     * updateSaudaIdParameter - Updates an existing SaudaIdParameter.
     * <p>
     * Logic:
     * Validates the input DTO, checks if the entity exists, updates the entity, and saves it to the database.
     *
     * @param saudaIdParameterDTO The DTO containing the updated details of the SaudaIdParameter.
     * @return The updated SaudaIdParameter as a DTO.
     * @throws EntityNotFoundException  If the SaudaIdParameter is not found.
     * @throws AppException             If an error occurs while saving the entity.
     * @throws InvalidArgumentException If the input values are invalid.
     */
    // Update ---------------=================================-------------------------------------
    public SaudaIdParameterDTO updateSaudaIdParameter(SaudaIdParameterDTO saudaIdParameterDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        // Check if the provided ID exists
        SaudaIdParameter existingSaudaIdParameter = saudaIdParameterRepo.findById(saudaIdParameterDTO.getId()).orElseThrow(() -> {
            return new EntityNotFoundException(massagesUtil.languageProcess("SaudaIdParameterService.global.EntityNotFoundException.message", null));
        });

        // Validate Separator value
        if (!validSeparator(String.valueOf(saudaIdParameterDTO.getFieldSeparator()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSeparator.invalidSeparator.message", new Object[]{saudaIdParameterDTO.getFieldSeparator()}));
        }

        // Validate SuffixFiledType values (for suffix and randomValue)
        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getSuffix()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getSuffix.invalidSeparator.message", new Object[]{saudaIdParameterDTO.getSuffix()}));
        }

        if (!isValidSuffixFiledType(String.valueOf(saudaIdParameterDTO.getRandomValue()))) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaIdParameterService.global.getRandomValue.validSuffixFiledType.message", new Object[]{saudaIdParameterDTO.getRandomValue()}));
        }

        // Update the entity with the new values
        PartialUpdateUtil.updateIfNotNull(saudaIdParameterDTO.getPrefix(), existingSaudaIdParameter::setPrefix);
        PartialUpdateUtil.updateIfNotNull(saudaIdParameterDTO.getRandomValue(), existingSaudaIdParameter::setRandomValue);
        PartialUpdateUtil.updateIfNotNull(saudaIdParameterDTO.getSuffix(), existingSaudaIdParameter::setSuffix);
        PartialUpdateUtil.updateIfNotNull(Separator.valueOf(saudaIdParameterDTO.getFieldSeparator()), existingSaudaIdParameter::setFieldSeparator);
        PartialUpdateUtil.updateIfNotNull(saudaIdParameterDTO.getSuffixLength(), existingSaudaIdParameter::setSuffixLength);
        PartialUpdateUtil.updateIfNotNull(saudaIdParameterDTO.getValueLength(), existingSaudaIdParameter::setValueLength);
        existingSaudaIdParameter.setLastSuffixSequence(null);

        try {
            // Save the updated entity to the database
            existingSaudaIdParameter = saudaIdParameterRepo.save(existingSaudaIdParameter);
        } catch (Exception e) {
            log.error("Error while updating SaudaIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("SaudaIdParameterService.updateSaudaIdParameter.AppException.message", null));
        }

        // Map the updated entity back to DTO and return
        return modelMapper.map(existingSaudaIdParameter, SaudaIdParameterDTO.class);
    }

    /**
     * deleteSaudaIdParameter - Marks a SaudaIdParameter as deleted.
     * <p>
     * Logic:
     * Fetches the SaudaIdParameter by ID, marks it as deleted, and saves the updated entity.
     *
     * @param id The ID of the SaudaIdParameter to delete.
     * @return The deleted SaudaIdParameter as a DTO.
     * @throws EntityNotFoundException If the SaudaIdParameter is not found.
     */
    //    Delete
    public SaudaIdParameterDTO deleteSaudaIdParameter(Long id) throws EntityNotFoundException {
        SaudaIdParameter saudaIdParameter = saudaIdParameterRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaIdParameterService.global.EntityNotFoundException.message", null)));
        saudaIdParameter.setDeleted(true);
        saudaIdParameter = saudaIdParameterRepo.save(saudaIdParameter);
        return modelMapper.map(saudaIdParameter, SaudaIdParameterDTO.class);
    }

    /**
     * validSeparator - Validates if the given separator value is valid.
     * <p>
     * Logic:
     * Checks if the provided separator value matches any of the defined Separator enum values.
     *
     * @param separatorValue The separator value to validate.
     * @return True if the separator value is valid, false otherwise.
     */
    // Helper method to validate Separator
    private boolean validSeparator(String separatorValue) {
        for (Separator separator : Separator.values()) {
            if (separator.name().equals(separatorValue)) {
                return true;
            }
        }
        return false;
    }

    /**
     * isValidSuffixFiledType - Validates if the given suffix value is valid.
     * <p>
     * Logic:
     * Checks if the provided suffix value matches any of the defined SuffixFiledType enum values.
     *
     * @param suffixValue The suffix value to validate.
     * @return True if the suffix value is valid, false otherwise.
     */
    // Helper method to validate SuffixFiledType
    private boolean isValidSuffixFiledType(String suffixValue) {
        for (SuffixFiledType suffixFiledType : SuffixFiledType.values()) {
            if (suffixFiledType.name().equals(suffixValue)) {
                return true;
            }
        }
        return false;
    }
}

