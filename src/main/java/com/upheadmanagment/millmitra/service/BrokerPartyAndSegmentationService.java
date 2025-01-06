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
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.*;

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
    private BhaavResponseRepo bhaavResponseRepo;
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
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;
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

        PartialUpdateUtil.updateIfNotNull(brokerDTO.getName(), existingBroker::setName);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getNameHindi(), existingBroker::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAddress(), existingBroker::setAddress);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAddressHindi(), existingBroker::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getContactNumber(), existingBroker::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getWhatsappNumber(), existingBroker::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getStateId(), existingBroker::setState);
        PartialUpdateUtil.updateBooleanIfNotNull(brokerDTO.isFavourite(), existingBroker::setFavourite);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getProfileImage(), existingBroker::setProfileImage);
        PartialUpdateUtil.updateBooleanIfNotNull(brokerDTO.isBlock(), existingBroker::setBlock);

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
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(existingBroker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;
    }

    public BrokerDTO addBrokerInSegments(BrokerDTO brokerDTO) throws EntityNotFoundException {
        Broker broker = brokerRepo.findById(brokerDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        segmentationRepo.saveAll(segmentationRepo.findAllById(brokerDTO.getSegmentIds()).stream().peek(
                segmentation -> {
                    if (segmentation.isBrokerId())
                        segmentation.setIds(updateList(segmentation.getIds(), broker.getId()));
                    else
                        brokerDTO.getSegmentIds().remove(segmentation.getId());
                }
        ).toList());

        PartialUpdateUtil.updateIfNotNull(updateList(broker.getSegmentIds(), brokerDTO.getSegmentIds()), broker::setSegmentIds);
        Broker finalBroker = brokerRepo.save(broker);

        BrokerDTO response = modelMapper.map(finalBroker, BrokerDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(finalBroker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;

    }

    public Map<String, Object> getAllBroker(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Broker> brokerPage = brokerRepo.findAll(pageable);

        List<BrokerDTO> brokerDTOS = brokerPage.getContent().stream().map(m -> {
            BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
            dto.setName(LanguageDetect.getFieldValue(dto, "name"));
            dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
            StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            dto.setStateName(stateDTO);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                        segment -> {
                            SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                            segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                            segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                            if (segmentationDTO.isPartyId()) {
                                List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                        .map(party -> {
                                            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                            partyDto.setStateName(partyState);
                                            List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
                                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                            StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                            brokerDTO.setStateName(broker1State);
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
                "currentPage", brokerPage.getNumber(),
                "totalItems", brokerPage.getTotalElements(),
                "totalPages", brokerPage.getTotalPages()
        );
    }

    public BrokerDTO getBrokerById(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        BrokerDTO dto = modelMapper.map(broker, BrokerDTO.class);
        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        if (broker.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllById(broker.getSegmentIds()).stream().map(
                    segment -> {
                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                        if (segmentationDTO.isPartyId()) {
                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                    .map(party -> {
                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                        partyDto.setStateName(partyState);
                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                .map(broker1 -> {
                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                    brokerDTO.setStateName(broker1State);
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
                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                        brokerDTO.setStateName(broker1State);
                                        return brokerDTO;
                                    }).toList();
                            segmentationDTO.setBroker(brokerList);
                        }
                        return segmentationDTO;
                    }
            ).toList());
        dto.setAssociatedParties(partyRepo.findAllByBrokerId(id).stream().map(
                party -> {
                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                    partyDto.setStateName(partyState);
                    return partyDto;
                }
        ).toList());
        return dto;
    }

    private List<BrokerDTO> getAllFavoriteBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByIsFavouriteAndStateAndBlockFalse(true, stateId).stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
            return brokerRepo.findAllByIsFavouriteAndBlockFalse(true).stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
            return brokerRepo.findAllByStateAndBlockFalse(stateId).stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
            return brokerRepo.findAllByBlockFalse().stream().map(
                    m -> {
                        BrokerDTO dto = modelMapper.map(m, BrokerDTO.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;
    }

    public PartyDto updateParty(PartyDto partyDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Party existingParty = partyRepo.findById(partyDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });


        PartialUpdateUtil.updateIfNotNull(partyDTO.getName(), existingParty::setName);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getNameHindi(), existingParty::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAddress(), existingParty::setAddress);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAddressHindi(), existingParty::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getContactNumber(), existingParty::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getWhatsappNumber(), existingParty::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getStateId(), existingParty::setState);
        PartialUpdateUtil.updateBooleanIfNotNull(partyDTO.isFavourite(), existingParty::setFavourite);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getProfileImage(), existingParty::setProfileImage);
        PartialUpdateUtil.updateIfNotNull(updateList(existingParty.getSegmentIds(), partyDTO.getSegmentIds()), existingParty::setSegmentIds);
        PartialUpdateUtil.updateBooleanIfNotNull(partyDTO.isBlock(), existingParty::setBlock);

        try {
            if (!StringUtils.hasLength(existingParty.getProfileImage())) {
                existingParty.setProfileImage(baseUrl + "/media/party.jpeg");
            }
            existingParty = partyRepo.save(existingParty);
        } catch (Exception e) {
            log.error("Error while updating broker", e);
            throw new AppException(massagesUtil.languageProcess("PartyService.updateBroker.AppException.message", null));
        }

        PartyDto response = modelMapper.map(existingParty, PartyDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(existingParty.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;
    }

    public PartyDto addPartyInSegments(PartyDto partyDTO) throws EntityNotFoundException {
        Party existingParty = partyRepo.findById(partyDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        segmentationRepo.saveAll(segmentationRepo.findAllById(partyDTO.getSegmentIds()).stream().peek(
                segmentation -> {
                    if (segmentation.isPartyId())
                        segmentation.setIds(updateList(segmentation.getIds(), existingParty.getId()));
                    else
                        partyDTO.getSegmentIds().remove(segmentation.getId());
                }
        ).toList());

        PartialUpdateUtil.updateIfNotNull(updateList(existingParty.getSegmentIds(), partyDTO.getSegmentIds()), existingParty::setSegmentIds);

        Party finalParty = partyRepo.save(existingParty);
        PartyDto response = modelMapper.map(finalParty, PartyDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(finalParty.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;
    }

    public Map<String, Object> getAllParty(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Party> partyPage = partyRepo.findAll(pageable);

        List<PartyDto> partyList = partyPage.getContent().stream().map(m -> {
            PartyDto dto = modelMapper.map(m, PartyDto.class);
            dto.setName(LanguageDetect.getFieldValue(dto, "name"));
            dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
            StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            dto.setStateName(stateDTO);
            dto.setBrokers(
                    brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                            broker -> {
                                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                                brokerDTO.setStateName(brokerState);
                                return brokerDTO;
                            }
                    ).toList()
            );
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                        segment -> {
                            SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                            segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                            segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                            if (segmentationDTO.isPartyId()) {
                                List<PartyDto> partyDtos = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                        .map(party -> {
                                            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                            partyDto.setStateName(partyState);
                                            List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
                                                        return brokerDTO;
                                                    }).toList();
                                            partyDto.setBrokers(brokers);
                                            return partyDto;
                                        }).toList();
                                segmentationDTO.setParty(partyDtos);
                            } else if (segmentationDTO.isBrokerId()) {
                                List<BrokerDTO> brokerList = brokerRepo.findAllById(segmentationDTO.getIds()).stream()
                                        .map(broker1 -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                            StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                            brokerDTO.setStateName(broker1State);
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
                "currentPage", partyPage.getNumber(),
                "totalItems", partyPage.getTotalElements(),
                "totalPages", partyPage.getTotalPages()
        );
    }

    public PartyDto partGetById(Long id) throws EntityNotFoundException {
        Party party = partyRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        PartyDto dto = modelMapper.map(party, PartyDto.class);
        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        dto.setBrokers(
                brokerRepo.findAllById(party.getBrokerIds()).stream().map(
                        broker -> {
                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                            brokerDTO.setStateName(brokerState);
                            return brokerDTO;
                        }
                ).toList()
        );
        if (party.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllById(party.getSegmentIds()).stream().map(
                    segment -> {
                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                        if (segmentationDTO.isPartyId()) {
                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                    .map(e -> {
                                        PartyDto partyDto = modelMapper.map(e, PartyDto.class);
                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                        StateDTO partyState = modelMapper.map(stateRepo.findById(e.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                        partyDto.setStateName(partyState);
                                        List<BrokerDTO> brokers = brokerRepo.findAllById(e.getBrokerIds()).stream()
                                                .map(broker1 -> {
                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                    brokerDTO.setStateName(broker1State);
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
                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                        brokerDTO.setStateName(broker1State);
                                        return brokerDTO;
                                    }).toList();
                            segmentationDTO.setBroker(brokerList);
                        }
                        return segmentationDTO;
                    }
            ).toList());
        return dto;
    }

    private List<PartyDto> getAllFavoriteParty(Long stateId) {
        if (stateId != null) {
            return partyRepo.findAllByIsFavouriteAndStateAndBlockFalse(true, stateId).stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                                            brokerDTO.setStateName(brokerState);
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
            return partyRepo.findAllByIsFavouriteAndBlockFalse(true).stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                                            brokerDTO.setStateName(brokerState);
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
            return partyRepo.findAllByStateAndBlockFalse(stateId).stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                                            brokerDTO.setStateName(brokerState);
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
            return partyRepo.findAllByBlockFalse().stream().map(
                    m -> {
                        PartyDto dto = modelMapper.map(m, PartyDto.class);
                        dto.setName(LanguageDetect.getFieldValue(dto, "name"));
                        dto.setAddress(LanguageDetect.getFieldValue(dto, "address"));
                        StateDTO stateDTO = modelMapper.map(stateRepo.findById(m.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                        dto.setStateName(stateDTO);
                        dto.setBrokers(
                                brokerRepo.findAllById(m.getBrokerIds()).stream().map(
                                        broker -> {
                                            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                                            brokerDTO.setStateName(brokerState);
                                            return brokerDTO;
                                        }
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(
                                    segment -> {
                                        SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                                        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                                        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                                        if (segmentationDTO.isPartyId()) {
                                            List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                                    .map(party -> {
                                                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                                        partyDto.setStateName(partyState);
                                                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                                .map(broker1 -> {
                                                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                                    brokerDTO.setStateName(broker1State);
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
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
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
            SegmentationDTO response = modelMapper.map(savedSegmentation, SegmentationDTO.class);

            response.setGroupName(LanguageDetect.getFieldValue(response, "groupName"));
            response.setDescription(LanguageDetect.getFieldValue(response, "description"));
            if (response.isPartyId()) {
                List<PartyDto> partyList = partyRepo.findAllById(response.getIds()).stream()
                        .map(party -> {
                            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                            partyDto.setStateName(partyState);
                            List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                    .map(broker1 -> {
                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                        brokerDTO.setStateName(broker1State);
                                        return brokerDTO;
                                    }).toList();
                            partyDto.setBrokers(brokers);
                            return partyDto;
                        }).toList();
                response.setParty(partyList);
            } else if (response.isBrokerId()) {
                List<BrokerDTO> brokerList = brokerRepo.findAllById(response.getIds()).stream()
                        .map(broker1 -> {
                            BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                            StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                            broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                            brokerDTO.setStateName(broker1State);
                            return brokerDTO;
                        }).toList();
                response.setBroker(brokerList);
            }
            return response;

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
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getGroupName(), oldSegmentationData::setGroupName);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getGroupNameHindi(), oldSegmentationData::setGroupNameHindi);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getDescription(), oldSegmentationData::setDescription);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getDescriptionHindi(), oldSegmentationData::setDescriptionHindi);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getProfilePic(), oldSegmentationData::setProfilePic);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getIds(), oldSegmentationData::setIds);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isPartyId(), oldSegmentationData::setPartyId);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isBrokerId(), oldSegmentationData::setBrokerId);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isFavorite(), oldSegmentationData::setFavorite);

        if (oldSegmentationData.isPartyId()) {
            partyRepo.saveAll(partyRepo.findAllById(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllById(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        if (!StringUtils.hasLength(oldSegmentationData.getProfilePic())) {
            oldSegmentationData.setProfilePic(baseUrl + "/media/segment.jpeg");
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);

        SegmentationDTO response = modelMapper.map(updatedSegmentation, SegmentationDTO.class);

        response.setGroupName(LanguageDetect.getFieldValue(response, "groupName"));
        response.setDescription(LanguageDetect.getFieldValue(response, "description"));
        if (response.isPartyId()) {
            List<PartyDto> partyList = partyRepo.findAllById(response.getIds()).stream()
                    .map(party -> {
                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                        partyDto.setStateName(partyState);
                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                .map(broker1 -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        partyDto.setBrokers(brokers);
                        return partyDto;
                    }).toList();
            response.setParty(partyList);
        } else if (response.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllById(response.getIds()).stream()
                    .map(broker1 -> {
                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                        brokerDTO.setStateName(broker1State);
                        return brokerDTO;
                    }).toList();
            response.setBroker(brokerList);
        }
        return response;

    }

    public SegmentationDTO addIdsInSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        List<Long> allIds = updateList(oldSegmentationData.getIds(), segmentationDTO.getIds());

        PartialUpdateUtil.updateIfNotNull(allIds, oldSegmentationData::setIds);

        if (oldSegmentationData.isPartyId()) {
            partyRepo.saveAll(partyRepo.findAllById(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllById(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);

        SegmentationDTO response = modelMapper.map(updatedSegmentation, SegmentationDTO.class);

        response.setGroupName(LanguageDetect.getFieldValue(response, "groupName"));
        response.setDescription(LanguageDetect.getFieldValue(response, "description"));
        if (response.isPartyId()) {
            List<PartyDto> partyList = partyRepo.findAllById(response.getIds()).stream()
                    .map(party -> {
                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                        partyDto.setStateName(partyState);
                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                .map(broker1 -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        partyDto.setBrokers(brokers);
                        return partyDto;
                    }).toList();
            response.setParty(partyList);
        } else if (response.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllById(response.getIds()).stream()
                    .map(broker1 -> {
                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                        brokerDTO.setStateName(broker1State);
                        return brokerDTO;
                    }).toList();
            response.setBroker(brokerList);
        }
        return response;

    }

    public SegmentationDTO removeIdFromSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        List<Long> allIds = removeList(oldSegmentationData.getIds(), segmentationDTO.getIds().get(0));

        PartialUpdateUtil.updateIfNotNull(allIds, oldSegmentationData::setIds);


        if (oldSegmentationData.isPartyId()) {
            Optional<Party> partyOptional = partyRepo.findById(segmentationDTO.getIds().get(0));
            partyOptional.ifPresent(party -> {
                party.setSegmentIds(removeList(party.getSegmentIds(), oldSegmentationData.getId()));
                partyRepo.save(party);
            });
        } else if (oldSegmentationData.isBrokerId()) {
            Optional<Broker> brokerOptional = brokerRepo.findById(segmentationDTO.getIds().get(0));
            brokerOptional.ifPresent(broker -> {
                broker.setSegmentIds(removeList(broker.getSegmentIds(), oldSegmentationData.getId()));
                brokerRepo.save(broker);
            });
        }

        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);

        SegmentationDTO response = modelMapper.map(updatedSegmentation, SegmentationDTO.class);

        response.setGroupName(LanguageDetect.getFieldValue(response, "groupName"));
        response.setDescription(LanguageDetect.getFieldValue(response, "description"));
        if (response.isPartyId()) {
            List<PartyDto> partyList = partyRepo.findAllById(response.getIds()).stream()
                    .map(party -> {
                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                        partyDto.setStateName(partyState);
                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                .map(broker1 -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        partyDto.setBrokers(brokers);
                        return partyDto;
                    }).toList();
            response.setParty(partyList);
        } else if (response.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllById(response.getIds()).stream()
                    .map(broker1 -> {
                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                        brokerDTO.setStateName(broker1State);
                        return brokerDTO;
                    }).toList();
            response.setBroker(brokerList);
        }
        return response;

    }

    public SegmentationDTO deleteSegmentation(Long id) throws EntityNotFoundException {

        Segmentation segmentation = segmentationRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        segmentationRepo.delete(segmentation);

        if (segmentation.isPartyId()) {
            partyRepo.saveAll(partyRepo.findAllById(segmentation.getIds()).stream().peek(e -> e.setSegmentIds(removeList(e.getSegmentIds(), segmentation.getId()))).toList());
        } else if (segmentation.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllById(segmentation.getIds()).stream().peek(e -> e.setSegmentIds(removeList(e.getSegmentIds(), segmentation.getId()))).toList());
        }

        SegmentationDTO response = modelMapper.map(segmentation, SegmentationDTO.class);
        response.setGroupName(LanguageDetect.getFieldValue(response, "groupName"));
        response.setDescription(LanguageDetect.getFieldValue(response, "description"));
        if (response.isPartyId()) {
            List<PartyDto> partyList = partyRepo.findAllById(response.getIds()).stream()
                    .map(party -> {
                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                        partyDto.setStateName(partyState);
                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                .map(broker1 -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        partyDto.setBrokers(brokers);
                        return partyDto;
                    }).toList();
            response.setParty(partyList);
        } else if (response.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllById(response.getIds()).stream()
                    .map(broker1 -> {
                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                        brokerDTO.setStateName(broker1State);
                        return brokerDTO;
                    }).toList();
            response.setBroker(brokerList);
        }
        return response;
    }

    public Map<String, Object> getSegmentation(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = segmentationRepo.findAll(pageable);
        List<SegmentationDTO> segmentationList = segmentationPage.getContent().stream()
                .map(segment -> {
                    SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                    segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                    segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                    if (segmentationDTO.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                    partyDto.setStateName(partyState);
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker1 -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                brokerDTO.setStateName(broker1State);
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
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        segmentationDTO.setBroker(brokerList);
                    }
                    return segmentationDTO;
                })
                .toList();

        return Map.of(
                "Content", segmentationList,
                "currentPage", segmentationPage.getNumber(),
                "totalItems", segmentationPage.getTotalElements(),
                "totalPages", segmentationPage.getTotalPages()
        );
    }

    public SegmentationDTO segmentGetById(Long id) throws EntityNotFoundException {
        Segmentation segmentation = segmentationRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        SegmentationDTO dto = modelMapper.map(segmentation, SegmentationDTO.class);
        dto.setGroupName(LanguageDetect.getFieldValue(dto, "groupName"));
        dto.setDescription(LanguageDetect.getFieldValue(dto, "description"));
        if (dto.isPartyId()) {
            List<PartyDto> partyList = partyRepo.findAllById(dto.getIds()).stream()
                    .map(party -> {
                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                        partyDto.setStateName(partyState);
                        List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                .map(broker1 -> {
                                    BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        partyDto.setBrokers(brokers);
                        return partyDto;
                    }).toList();
            dto.setParty(partyList);
        } else if (dto.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllById(dto.getIds()).stream()
                    .map(broker1 -> {
                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                        brokerDTO.setStateName(broker1State);
                        return brokerDTO;
                    }).toList();
            dto.setBroker(brokerList);
        }
        return dto;
    }

    public Map<String, List<SegmentationDTO>> getAllSegmentation() {
        List<SegmentationDTO> partySegmentationList = segmentationRepo.findAllByPartyId(true).stream().map(
                segment -> {
                    SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                    segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                    segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                    if (segmentationDTO.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                    partyDto.setStateName(partyState);
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker1 -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                brokerDTO.setStateName(broker1State);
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
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        segmentationDTO.setBroker(brokerList);
                    }
                    return segmentationDTO;
                }
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByBrokerId(true).stream().map(
                segment -> {
                    SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                    segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                    segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                    if (segmentationDTO.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                    partyDto.setStateName(partyState);
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker1 -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                brokerDTO.setStateName(broker1State);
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
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        segmentationDTO.setBroker(brokerList);
                    }
                    return segmentationDTO;
                }
        ).toList();

        return Map.of(
                "partySegmentationList", partySegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    private Map<String, List<SegmentationDTO>> getAllFavoriteSegmentation() {
        List<SegmentationDTO> partySegmentationList = segmentationRepo.findAllByFavoriteAndPartyId(true, true).stream().map(
                segment -> {
                    SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                    segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                    segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                    if (segmentationDTO.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                    partyDto.setStateName(partyState);
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker1 -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                brokerDTO.setStateName(broker1State);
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
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        segmentationDTO.setBroker(brokerList);
                    }
                    return segmentationDTO;
                }
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByFavoriteAndBrokerId(true, true).stream().map(
                segment -> {
                    SegmentationDTO segmentationDTO = modelMapper.map(segment, SegmentationDTO.class);
                    segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                    segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                    if (segmentationDTO.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                    partyDto.setStateName(partyState);
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker1 -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                brokerDTO.setStateName(broker1State);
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
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        segmentationDTO.setBroker(brokerList);
                    }
                    return segmentationDTO;
                }
        ).toList();

        return Map.of(
                "partySegmentationList", partySegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }


    public List<SegmentationDTO> getAllSegmentsWithStatus(Long brokerId, Long partyId) throws InvalidArgumentException {
        // Step 1: Check if both brokerId and partyId are provided
        if (brokerId == null && partyId == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess(" BrokerPartyAndSegmentationService.getAllSegmentsWithStatus.InvalidArgumentException", null));  // TODO: change massage
        }
        List<Segmentation> segments;
        // Fetch segments based on brokerId or partyId
        if (brokerId != null && partyId == null) {
            segments = segmentationRepo.findAllByBrokerId(true);
        } else if (brokerId == null && partyId != null) {
            segments = segmentationRepo.findAllByPartyId(true);
        } else {
            segments = new ArrayList<>();
        }


            // TODO: add present true or false logic only.
        return segments.stream()
                .map(s -> {
                    SegmentationDTO segmentationDTO = modelMapper.map(s, SegmentationDTO.class);
                    segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
                    segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
                    if (segmentationDTO.isPartyId()) {
                        List<PartyDto> partyList = partyRepo.findAllById(segmentationDTO.getIds()).stream()
                                .map(party -> {
                                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                                    partyDto.setStateName(partyState);
                                    List<BrokerDTO> brokers = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                            .map(broker1 -> {
                                                BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                brokerDTO.setStateName(broker1State);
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
                                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                    StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                    broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                    brokerDTO.setStateName(broker1State);
                                    return brokerDTO;
                                }).toList();
                        segmentationDTO.setBroker(brokerList);
                    }
                    return segmentationDTO;
                })
                .toList();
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
        if (newId == null && Ids == null) {
            return List.of();
        } else if (Ids == null) {
            return List.of(newId);
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(Ids);
            brokerIdSet.add(newId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    private List<Long> updateList(List<Long> Ids, List<Long> newId) {
        if (newId == null && Ids == null) {
            return List.of();
        } else if (newId == null) {
            return Ids;
        } else if (Ids == null) {
            return newId;
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(Ids);
            brokerIdSet.addAll(newId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    private List<Long> removeList(List<Long> Ids, Long removeId) {
        if (removeId == null && Ids == null) {
            return List.of();
        } else if (Ids == null) {
            return new ArrayList<>();
        } else if (removeId == null) {
            return new ArrayList<>();
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(Ids);
            brokerIdSet.remove(removeId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    public PartyDto mapFromEntity(Party party){
        PartyDto response = modelMapper.map(party, PartyDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;
    }

    public BrokerDTO mapFromEntity(Broker broker){
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);
        return response;
    }
}