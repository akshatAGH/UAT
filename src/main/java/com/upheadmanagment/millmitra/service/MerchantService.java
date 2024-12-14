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
import com.upheadmanagment.millmitra.entity.SMSRecord;
import com.upheadmanagment.millmitra.entity.SaudaResponse;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import com.upheadmanagment.millmitra.repository.SMSRecordRepo;
import com.upheadmanagment.millmitra.repository.SaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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
    @Autowired
    private SaudaResponseRepo saudaResponseRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;

    public MerchantDTO createMerchant(MerchantDTO merchantDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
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
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        return response;
    }

    public Map<String, Object> getAllMerchant(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Merchant> merchantsPage = merchantRepo.findAll(pageable);

        List<MerchantDTO> merchantDTOs = merchantsPage.getContent().stream().map(m -> {
            MerchantDTO dto = modelMapper.map(m, MerchantDTO.class);

            dto.setStateName(
                    modelMapper.map(
                            stateRepo.findById(m.getState()).orElseGet(() -> {
                                log.info("State not found with merchant id: {}", m.getId());
                                return State.builder().build();
                            }),
                            StateDTO.class
                    )
            );
            return dto;
        }).toList();

        return Map.of(
                "Content", merchantDTOs,
                "currentPage", merchantsPage.getNumber() + 1,
                "totalItems", merchantsPage.getTotalElements(),
                "totalPages", merchantsPage.getTotalPages()
        );
    }

    public List<MerchantDTO> getAllFavouriteMerchantWithAllowActions(Long bhaavId) {
        if (bhaavId != null) {
            List<SaudaResponse> saudaResponses = saudaResponseRepo.findAllByBhaavBookId(bhaavId);
            List<Long> smsRecords = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().merchantIds(new ArrayList<>()).build()).getMerchantIds();
            Map<Long, List<ResponseStatus>> responseMerchantIds = saudaResponses.stream()
                    .collect(Collectors.toMap(
                            SaudaResponse::getMerchantId,
                            saudaResponse -> saudaResponse.getMerchantStatus().equals(ResponseStatus.REQUEST) ?
                                    List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT, ResponseStatus.NEGOTIATE) :
                                    saudaResponse.getMerchantStatus().equals(ResponseStatus.ACCEPT) ?
                                            List.of(ResponseStatus.ACCEPT, ResponseStatus.REJECT) :
                                            List.of(),
                            (existing, replacement) -> existing
                    ));

            return merchantRepo.findAllByIsFavourite(true).stream().map(
                    merchant -> {
                        MerchantDTO merchantDTO = modelMapper.map(merchant, MerchantDTO.class);

                        merchantDTO.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(merchant.getState()).orElseGet(() -> {
                                            log.info("State not found for merchant: {}", merchant.getId());
                                            return State.builder().build();
                                        }),
                                        StateDTO.class
                                )
                        );
                        merchantDTO.setAllowActions(
                                responseMerchantIds.containsKey(merchant.getId())
                                        ? responseMerchantIds.get(merchant.getId())
                                        : List.of(ResponseStatus.COMMIT)
                        );
                        log.info("SMS Records: {}", smsRecords.contains(merchant.getId()));
                        merchantDTO.setSmsSent(smsRecords.contains(merchant.getId()));
                        return merchantDTO;
                    }
            ).toList();
        } else {
            return merchantRepo.findAllByIsFavourite(true).stream().map(
                    merchant -> {
                        MerchantDTO merchantDTO = modelMapper.map(merchant, MerchantDTO.class);

                        merchantDTO.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(merchant.getState()).orElseGet(() -> {
                                            log.info("State not found: {}", merchant.getId());
                                            return State.builder().build();
                                        }),
                                        StateDTO.class
                                )
                        );
                        return merchantDTO;
                    }
            ).toList();
        }
    }

    public MerchantDTO deleteMerchant(Long id) throws EntityNotFoundException {
        Merchant merchant = merchantRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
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
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        response.setStateName(stateDTO);

        return response;
    }

//Update Merchant-----------------------------------------------

    public MerchantDTO updateMerchant(MerchantDTO merchantDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        Merchant existingMerchant = merchantRepo.findById(merchantDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        if (!stateRepo.existsById(merchantDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
        }

        existingMerchant.setName(merchantDTO.getName());
        existingMerchant.setNameHindi(merchantDTO.getNameHindi());
        existingMerchant.setContactNumber(merchantDTO.getContactNumber());
        existingMerchant.setWhatsappNumber(merchantDTO.getWhatsappNumber());
        existingMerchant.setState(merchantDTO.getStateId());
        existingMerchant.setFavourite(merchantDTO.isFavourite());

        try {
            existingMerchant = merchantRepo.save(existingMerchant);
        } catch (Exception e) {
            log.error("Error while updating merchant", e);
            throw new AppException(massagesUtil.languageProcess("MerchantService.updateMerchant.AppException.message", null));
        }

        MerchantDTO response = modelMapper.map(existingMerchant, MerchantDTO.class);
        response.setStateName(modelMapper.map(stateRepo.findById(existingMerchant.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));

        return response;
    }


}
