/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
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
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class BrokerPartyAndSegmentationService {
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
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;

    //    Broker Service
    public BrokerDTO createBroker(BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (!stateRepo.existsById(brokerDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
        }
        Broker broker = modelMapper.map(brokerDTO, Broker.class);
        try {
            if (!StringUtils.hasLength(broker.getProfileImage())) {
                broker.setProfileImage(baseUrl + "/media/broker.jpeg");
            }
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
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                        segment -> {
                            SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                            if (segmentationDTO.isPartyId()) {
                                List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                        .map(party -> {
                                            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                            partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                            List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            partyDto.setBrokers(brokers);
                                            return partyDto;
                                        }).toList();
                                segmentationDTO.setParty(partyList);
                            } else if (segmentationDTO.isBrokerId()) {
                                List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                        .map(broker1 -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                            brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                            return brokerDTO;
                                        }).toList();
                                segmentationDTO.setBroker(brokerList);
                            }
                            return segmentationDTO;
                        }
                ).toList());
            return dto;
        }).toList();

        return Map.of(
                "Content", brokerDTOS,
                "currentPage", brokerPage.getNumber() + 1,
                "totalItems", brokerPage.getTotalElements(),
                "totalPages", brokerPage.getTotalPages()
        );
    }

    public BrokerDTO updateBroker(BrokerDTO brokerDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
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
        existingBroker.setAddress(brokerDTO.getAddress());
        existingBroker.setNameHindi(brokerDTO.getNameHindi());
        existingBroker.setContactNumber(brokerDTO.getContactNumber());
        existingBroker.setWhatsappNumber(brokerDTO.getWhatsappNumber());
        existingBroker.setState(brokerDTO.getStateId());
        existingBroker.setFavourite(brokerDTO.isFavourite());
        existingBroker.setProfileImage(brokerDTO.getProfileImage());

        if (!StringUtils.hasLength(existingBroker.getProfileImage())) {
            existingBroker.setProfileImage(baseUrl + "/media/broker.jpeg");
        }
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

    private List<BrokerDTO> getAllFavoriteBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByIsFavouriteAndState(true, stateId).stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(partyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAllByIsFavourite(true).stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(partyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    public List<BrokerDTO> getAllBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByState(stateId).stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(partyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAll().stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(partyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    // Party Service
    public PartyDto createParty(PartyDto partyDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (!stateRepo.existsById(partyDto.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
        }
        Party party = modelMapper.map(partyDto, Party.class);
        try {
            if (!StringUtils.hasLength(party.getProfileImage())) {
                party.setProfileImage(baseUrl + "/media/party.jpeg");
            }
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

        List<PartyDto> partyList = partyPage.getContent().stream().map(m -> {
            PartyDto dto = modelMapper.map(m, PartyDto.class);
            dto.setStateName(
                    modelMapper.map(
                            stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                            StateDTO.class
                    )
            );
            dto.setBrokers(
                    brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                            broker -> {
                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                brokerDTO.setStateName(
                                        modelMapper.map(
                                                stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()),
                                                StateDTO.class
                                        )
                                );
                                return brokerDTO;
                            }
                    ).toList()
            );
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                        segmentation -> {
                            SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                            if (segmentationDTO.isPartyId()) {
                                List<PartyDto> allCollectPartyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                        .map(party -> {
                                            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                            partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                            List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            partyDto.setBrokers(brokers);
                                            return partyDto;
                                        }).toList();
                                segmentationDTO.setParty(allCollectPartyList);
                            } else if (segmentationDTO.isBrokerId()) {
                                List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                        .map(broker1 -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                            brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                            return brokerDTO;
                                        }).toList();
                                segmentationDTO.setBroker(brokerList);
                            }
                            return segmentationDTO;
                        }
                ).toList());
            return dto;
        }).toList();

        return Map.of(
                "Content", partyList,
                "currentPage", partyPage.getNumber() + 1,
                "totalItems", partyPage.getTotalElements(),
                "totalPages", partyPage.getTotalPages()
        );
    }

    public PartyDto updateParty(PartyDto partyDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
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
        existingParty.setAddress(partyDTO.getAddress());
        existingParty.setNameHindi(partyDTO.getNameHindi());
        existingParty.setContactNumber(partyDTO.getContactNumber());
        existingParty.setWhatsappNumber(partyDTO.getWhatsappNumber());
        existingParty.setState(partyDTO.getStateId());
        existingParty.setFavourite(partyDTO.isFavourite());
        existingParty.setProfileImage(partyDTO.getProfileImage());

        try {
            if (!StringUtils.hasLength(existingParty.getProfileImage())) {
                existingParty.setProfileImage(baseUrl + "/media/party.jpeg");
            }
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

    private List<PartyDto> getAllFavoriteParty(Long stateId) {
        if (stateId != null) {
            return partyRepo.findAllByIsFavouriteAndState(true, stateId).stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setStateName(
                                                    modelMapper.map(
                                                            stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()),
                                                            StateDTO.class
                                                    )
                                            );
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> allCollectPartyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(allCollectPartyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return partyRepo.findAllByIsFavourite(true).stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setStateName(
                                                    modelMapper.map(
                                                            stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()),
                                                            StateDTO.class
                                                    )
                                            );
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> allCollectPartyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(allCollectPartyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    public List<PartyDto> getAllParty(Long stateId) {
        if (stateId != null) {
            return partyRepo.findAllByState(stateId).stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setStateName(
                                                    modelMapper.map(
                                                            stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()),
                                                            StateDTO.class
                                                    )
                                            );
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> allCollectPartyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(allCollectPartyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return partyRepo.findAll().stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setStateName(
                                modelMapper.map(
                                        stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()),
                                        StateDTO.class
                                )
                        );
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setStateName(
                                                    modelMapper.map(
                                                            stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()),
                                                            StateDTO.class
                                                    )
                                            );
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segmentation -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> allCollectPartyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                                    return brokerDTO;
                                                                }).toList();
                                                        partyDto.setBrokers(brokers);
                                                        return partyDto;
                                                    }).toList();
                                            segmentationDTO.setParty(allCollectPartyList);
                                        } else if (segmentationDTO.isBrokerId()) {
                                            List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker1.getState()).orElse(State.builder().build()), StateDTO.class));
                                                        return brokerDTO;
                                                    }).toList();
                                            segmentationDTO.setBroker(brokerList);
                                        }
                                        return segmentationDTO;
                                    }
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    // Segmentation Service
    public SegmentationDTO createSegmentation(SegmentationDTO segmentationDTO) throws InvalidArgumentException, AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Segmentation segmentation = modelMapper.map(segmentationDTO, Segmentation.class);
        try {
            if (!StringUtils.hasLength(segmentation.getProfilePic())) {
                segmentation.setProfilePic(baseUrl + "/media/segment.jpeg");
            }

            Segmentation savedSegmentation = segmentationRepo.save(segmentation);
            if (savedSegmentation.isPartyId()) {
                partyRepo.saveAll(partyRepo.findAllById(savedSegmentation.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), savedSegmentation.getId()))).toList());
            } else if (savedSegmentation.isBrokerId()) {
                brokerRepo.saveAll(brokerRepo.findAllById(savedSegmentation.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), savedSegmentation.getId()))).toList());
            }
            return modelMapper.map(savedSegmentation, SegmentationDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("SegmentationService.createSegmentationDTO.AppException.message", null));
        }
    }

    public SegmentationDTO updateSegmentation(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        oldSegmentationData.setGroupName(segmentationDTO.getGroupName());
        oldSegmentationData.setIds(segmentationDTO.getIds());
        oldSegmentationData.setPartyId(segmentationDTO.isPartyId());
        oldSegmentationData.setBrokerId(segmentationDTO.isBrokerId());

        if (oldSegmentationData.isPartyId()) {
            partyRepo.saveAll(partyRepo.findAllById(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllById(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        if (!StringUtils.hasLength(oldSegmentationData.getProfilePic())) {
            oldSegmentationData.setProfilePic(baseUrl + "/media/segment.jpeg");
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return modelMapper.map(updatedSegmentation, SegmentationDTO.class);
    }

    public SegmentationDTO deleteSegmentation(SegmentationDTO segmentationDTO) throws EntityNotFoundException {

        Segmentation segmentation = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        segmentationRepo.delete(segmentation);

        return modelMapper.map(segmentation, SegmentationDTO.class);
    }

    public Map<String, Object> getSegmentation(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = segmentationRepo.findAll(pageable);
        List<SegmentationDTO> segmentationList = segmentationPage.getContent().stream()
                .map(segmentation -> {
                    SegmentationDTO dto = modelMapper.map(segmentation, SegmentationDTO.class);
                    if (segmentation.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(segmentation.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                                brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                                return brokerDTO;
                                            }).toList();
                                    partyDto.setBrokers(brokers);
                                    return partyDto;
                                }).toList();
                        dto.setParty(partyList);
                    } else if (segmentation.isBrokerId()) {
                        List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentation.getIds()).stream()
                                .map(broker -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                    return brokerDTO;
                                }).toList();
                        dto.setBroker(brokerList);
                    }
                    return dto;
                })
                .toList();

        return Map.of(
                "Content", segmentationList,
                "currentPage", segmentationPage.getNumber() + 1,
                "totalItems", segmentationPage.getTotalElements(),
                "totalPages", segmentationPage.getTotalPages()
        );
    }

    public Map<String, List<SegmentationDTO>> getAllSegmentation() {
        List<SegmentationDTO> partySegmentationList = segmentationRepo.findAllByPartyId(true).stream().map(
                m -> {
                    SegmentationDTO dto = modelMapper.map(m, SegmentationDTO.class);
                    if (m.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(m.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                                brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                                return brokerDTO;
                                            }).toList();
                                    partyDto.setBrokers(brokers);
                                    return partyDto;
                                }).toList();
                        dto.setParty(partyList);
                    } else if (m.isBrokerId()) {
                        List<BrokerDTO> brokerList = brokerRepo.findAllById(m.getIds()).stream()
                                .map(broker -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                    return brokerDTO;
                                }).toList();
                        dto.setBroker(brokerList);
                    }
                    return dto;
                }
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByBrokerId(true).stream().map(
                m -> {
                    SegmentationDTO dto = modelMapper.map(m, SegmentationDTO.class);
                    if (m.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(m.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                                brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                                return brokerDTO;
                                            }).toList();
                                    partyDto.setBrokers(brokers);
                                    return partyDto;
                                }).toList();
                        dto.setParty(partyList);
                    } else if (m.isBrokerId()) {
                        List<BrokerDTO> brokerList = brokerRepo.findAllById(m.getIds()).stream()
                                .map(broker -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                    return brokerDTO;
                                }).toList();
                        dto.setBroker(brokerList);
                    }
                    return dto;
                }
        ).toList();

        return Map.of(
                "partySegmentationList", partySegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    private Map<String, List<SegmentationDTO>> getAllFavoriteSegmentation() {
        List<SegmentationDTO> partySegmentationList = segmentationRepo.findAllByFavoriteAndPartyId(true, true).stream().map(
                m -> {
                    SegmentationDTO dto = modelMapper.map(m, SegmentationDTO.class);
                    if (m.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(m.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                                brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                                return brokerDTO;
                                            }).toList();
                                    partyDto.setBrokers(brokers);
                                    return partyDto;
                                }).toList();
                        dto.setParty(partyList);
                    } else if (m.isBrokerId()) {
                        List<BrokerDTO> brokerList = brokerRepo.findAllById(m.getIds()).stream()
                                .map(broker -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                    return brokerDTO;
                                }).toList();
                        dto.setBroker(brokerList);
                    }
                    return dto;
                }
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByFavoriteAndBrokerId(true, true).stream().map(
                m -> {
                    SegmentationDTO dto = modelMapper.map(m, SegmentationDTO.class);
                    if (m.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(m.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setStateName(modelMapper.map(stateRepo.findById(party.getState()).orElse(State.builder().build()), StateDTO.class));
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                                brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                                return brokerDTO;
                                            }).toList();
                                    partyDto.setBrokers(brokers);
                                    return partyDto;
                                }).toList();
                        dto.setParty(partyList);
                    } else if (m.isBrokerId()) {
                        List<BrokerDTO> brokerList = brokerRepo.findAllById(m.getIds()).stream()
                                .map(broker -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                    brokerDTO.setStateName(modelMapper.map(stateRepo.findById(broker.getState()).orElse(State.builder().build()), StateDTO.class));
                                    return brokerDTO;
                                }).toList();
                        dto.setBroker(brokerList);
                    }
                    return dto;
                }
        ).toList();

        return Map.of(
                "partySegmentationList", partySegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    // Global Function
    public Map<String, Object> getAllFavoriteBrokerPartyAndSegmentation(Long stateId) {
        return Map.of(
                "broker", getAllFavoriteBroker(stateId),
                "party", getAllFavoriteParty(stateId),
                "segmentation", getAllFavoriteSegmentation()
        );
    }

    public Map<String, Object> getAlleBrokerPartyAndSegmentation(Long stateId) {
        return Map.of(
                "broker", getAllBroker(stateId),
                "party", getAllParty(stateId),
                "segmentation", getAllSegmentation()
        );
    }

    private List<Long> updateList(List<Long> Ids, Long newId) {
        if (Ids == null) {
            return List.of(newId);
        }
        HashSet<Long> brokerIdSet = new HashSet<>(Ids);
        brokerIdSet.add(newId);
        return new ArrayList<>(brokerIdSet);
    }
}