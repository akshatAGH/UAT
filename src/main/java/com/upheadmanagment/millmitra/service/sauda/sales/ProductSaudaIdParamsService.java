/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaIdParamsDTO;
import com.upheadmanagment.millmitra.entity.settings.sales.ProductSaudaIdParams;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaIdParamsRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class ProductSaudaIdParamsService {

    @Autowired
    private ProductSaudaIdParamsRepo productSaudaIdParamsRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * createProductSaudaIdParams - Creates a new ProductSaudaIdParams entity.
     * Logic: Validates the suffix, random value, and separator, then maps the DTO to an entity and saves it.
     *
     * @param productSaudaIdParamsDTO The DTO containing the details of the ProductSaudaIdParams to be created.
     * @return The created ProductSaudaIdParamsDTO.
     * @throws AppException             If an error occurs while saving the entity.
     * @throws InvalidArgumentException If the suffix, random value, or separator is invalid.
     */
    public ProductSaudaIdParamsDTO createProductSaudaIdParams(ProductSaudaIdParamsDTO productSaudaIdParamsDTO) throws AppException, InvalidArgumentException {
        if (!isValidSuffixFiledType(productSaudaIdParamsDTO.getSuffix()) || !isValidSuffixFiledType(productSaudaIdParamsDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Suffix-or-RandomValue.message", null));//Invalid Suffix or RandomValue
        }
        if (!validSeparator(productSaudaIdParamsDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Separator.message", null));//Invalid Separator

        }

        ProductSaudaIdParams productSaudaIdParams = modelMapper.map(productSaudaIdParamsDTO, ProductSaudaIdParams.class);
        productSaudaIdParams.setFieldSeparator(Separator.valueOf(productSaudaIdParamsDTO.getFieldSeparator().name()));

        try {
            productSaudaIdParams = productSaudaIdParamsRepo.save(productSaudaIdParams);
        } catch (Exception e) {
            log.error("Error while saving ProductSaudaIdParams", e);
            throw new AppException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.AppException.message", null));//Error while saving ProductSaudaIdParams

        }
        return modelMapper.map(productSaudaIdParams, ProductSaudaIdParamsDTO.class);
    }

    /**
     * getAllProductSaudaIdParams - Retrieves all ProductSaudaIdParams entities.
     * Logic: Fetches all non-deleted entities and maps them to DTOs.
     *
     * @return A list of ProductSaudaIdParamsDTOs.
     */
    public List<ProductSaudaIdParamsDTO> getAllProductSaudaIdParams() {
        return productSaudaIdParamsRepo.findAllByDeletedFalse().stream()
                .map(entity -> modelMapper.map(entity, ProductSaudaIdParamsDTO.class))
                .toList();
    }

    /**
     * updateProductSaudaIdParams - Updates an existing ProductSaudaIdParams entity.
     * Logic: Validates the suffix, random value, and separator, then updates the entity with non-null values from the DTO.
     *
     * @param productSaudaIdParamsDTO The DTO containing the updated details of the ProductSaudaIdParams.
     * @return The updated ProductSaudaIdParamsDTO.
     * @throws EntityNotFoundException  If the entity to be updated is not found.
     * @throws AppException             If an error occurs while updating the entity.
     * @throws InvalidArgumentException If the suffix, random value, or separator is invalid.
     */
    public ProductSaudaIdParamsDTO updateProductSaudaIdParams(ProductSaudaIdParamsDTO productSaudaIdParamsDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        ProductSaudaIdParams existingEntity = productSaudaIdParamsRepo.findById(productSaudaIdParamsDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductSaudaIdParamsService.global.EntityNotFoundException.message", null)));
        if (!isValidSuffixFiledType(productSaudaIdParamsDTO.getSuffix()) || !isValidSuffixFiledType(productSaudaIdParamsDTO.getRandomValue())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Suffix-or-RandomValue.message", null));//Invalid Suffix or RandomValue
        }
        if (!validSeparator(productSaudaIdParamsDTO.getFieldSeparator())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductSaudaIdParamsService.createProductSaudaIdParams.InvalidArgumentException.Separator.message", null));//Invalid Separator

        }

        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getPrefix(), existingEntity::setPrefix);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getRandomValue(), existingEntity::setRandomValue);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getSuffix(), existingEntity::setSuffix);
        PartialUpdateUtil.updateIfNotNull(Separator.valueOf(productSaudaIdParamsDTO.getFieldSeparator().name()), existingEntity::setFieldSeparator);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getSuffixLength(), existingEntity::setSuffixLength);
        PartialUpdateUtil.updateIfNotNull(productSaudaIdParamsDTO.getValueLength(), existingEntity::setValueLength);
        existingEntity.setLastSuffixSequence(null);

        try {
            existingEntity = productSaudaIdParamsRepo.save(existingEntity);
        } catch (Exception e) {
            log.error("Error while updating ProductSuadaIdParameter", e);
            throw new AppException(massagesUtil.languageProcess("ProductSuadaIdParameterService.updateProductSaudaIdParams.AppException.message", null));
        }

        return modelMapper.map(existingEntity, ProductSaudaIdParamsDTO.class);
    }

    /**
     * deleteProductSaudaIdParams - Marks a ProductSaudaIdParams entity as deleted.
     * Logic: Fetches the entity by ID, marks it as deleted, and saves it.
     *
     * @param id The ID of the ProductSaudaIdParams to be deleted.
     * @throws EntityNotFoundException If the entity to be deleted is not found.
     */
    public void deleteProductSaudaIdParams(Long id) throws EntityNotFoundException {
        ProductSaudaIdParams productSaudaIdParams = productSaudaIdParamsRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductSaudaIdParamsService.global.EntityNotFoundException.message", null)));
        productSaudaIdParams.setDeleted(true);
        productSaudaIdParamsRepo.save(productSaudaIdParams);
    }

    /**
     * validSeparator - Validates if the provided separator is valid.
     * Logic: Checks if the separator exists in the Separator enum.
     *
     * @param separatorValue The separator to validate.
     * @return True if the separator is valid, false otherwise.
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
     * isValidSuffixFiledType - Validates if the provided suffix field type is valid.
     * Logic: Checks if the suffix field type exists in the SuffixFiledType enum.
     *
     * @param suffixValue The suffix field type to validate.
     * @return True if the suffix field type is valid, false otherwise.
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
