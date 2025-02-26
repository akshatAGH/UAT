/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class StateService {
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

    // Get all States with pagination
    public ContainWithPageInformation getAllStates(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<State> statePage = stateRepo.findAllByDeletedFalse(pageable);

        // Convert each State entity to StateDTO
        List<StateDTO> stateDTOs = statePage.getContent().stream()
                .map(this::mapFromEntity)
                .collect(Collectors.toList());

        // Return response as a ContainWithPageInformation object
        return new ContainWithPageInformation(
                stateDTOs,
                new Pagination(statePage.getNumber(), statePage.getTotalElements(), statePage.getTotalPages())
        );
    }

    // 2. Create State
    public StateDTO createState(StateDTO stateDTO) throws InvalidArgumentException {
//        if (stateRepo.existsByStateNameIgnoreCase(stateDTO.getStateName())) {
//            throw new InvalidArgumentException(massagesUtil.languageProcess("StateService.createState.InvalidArgumentException.message", null));
//        }
//        State state = modelMapper.map(stateDTO, State.class);
//        State savedState = stateRepo.save(state);
        State savedState = saveAndStoreCatch(stateDTO);
        return mapFromEntity(savedState);
    }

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

    // 3. Delete State
    @CacheEvict(value = "state", key = "#id")
    public StateDTO deleteState(Long id) throws EntityNotFoundException {
        State state = stateRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        state.setDeleted(true);
        stateRepo.save(state);
        return mapFromEntity(state);
    }

    @CachePut(value = "state", key = "#stateDTO.id")
    public State editAndStoreCatch(StateDTO stateDTO) throws EntityNotFoundException {
        State state = stateRepo.findByIdAndDeletedFalse(stateDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        PartialUpdateUtil.updateIfNotNull(stateDTO.getStateName(), state::setStateName);
        PartialUpdateUtil.updateIfNotNull(stateDTO.getStateNameHindi(), state::setStateNameHindi);
        return stateRepo.save(state);
    }

    // 4. Edit State by ID

    public StateDTO editState(StateDTO stateDTO) throws EntityNotFoundException {
        State updatedState = editAndStoreCatch(stateDTO);
        return mapFromEntity(updatedState);
    }

    @Cacheable(value = "state", key = "#id")
    public State getStateFromCache(Long id) {
        return stateRepo.findById(id)
                .orElse(State.builder().build());
    }

    public StateDTO mapFromEntity(State state) {
        StateDTO response = modelMapper.map(state, StateDTO.class);
        response.setStateName(LanguageDetect.getFieldValue(response, "stateName"));
        return response;
    }
//    @Cacheable(value = "state", key = "#id") for getting
//    @CachePut(value = "state", key = "#state.id") for updating
}
