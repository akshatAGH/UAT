/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting;

import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class MillService extends BaseService {

    @Autowired
    private MillRepo millRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * createMill - Creates a new Mill entity.
     * Logic: Maps the provided MillDTO to a Mill entity, checks for duplicates, and saves the entity to the database.
     *
     * @param millDTO The MillDTO object containing the details of the mill to be created.
     * @return The created MillDTO object.
     * @throws InvalidArgumentException If a mill with the same name and city already exists.
     * @throws AppException             If an error occurs while saving the mill.
     */
    @Transactional
    public MillDTO createMill(MillDTO millDTO) throws InvalidArgumentException, AppException {
        Mill mill = modelMapper.map(millDTO, Mill.class);
        if (millRepo.existsByMillNameAndMillCityAndDeletedFalse(mill.getMillName(), mill.getMillCity()) || millRepo.existsByMillNameHindiAndMillCityHindiAndDeletedFalse(mill.getMillNameHindi(), mill.getMillCityHindi())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("MillService.createMillDTO.InvalidArgumentException.message", null));
        }
        try {
            Mill saveMill = millRepo.save(mill);
            return mapFromMillEntity(saveMill);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("MillService.createMillDTO.AppException.message", null));
        }
    }

    /**
     * getMill - Retrieves all Mill entities that are not marked as deleted.
     * Logic: Fetches all non-deleted mills, maps them to MillDTO objects, and returns them with pagination information.
     *
     * @return A ContainWithPageInformation object containing the list of MillDTOs and pagination details.
     */
    public ContainWithPageInformation getMill() {
        List<Mill> millPage = millRepo.findAllByDeletedFalse();

        List<MillDTO> millDTOS = millPage.stream()
                .map(this::mapFromMillEntity)
                .toList();

        return new ContainWithPageInformation(
                millDTOS,
                new Pagination(0, millPage.size(), 0)
        );
    }

    /**
     * getMillSpecificBackend - Retrieves a paginated list of Mill entities.
     * Logic: Fetches non-deleted mills based on the provided page and size, maps them to MillDTO objects, and returns them with pagination information.
     *
     * @param page The page number to retrieve.
     * @param size The number of records per page.
     * @return A ContainWithPageInformation object containing the list of MillDTOs and pagination details.
     */
    public ContainWithPageInformation getMillSpecificBackend(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Mill> millPage = millRepo.findAllByDeletedFalse(pageable);

        List<MillDTO> millDTOS = millPage.getContent().stream()
                .map(this::mapFromMillEntitySpecificBackend)
                .toList();

        return new ContainWithPageInformation(
                millDTOS,
                new Pagination(millPage.getNumber(), millPage.getTotalElements(), millPage.getTotalPages())
        );
    }

    /**
     * updateMill - Updates an existing Mill entity.
     * Logic: Fetches the existing mill by ID, updates its fields with non-null values from the provided MillDTO, and saves the updated entity.
     *
     * @param millDTO The MillDTO object containing the updated details of the mill.
     * @return The updated MillDTO object.
     * @throws EntityNotFoundException If the mill with the given ID is not found.
     */
    @Transactional
    public MillDTO updateMill(MillDTO millDTO) throws EntityNotFoundException {
        Mill oldMillData = millRepo.findById(millDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null)));
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillName(), oldMillData::setMillName);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillNameHindi(), oldMillData::setMillNameHindi);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillAddress(), oldMillData::setMillAddress);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillAddressHindi(), oldMillData::setMillAddressHindi);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillCity(), oldMillData::setMillCity);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillCityHindi(), oldMillData::setMillCityHindi);
        PartialUpdateUtil.updateIfNotNull(millDTO.getMillState(), oldMillData::setMillState);

        Mill updatedMill = millRepo.save(oldMillData);
        return mapFromMillEntity(updatedMill);
    }

    /**
     * deleteMill - Marks a Mill entity as deleted.
     * Logic: Fetches the mill by ID, sets its deleted flag to true, and saves the updated entity.
     *
     * @param id The ID of the mill to be deleted.
     * @return The MillDTO object of the deleted mill.
     * @throws EntityNotFoundException If the mill with the given ID is not found.
     */
    public MillDTO deleteMill(Long id) throws EntityNotFoundException {

        Mill mill = millRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null)));

        mill.setDeleted(true);
        Mill deletedMill = millRepo.save(mill);
        return mapFromMillEntity(deletedMill);
    }

}

