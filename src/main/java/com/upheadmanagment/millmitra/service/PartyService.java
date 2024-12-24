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
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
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
public class PartyService {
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
    @Autowired
    private PartyRepo partyRepo;

    public PartyDto createParty(PartyDto partyDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        if (!stateRepo.existsById(partyDto.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
        }
        Party party = modelMapper.map(partyDto, Party.class);
        try {
            party = partyRepo.save(party);
        } catch (Exception e) {
            log.error("Error while saving broker", e);
            throw new AppException(massagesUtil.languageProcess("PartyService.createBroker.AppException.message", null));
        }
        PartyDto response = modelMapper.map(party, PartyDto.class);
        response.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        return response;
    }

    public Map<String, Object> getAllParty(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Party> partyPage = partyRepo.findAll(pageable);

        List<BrokerDTO> brokerDTOS = partyPage.getContent().stream().map(m -> {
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
                "currentPage", partyPage.getNumber() + 1,
                "totalItems", partyPage.getTotalElements(),
                "totalPages", partyPage.getTotalPages()
        );
    }

    //
//    public Map<String, Object> getAllFavouriteBrokerWithAllowActions(Long bhaavId, boolean isFavourite) {
//        if (bhaavId != null && isFavourite) {
//            List<BhaavResponse> bhaavResponses = saudaResponseRepo.findAllByBhaavBookId(bhaavId);
//            List<Long> smsRecords = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().brokerIds(new ArrayList<>()).build()).getBrokerIds();
//            Map<Long, List<ResponseStatus>> responseBrokerIds = bhaavResponses.stream()
//                    .collect(Collectors.toMap(
//                            BhaavResponse::getBrokerId,
//                            bhaavResponse -> bhaavResponse.getBrokerStatus().equals(ResponseStatus.REQUEST) ?
//                                    List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT, ResponseStatus.NEGOTIATE) :
//                                    bhaavResponse.getBrokerStatus().equals(ResponseStatus.ACCEPT) ?
//                                            List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT) :
//                                            List.of(),
//                            (existing, replacement) -> existing
//                    ));
//
//            return Map.of(
//                    "totalBroker", brokerRepo.count(),
//                    "favouriteBroker", brokerRepo.findAll().stream().map(
//                            broker -> {
//                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
//
//                                brokerDTO.setStateName(
//                                        modelMapper.map(
//                                                stateRepo.findById(broker.getState()).orElseGet(() -> {
//                                                    log.info("State not found for broker: {}", broker.getId());
//                                                    return State.builder().build();
//                                                }),
//                                                StateDTO.class
//                                        )
//                                );
//                                brokerDTO.setAllowActions(
//                                        responseBrokerIds.containsKey(broker.getId())
//                                                ? responseBrokerIds.get(broker.getId())
//                                                : List.of(ResponseStatus.COMMIT)
//                                );
//                                brokerDTO.setSmsSent(smsRecords.contains(broker.getId()));
//                                return brokerDTO;
//                            }
//                    ).toList()
//            );
//        } else if (bhaavId != null) {
//            List<BhaavResponse> bhaavResponses = saudaResponseRepo.findAllByBhaavBookId(bhaavId);
//            Map<Long, List<ResponseStatus>> responseBrokerIds = bhaavResponses.stream()
//                    .collect(Collectors.toMap(
//                            BhaavResponse::getBrokerId,
//                            bhaavResponse -> bhaavResponse.getBrokerStatus().equals(ResponseStatus.REQUEST) ?
//                                    List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT, ResponseStatus.NEGOTIATE) :
//                                    bhaavResponse.getBrokerStatus().equals(ResponseStatus.ACCEPT) ?
//                                            List.of(ResponseStatus.COMMIT, ResponseStatus.REJECT) :
//                                            List.of(),
//                            (existing, replacement) -> existing
//                    ));
//
//            return Map.of(
//                    "totalBroker", brokerRepo.count(),
//                    "favouriteBroker", brokerRepo.findAll().stream().map(
//                            broker -> {
//                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
//
//                                brokerDTO.setStateName(
//                                        modelMapper.map(
//                                                stateRepo.findById(broker.getState()).orElseGet(() -> {
//                                                    log.info("State not found for broker: {}", broker.getId());
//                                                    return State.builder().build();
//                                                }),
//                                                StateDTO.class
//                                        )
//                                );
//                                brokerDTO.setAllowActions(
//                                        responseBrokerIds.containsKey(broker.getId())
//                                                ? responseBrokerIds.get(broker.getId())
//                                                : List.of(ResponseStatus.COMMIT)
//                                );
//                                brokerDTO.setSmsSent(false);
//                                SaudaResponseDTO dto = modelMapper.map(
//                                        saudaResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, broker.getId())
//                                                .orElse(BhaavResponse.builder().build()),
//                                        SaudaResponseDTO.class
//                                );
//                                dto.setStateName(dto.getState()!= null ? modelMapper.map(
//                                        stateRepo.findById(dto.getState()).orElse(State.builder().build()),
//                                        StateDTO.class
//                                ):null);
//                                brokerDTO.setSaudaResponse(dto);
//                                return brokerDTO;
//                            }
//                    ).toList()
//            );
//        } else {
//            return Map.of(
//                    "totalBroker", brokerRepo.count(),
//                    "favouriteBroker", brokerRepo.findAllByIsFavourite(true).stream().map(
//                            broker -> {
//                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
//
//                                brokerDTO.setStateName(
//                                        modelMapper.map(
//                                                stateRepo.findById(broker.getState()).orElseGet(() -> {
//                                                    log.info("State not found: {}", broker.getId());
//                                                    return State.builder().build();
//                                                }),
//                                                StateDTO.class
//                                        )
//                                );
//                                return brokerDTO;
//                            }
//                    ).toList()
//            );
//        }
//    }

    public PartyDto deleteBrokerParty(Long id) throws EntityNotFoundException {
        Party party = partyRepo.findById(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        partyRepo.delete(party);
        PartyDto response = modelMapper.map(party, PartyDto.class);
        StateDTO stateDTO = stateRepo.findById(party.getState())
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

    public PartyDto updateParty(PartyDto partyDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        Party existingParty = partyRepo.findById(partyDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        if (!stateRepo.existsById(partyDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
        }

        existingParty.setName(partyDTO.getName());
        existingParty.setNameHindi(partyDTO.getNameHindi());
        existingParty.setContactNumber(partyDTO.getContactNumber());
        existingParty.setWhatsappNumber(partyDTO.getWhatsappNumber());
        existingParty.setState(partyDTO.getStateId());
        existingParty.setFavourite(partyDTO.isFavourite());
        existingParty.setProfileImage(partyDTO.getProfileImage());

        try {
            existingParty = partyRepo.save(existingParty);
        } catch (Exception e) {
            log.error("Error while updating broker", e);
            throw new AppException(massagesUtil.languageProcess("BrokerService.updateBroker.AppException.message", null));
        }

        PartyDto response = modelMapper.map(existingParty, PartyDto.class);
        response.setStateName(modelMapper.map(stateRepo.findById(existingParty.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));

        return response;
    }

}
