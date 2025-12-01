
/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.purchase;

import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.DeliveryDateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.entity.settings.purchase.DeliveryDate;
import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.setting.DeliveryDateRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.ListUtils;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class DeliveryDateService {

    @Autowired
    DeliveryDateRepo deliveryDateRepo;
    @Autowired
    ModelMapper modelMapper;
    @Autowired
    MassagesUtil massagesUtil;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MillRepo millRepo;

    /**
     * Creates a new DeliveryDate entry.
     * <p>
     * Logic:
     * - Filters out mill IDs that already have a DeliveryDate entry.
     * - Maps the provided DTO to an entity and saves it in the database.
     * - Converts the saved entity back to a DTO.
     * - Populates the DTO with additional information about mills and their states.
     * - Handles exceptions and provides localized error messages.
     *
     * @param deliveryDateDTO The DeliveryDate data to be created.
     * @return The created DeliveryDate as a DTO.
     * @throws AppException If an error occurs during the creation process.
     */
    public DeliveryDateDTO createDeliveryDate(DeliveryDateDTO deliveryDateDTO) throws AppException {
        List<Long> filteredMillIds = deliveryDateDTO.getMillIds().stream()
                .filter(millId -> deliveryDateRepo.findByMillId(millId).isEmpty())
                .toList();
        if (filteredMillIds.isEmpty())
            return new DeliveryDateDTO();
        deliveryDateDTO.setMillIds(filteredMillIds);

        DeliveryDate deliveryDate = modelMapper.map(deliveryDateDTO, DeliveryDate.class);
        try {
            DeliveryDate savedDeliveryDate = deliveryDateRepo.save(deliveryDate);
            DeliveryDateDTO responseDTO = modelMapper.map(savedDeliveryDate, DeliveryDateDTO.class);
            responseDTO.setMills(millRepo.findAllById(savedDeliveryDate.getMillIds()).stream()
                    .map(mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                        millDTO.setState(millState);
                        return millDTO;
                    })
                    .toList());
            return responseDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("DeliveryDateService.createDeliveryDate.AppException.message", null));
        }
    }

    /**
     * Retrieves all DeliveryDate entries.
     * <p>
     * Logic:
     * - Fetches all DeliveryDate entities that are not marked as deleted.
     * - Converts each entity into a DTO.
     * - Populates the DTO with additional information about mills and their states.
     * - Returns the list of populated DTOs.
     *
     * @param page The page number for pagination (currently unused).
     * @param size The size of the page for pagination (currently unused).
     * @return A list of DeliveryDateDTOs.
     */
    public List<DeliveryDateDTO> getAllDeliveryDate(int page, int size) {
        List<DeliveryDate> deliveryDates = deliveryDateRepo.findAllByDeletedFalse();
        // Convert data into DTOs

        return deliveryDates.stream()
                .map(deliveryDate -> {
                    DeliveryDateDTO response = modelMapper.map(deliveryDate, DeliveryDateDTO.class);
                    response.setMills(millRepo.findAllById(deliveryDate.getMillIds()).stream()
                            .map(mill -> {
                                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                                millDTO.setState(millState);
                                return millDTO;
                            })
                            .toList());
                    return response;
                })
                .toList();
    }

    /**
     * Update DeliveryDate
     * <p>
     * Updates an existing DeliveryDate entry.
     * <p>
     * Logic:
     * - Fetches the existing DeliveryDate by ID.
     * - Updates fields like delivery date, maximum delivery date, and mill IDs.
     * - Handles deletion of mill IDs if marked for deletion.
     * - Filters out mill IDs that already have DeliveryDate entries.
     * - Saves the updated DeliveryDate entity and maps it to a DTO.
     * - Populates the DTO with additional information about mills and their states.
     * - Handles exceptions and provides localized error messages.
     *
     * @param deliveryDateDTO The DeliveryDate data to be updated.
     * @return The updated DeliveryDate as a DTO.
     * @throws InvalidArgumentException If the DeliveryDate ID is invalid.
     * @throws AppException             If an error occurs during the update process.
     */
    public DeliveryDateDTO updateDeliveryDate(DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, AppException {

        DeliveryDate existingDeliveryDate = deliveryDateRepo.findById(deliveryDateDTO.getId())
                .orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("DeliveryDateService.updateDeliveryDate.InvalidArgumentException.message", new Object[]{deliveryDateDTO.getId()})));

        // Update fields
        PartialUpdateUtil.updateIfNotNull(deliveryDateDTO.getDeliveryDate(), existingDeliveryDate::setDeliveryDate);
        PartialUpdateUtil.updateIfNotNull(deliveryDateDTO.getMaximumDeliveryDate(), existingDeliveryDate::setMaximumDeliveryDate);
        if (deliveryDateDTO.isDelete())
            PartialUpdateUtil.updateIfNotNull(ListUtils.removeList(existingDeliveryDate.getMillIds(), deliveryDateDTO.getMillIds()), existingDeliveryDate::setMillIds);
        else {
            // Filter out mill IDs that don't exist
            List<Long> filteredMillIds = deliveryDateDTO.getMillIds().stream()
                    .filter(millId -> deliveryDateRepo.findByMillId(millId).isEmpty())
                    .toList();

            deliveryDateDTO.setMillIds(filteredMillIds);
            PartialUpdateUtil.updateIfNotNull(ListUtils.updateList(existingDeliveryDate.getMillIds(), deliveryDateDTO.getMillIds()), existingDeliveryDate::setMillIds);
        }

        try {
            DeliveryDate updatedDeliveryDate = deliveryDateRepo.save(existingDeliveryDate);
            DeliveryDateDTO response = modelMapper.map(updatedDeliveryDate, DeliveryDateDTO.class);
            response.setMills(millRepo.findAllById(updatedDeliveryDate.getMillIds()).stream()
                    .map(mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                        millDTO.setState(millState);
                        return millDTO;
                    })
                    .toList());
            return response;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("DeliveryDateService.updateDeliveryDate.AppException.message", null));
        }
    }

    /**
     * deleteDeliveryDate - Deletes a DeliveryDate entry.
     * <p>
     * Logic:
     * - Fetches the DeliveryDate entity by its ID.
     * - Marks the entity as deleted by setting the `deleted` flag to true.
     * - Saves the updated entity back to the database.
     * - Converts the updated entity into a DTO.
     * - Populates the DTO with additional information about mills and their states.
     * - Returns the populated DTO.
     *
     * @param id The ID of the DeliveryDate to be deleted.
     * @return The deleted DeliveryDate as a DTO.
     * @throws InvalidArgumentException If the DeliveryDate ID is invalid.
     */
    public DeliveryDateDTO deleteDeliveryDate(Long id) throws InvalidArgumentException {

        DeliveryDate deliveryDate = deliveryDateRepo.findById(id).orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("DeliveryDateService.updateDeliveryDate.InvalidArgumentException.message", new Object[]{id})));
        deliveryDate.setDeleted(true);
        deliveryDate = deliveryDateRepo.save(deliveryDate);
        DeliveryDateDTO response = modelMapper.map(deliveryDate, DeliveryDateDTO.class);
        response.setMills(millRepo.findAllById(deliveryDate.getMillIds()).stream()
                .map(mill -> {
                    MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                    millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                    millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                    millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                    StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                    millDTO.setState(millState);
                    return millDTO;
                })
                .toList());
        return response;
    }

}
