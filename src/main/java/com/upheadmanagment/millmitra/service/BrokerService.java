/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BrokerDTO;
import com.upheadmanagment.millmitra.dto.PartyDto;
import com.upheadmanagment.millmitra.dto.SaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.Broker;
import com.upheadmanagment.millmitra.entity.SMSRecord;
import com.upheadmanagment.millmitra.entity.BhaavResponse;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.BrokerRepo;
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
import java.util.stream.Collectors;

@Slf4j
@Service
public class BrokerService {
    @Autowired
    private BrokerRepo brokerRepo;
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

    public BrokerDTO createBroker(BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        if (!stateRepo.existsById(brokerDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
        }
        Broker broker = modelMapper.map(brokerDTO, Broker.class);
        try {
            broker = brokerRepo.save(broker);
        } catch (Exception e) {
            log.error("Error while saving broker", e);
            throw new AppException(massagesUtil.languageProcess("BrokerService.createBroker.AppException.message", null));
        }
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        response.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        return response;
    }

    public Map<String, Object> getAllBroker(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Broker> brokerPage = brokerRepo.findAll(pageable);

        List<BrokerDTO> brokerDTOS = brokerPage.getContent().stream().map(m -> {
            BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);

            dto.setStateName(
                    modelMapper.map(
                            stateRepo.findById(m.getState()).orElseGet(() -> {
                                log.info("State not found with broker id: {}", m.getId());
                                return State.builder().build();
                            }),
                            StateDTO.class
                    )
            );
            return dto;
        }).toList();

        return Map.of(
                "Content", brokerDTOS,
                "currentPage", brokerPage.getNumber() + 1,
                "totalItems", brokerPage.getTotalElements(),
                "totalPages", brokerPage.getTotalPages()
        );
    }

    public Map<String, Object> getAllFavouriteBrokerWithAllowActions(Long bhaavId, boolean isFavourite) {
        if (bhaavId != null && isFavourite) {
            List<BhaavResponse> bhaavResponses = saudaResponseRepo.findAllByBhaavBookId(bhaavId);
            List<Long> smsRecords = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().brokerIds(new ArrayList<>()).build()).getBrokerIds();
            Map<Long, List<ResponseStatus>> responseBrokerIds = bhaavResponses.stream()
                    .collect(Collectors.toMap(
                            BhaavResponse::getBrokerId,
                            bhaavResponse -> bhaavResponse.getBrokerStatus().equals(ResponseStatus.REQUEST) ?
                                    List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT, ResponseStatus.NEGOTIATE) :
                                    bhaavResponse.getBrokerStatus().equals(ResponseStatus.ACCEPT) ?
                                            List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT) :
                                            List.of(),
                            (existing, replacement) -> existing
                    ));

            return Map.of(
                    "totalBroker", brokerRepo.count(),
                    "favouriteBroker", brokerRepo.findAll().stream().map(
                            broker -> {
                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);

                                brokerDTO.setStateName(
                                        modelMapper.map(
                                                stateRepo.findById(broker.getState()).orElseGet(() -> {
                                                    log.info("State not found for broker: {}", broker.getId());
                                                    return State.builder().build();
                                                }),
                                                StateDTO.class
                                        )
                                );
                                brokerDTO.setAllowActions(
                                        responseBrokerIds.containsKey(broker.getId())
                                                ? responseBrokerIds.get(broker.getId())
                                                : List.of(ResponseStatus.COMMIT)
                                );
                                brokerDTO.setSmsSent(smsRecords.contains(broker.getId()));
                                return brokerDTO;
                            }
                    ).toList()
            );
        } else if (bhaavId != null) {
            List<BhaavResponse> bhaavResponses = saudaResponseRepo.findAllByBhaavBookId(bhaavId);
            Map<Long, List<ResponseStatus>> responseBrokerIds = bhaavResponses.stream()
                    .collect(Collectors.toMap(
                            BhaavResponse::getBrokerId,
                            bhaavResponse -> bhaavResponse.getBrokerStatus().equals(ResponseStatus.REQUEST) ?
                                    List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT, ResponseStatus.NEGOTIATE) :
                                    bhaavResponse.getBrokerStatus().equals(ResponseStatus.ACCEPT) ?
                                            List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT) :
                                            List.of(),
                            (existing, replacement) -> existing
                    ));

            return Map.of(
                    "totalBroker", brokerRepo.count(),
                    "favouriteBroker", brokerRepo.findAll().stream().map(
                            broker -> {
                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);

                                brokerDTO.setStateName(
                                        modelMapper.map(
                                                stateRepo.findById(broker.getState()).orElseGet(() -> {
                                                    log.info("State not found for broker: {}", broker.getId());
                                                    return State.builder().build();
                                                }),
                                                StateDTO.class
                                        )
                                );
                                brokerDTO.setAllowActions(
                                        responseBrokerIds.containsKey(broker.getId())
                                                ? responseBrokerIds.get(broker.getId())
                                                : List.of(ResponseStatus.COMMIT)
                                );
                                brokerDTO.setSmsSent(false);
                                SaudaResponseDTO dto = modelMapper.map(
                                        saudaResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, broker.getId())
                                                .orElse(BhaavResponse.builder().build()),
                                        SaudaResponseDTO.class
                                );
                                dto.setStateName(dto.getState()!= null ? modelMapper.map(
                                        stateRepo.findById(dto.getState()).orElse(State.builder().build()),
                                        StateDTO.class
                                ):null);
                                brokerDTO.setSaudaResponse(dto);
                                return brokerDTO;
                            }
                    ).toList()
            );
        } else {
            return Map.of(
                    "totalBroker", brokerRepo.count(),
                    "favouriteBroker", brokerRepo.findAllByIsFavourite(true).stream().map(
                            broker -> {
                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);

                                brokerDTO.setStateName(
                                        modelMapper.map(
                                                stateRepo.findById(broker.getState()).orElseGet(() -> {
                                                    log.info("State not found: {}", broker.getId());
                                                    return State.builder().build();
                                                }),
                                                StateDTO.class
                                        )
                                );
                                return brokerDTO;
                            }
                    ).toList()
            );
        }
    }

    public BrokerDTO deleteBroker(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        brokerRepo.delete(broker);
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        StateDTO stateDTO = stateRepo.findById(broker.getState())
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

//Update Broker-----------------------------------------------

    public BrokerDTO updateBroker(BrokerDTO brokerDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        Broker existingBroker = brokerRepo.findById(brokerDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        if (!stateRepo.existsById(brokerDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
        }

        existingBroker.setName(brokerDTO.getName());
        existingBroker.setNameHindi(brokerDTO.getNameHindi());
        existingBroker.setContactNumber(brokerDTO.getContactNumber());
        existingBroker.setWhatsappNumber(brokerDTO.getWhatsappNumber());
        existingBroker.setState(brokerDTO.getStateId());
        existingBroker.setFavourite(brokerDTO.isFavourite());
        existingBroker.setProfileImage(brokerDTO.getProfileImage());

        try {
            existingBroker = brokerRepo.save(existingBroker);
        } catch (Exception e) {
            log.error("Error while updating broker", e);
            throw new AppException(massagesUtil.languageProcess("BrokerService.updateBroker.AppException.message", null));
        }

        BrokerDTO response = modelMapper.map(existingBroker, BrokerDTO.class);
        response.setStateName(modelMapper.map(stateRepo.findById(existingBroker.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));

        return response;
    }

}
