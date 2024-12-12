/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MerchantDTO;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.Merchant;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class MerchantService {
    @Autowired
    private MerchantRepo merchantRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    public MerchantDTO createMerchant(MerchantDTO merchantDTO) throws AppException, EntityNotFoundException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        if (!stateRepo.existsById(merchantDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
        }
        Merchant merchant = modelMapper.map(merchantDTO, Merchant.class);
        try {
            merchant = merchantRepo.save(merchant);
        } catch (Exception e) {
            log.error("Error while saving merchant", e);
            throw new AppException(massagesUtil.languageProcess("MerchantService.createMerchant.AppException.message", null));
        }
        MerchantDTO response = modelMapper.map(merchant, MerchantDTO.class);
        response.setStateName(modelMapper.map(stateRepo.findById(merchant.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException | MissingHeaderException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        return response;
    }

//    public List<MerchantDTO> getAllMerchant() throws AppException {
//        List<Merchant> merchant = merchantRepo.findAll();
//        return merchant.stream().map(m -> {
//                    MerchantDTO dto = modelMapper.map(m, MerchantDTO.class);
//                    dto.setStateName(modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> {
//                        log.info("State not found for merchant: {}", m.getId());
//                        return State.builder().build();
//                    }), StateDTO.class));
//                    return dto;
//                }
//        ).toList();
//    }

    public Map<String, Object> getAllMerchant(int page, int size) throws AppException {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<Merchant> merchantsPage = merchantRepo.findAll(pageable);

        // Convert each Merchant entity to MerchantDTO with mapped StateDTO
        List<MerchantDTO> merchantDTOs = merchantsPage.getContent().stream().map(m -> {
            MerchantDTO dto = modelMapper.map(m, MerchantDTO.class);

            // Map State entity to StateDTO
            dto.setStateName(
                    modelMapper.map(
                            stateRepo.findById(m.getState()).orElseGet(() -> {
                                log.info("State not found for merchant: {}", m.getId());
                                return State.builder().build();
                            }),
                            StateDTO.class
                    )
            );

            return dto; // Return the MerchantDTO
        }).toList();

        // Return response as a Map
        return Map.of(
                "Content", merchantDTOs,
                "currentPage", merchantsPage.getNumber() + 1,
                "totalItems", merchantsPage.getTotalElements(),
                "totalPages", merchantsPage.getTotalPages()
        );
    }


    public MerchantDTO deleteMerchant(Long id) throws EntityNotFoundException {
        Merchant merchant = merchantRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException | MissingHeaderException e) {
                        throw new RuntimeException(e);
                    }
                });
        merchantRepo.delete(merchant);
        MerchantDTO response = modelMapper.map(merchant, MerchantDTO.class);
        StateDTO stateDTO = stateRepo.findById(merchant.getState())
                .map(state -> modelMapper.map(state, StateDTO.class))
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException | MissingHeaderException e) {
                        throw new RuntimeException(e);
                    }
                });
        response.setStateName(stateDTO);

        return response;
    }


//Update Merchant-----------------------------------------------

    public MerchantDTO updateMerchant(MerchantDTO merchantDTO) throws EntityNotFoundException, AppException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        // Fetch the existing merchant by ID
        Merchant existingMerchant = merchantRepo.findById(merchantDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException | MissingHeaderException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Validate if the state ID exists
        if (!stateRepo.existsById(merchantDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
        }

        // Map fields from the provided DTO to the existing merchant
        existingMerchant.setName(merchantDTO.getName());
        existingMerchant.setNameHindi(merchantDTO.getNameHindi());
        existingMerchant.setContactNumber(merchantDTO.getContactNumber());
        existingMerchant.setWhatsappNumber(merchantDTO.getWhatsappNumber());
        existingMerchant.setState(merchantDTO.getStateId());

        // Save the updated merchant
        try {
            existingMerchant = merchantRepo.save(existingMerchant);
        } catch (Exception e) {
            log.error("Error while updating merchant", e);
            throw new AppException(massagesUtil.languageProcess("MerchantService.updateMerchant.AppException.message", null));
        }

        // Map the updated entity back to a DTO
        MerchantDTO response = modelMapper.map(existingMerchant, MerchantDTO.class);

        // Map the state entity to StateDTO
        response.setStateName(modelMapper.map(stateRepo.findById(existingMerchant.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException | MissingHeaderException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));

        return response;
    }


}
