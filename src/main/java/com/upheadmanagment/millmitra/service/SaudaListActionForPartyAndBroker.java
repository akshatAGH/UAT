/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SaudaListActionForPartyAndBroker {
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
    @Autowired
    private BhaavBookRepo bhaavBookRepo;
    @Autowired
    private SaudaTermRepo saudaTermRepo;

    public Map<String, Object> getPartyAndBrokerListWithAction(Long bhaavId) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().partiesIds(new ArrayList<>()).brokerIds(new ArrayList<>()).build());
        return Map.of("brokers", getAllBrokers(smsRecord.getBrokerIds(), bhaavId), "parties", getAllParties(smsRecord.getPartiesIds(), bhaavId));
    }

    public Map<String, Object> getPartyAndBrokerListWithMassageStatus(Long bhaavId, Long stateId) {
        if (stateId != null) {
            SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().partiesIds(new ArrayList<>()).brokerIds(new ArrayList<>()).build());
            List<BrokerDTO> brokerList = new ArrayList<>(brokerListSMSUpdate(brokerRepo.findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getBrokerIds(), stateId), true));
            brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getBrokerIds(), stateId), false));
            if (brokerList.isEmpty()) {
               brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrue(stateId), false));
            }

            List<PartyDto> partyList = new ArrayList<>(partyListSMSUpdate(partyRepo.findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds(), stateId), true));
            partyList.addAll(partyListSMSUpdate(partyRepo.findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds(), stateId), false));
            if (partyList.isEmpty()) {
                partyList.addAll(partyListSMSUpdate(partyRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrue(stateId), false));
            }
            return Map.of("brokers", brokerList, "parties", partyList);
        } else {
            SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().partiesIds(new ArrayList<>()).brokerIds(new ArrayList<>()).build());
            List<BrokerDTO> brokerList = new ArrayList<>(brokerListSMSUpdate(brokerRepo.findAllById(smsRecord.getBrokerIds()), true));
            brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getBrokerIds()), false));
            if (brokerList.isEmpty()) {
                brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByBlockFalseAndPurchaseSupplierTrue(), false));
            }

            List<PartyDto> partyList = new ArrayList<>(partyListSMSUpdate(partyRepo.findAllById(smsRecord.getPartiesIds()), true));
            partyList.addAll(partyListSMSUpdate(partyRepo.findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds()), false));
            if (partyList.isEmpty()) {
                partyList.addAll(partyListSMSUpdate(partyRepo.findAllByBlockFalseAndPurchaseSupplierTrue(), false));
            }

            return Map.of("brokers", brokerList, "parties", partyList);
        }
    }

    private List<BrokerDTO> brokerListSMSUpdate(List<Broker> brokers, boolean smsStatus) {
        return brokers.stream().map(m -> {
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
                                            List<BrokerDTO> list = brokerRepo.findAllById(party.getBrokerIds()).stream()
                                                    .map(broker1 -> {
                                                        BrokerDTO brokerDTO = modelMapper.map(broker1, BrokerDTO.class);
                                                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                                                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                                                        StateDTO broker1State = modelMapper.map(stateRepo.findById(broker1.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                                        broker1State.setStateName(LanguageDetect.getFieldValue(broker1State, "stateName"));
                                                        brokerDTO.setStateName(broker1State);
                                                        return brokerDTO;
                                                    }).toList();
                                            partyDto.setBrokers(list);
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
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    private List<PartyDto> partyListSMSUpdate(List<Party> parties, boolean smsStatus) {
        return parties.stream().map(m -> {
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
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    private List<BrokerDTO> getAllBrokers(List<Long> brokerIds, Long bhaavId) {
        return brokerRepo.findAllById(brokerIds).stream().map(m -> {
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
            BhaavResponse bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, m.getId()).orElse(null);
            dto.setSaudaResponse(bhaavResponse != null ? mappingToDTO(bhaavResponse) : null);
            dto.setAllowActions(collectAllowActions(bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, m.getId()).orElse(null)));
            return dto;
        }).toList();
    }

    private List<PartyDto> getAllParties(List<Long> partyIds, Long bhaavId) {
        return partyRepo.findAllById(partyIds).stream().map(m -> {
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
            dto.setSaudaResponse(bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavId, m.getId()).map(this::mappingToDTO)
                    .orElse(null));
            dto.setAllowActions(collectAllowActions(bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavId, m.getId()).orElse(null)));
            return dto;
        }).toList();
    }

    private BhaavResponseDTO mappingToDTO(BhaavResponse bhaavResponse) {
        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);

        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
            brokerDTO.setStateName(brokerState);

            dto.setBroker(brokerDTO);
        } else if (bhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
            partyDto.setStateName(partyState);

            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
        return dto;
    }

    private List<String> collectAllowActions(BhaavResponse bhaavResponse) {
        Map<String, List<String>> actions = Map.of(
                "new", List.of("ADD_SAUDA"),
                "commit", List.of("CANCEL_SAUDA", "VIEW_TERMS"),
                "request", List.of("REJECT", "NEGOTIATE", "COMMIT"),
                "negotiate", List.of("REJECT", "NEGOTIATE", "FOR_APPROVAL")
        );

        if (bhaavResponse == null) {
            return actions.get("new");
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            return actions.get("commit");
        } else if (bhaavResponse.getBrokerStatus().equals(ResponseStatus.ACCEPT)) {
            return actions.get("request");
        } else if (bhaavResponse.getBrokerStatus().equals(ResponseStatus.REQUEST)) {
            if (bhaavResponse.getBrokerRequestPrice().compareTo(bhaavResponse.getPriceBookBasePrice()) <= 0) {
                return actions.get("request");
            }else
                return actions.get("negotiate");
        } else {
            return actions.get("new");
        }
    }
}
