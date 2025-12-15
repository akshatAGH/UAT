/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.purchase;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.PriceBookRepo;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class StateService extends BaseService {
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private PriceBookRepo priceBookRepo;

    /**
     * getAllStates - Retrieves all states with pagination.
     * <p>
     * Logic: Fetches states from the repository, maps them to DTOs, and returns them with pagination information.
     *
     * @param page The page number to retrieve.
     * @param size The number of items per page.
     * @return ContainWithPageInformation containing the list of StateDTOs and pagination details.
     */
    // Get all States with pagination
    public ContainWithPageInformation getAllStates(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<State> statePage = stateRepo.findAllByDeletedFalse(pageable);

        // Convert each State entity to StateDTO
        List<StateDTO> stateDTOs = statePage.getContent().stream()
                .map(this::mapFromStateEntity)
                .collect(Collectors.toList());

        // Return response as a ContainWithPageInformation object
        return new ContainWithPageInformation(
                stateDTOs,
                new Pagination(statePage.getNumber(), statePage.getTotalElements(), statePage.getTotalPages())
        );
    }

    /**
     * createState - Creates a new state.
     * <p>
     * Logic: Checks if the state already exists, maps the DTO to an entity, and saves it to the repository.
     *
     * @param stateDTO The DTO containing state details.
     * @return The created StateDTO.
     * @throws InvalidArgumentException If the state already exists and is not marked as deleted.
     */
    // 2. Create State
    public StateDTO createState(StateDTO stateDTO) throws InvalidArgumentException {
//        if (stateRepo.existsByStateNameIgnoreCase(stateDTO.getStateName())) {
//            throw new InvalidArgumentException(massagesUtil.languageProcess("StateService.createState.InvalidArgumentException.message", null));
//        }
//        State state = modelMapper.map(stateDTO, State.class);
//        State savedState = stateRepo.save(state);
        State savedState = saveAndStoreCatch(stateDTO);
        return mapFromStateEntity(savedState);
    }

    /**
     * saveAndStoreCatch - Saves a state and updates the cache.
     * <p>
     * Logic: Checks if the state exists, updates its deleted status if necessary, or creates a new state.
     *
     * @param stateDTO The DTO containing state details.
     * @return The saved State entity.
     * @throws InvalidArgumentException If the state already exists and is not marked as deleted.
     */
    @CachePut(value = "state", key = "#result.id")
    public State saveAndStoreCatch(StateDTO stateDTO) throws InvalidArgumentException {
        Optional<State> stateOptional = stateRepo.findByStateNameIgnoreCase(stateDTO.getStateName());
        if (stateOptional.isPresent())
            if (!stateOptional.get().isDeleted()) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("StateService.createState.InvalidArgumentException.message", null));
            } else {
                stateOptional.get().setDeleted(false);
                return stateRepo.save(stateOptional.get());
            }
        State state = modelMapper.map(stateDTO, State.class);
        return stateRepo.save(state);
    }

    /**
     * deleteState - Marks a state as deleted.
     * <p>
     * Logic: Finds the state by ID, marks it as deleted, and updates related entities.
     *
     * @param id The ID of the state to delete.
     * @return The updated StateDTO.
     * @throws EntityNotFoundException If the state with the given ID is not found.
     */
    // 3. Delete State
    @CacheEvict(value = "state", key = "#id")
    public StateDTO deleteState(Long id) throws EntityNotFoundException {
        State state = stateRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null)));
        state.setDeleted(true);
        stateRepo.save(state);
        priceBookRepo.findAllByStateId(id).forEach(priceBook -> {
            priceBook.setDeleted(true);
            priceBookRepo.save(priceBook);
        });
        return mapFromStateEntity(state);
    }

    /**
     * editAndStoreCatch - Updates a state and updates the cache.
     * <p>
     * Logic: Finds the state by ID, updates its fields if not null, and saves the changes.
     *
     * @param stateDTO The DTO containing updated state details.
     * @return The updated State entity.
     * @throws EntityNotFoundException If the state with the given ID is not found.
     */
    @CachePut(value = "state", key = "#stateDTO.id")
    public State editAndStoreCatch(StateDTO stateDTO) throws EntityNotFoundException {
        State state = stateRepo.findByIdAndDeletedFalse(stateDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null)));
        PartialUpdateUtil.updateIfNotNull(stateDTO.getStateName(), state::setStateName);
        PartialUpdateUtil.updateIfNotNull(stateDTO.getStateNameHindi(), state::setStateNameHindi);
        return stateRepo.save(state);
    }

    // 4. Edit State by ID

    /**
     * editState - Updates a state by ID.
     * <p>
     * Logic: Calls the editAndStoreCatch method to update the state and maps the result to a DTO.
     *
     * @param stateDTO The DTO containing updated state details.
     * @return The updated StateDTO.
     * @throws EntityNotFoundException If the state with the given ID is not found.
     */
    public StateDTO editState(StateDTO stateDTO) throws EntityNotFoundException {
        State updatedState = editAndStoreCatch(stateDTO);
        return mapFromStateEntity(updatedState);
    }

//    @Cacheable(value = "state", key = "#id") for getting
//    @CachePut(value = "state", key = "#state.id") for updating
}
