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
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.StateInformationFromCache;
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
    @Autowired
    private StateService stateService;
    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private StateInformationFromCache stateInformationFromCache;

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
                brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(stateId), false));
            }

            List<PartyDto> partyList = new ArrayList<>(partyListSMSUpdate(partyRepo.findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds(), stateId), true));
            partyList.addAll(partyListSMSUpdate(partyRepo.findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds(), stateId), false));
            if (partyList.isEmpty()) {
                partyList.addAll(partyListSMSUpdate(partyRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(stateId), false));
            }
            return Map.of("brokers", brokerList, "parties", partyList);
        } else {
            SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().partiesIds(new ArrayList<>()).brokerIds(new ArrayList<>()).build());
            List<BrokerDTO> brokerList = new ArrayList<>(brokerListSMSUpdate(brokerRepo.findAllById(smsRecord.getBrokerIds()), true));
            brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getBrokerIds()), false));
            if (brokerList.isEmpty()) {
                brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(), false));
            }

            List<PartyDto> partyList = new ArrayList<>(partyListSMSUpdate(partyRepo.findAllById(smsRecord.getPartiesIds()), true));
            partyList.addAll(partyListSMSUpdate(partyRepo.findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds()), false));
            if (partyList.isEmpty()) {
                partyList.addAll(partyListSMSUpdate(partyRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(), false));
            }

            return Map.of("brokers", brokerList, "parties", partyList);
        }
    }

    private List<BrokerDTO> brokerListSMSUpdate(List<Broker> brokers, boolean smsStatus) {
        return brokers.stream().map(m -> {
            BrokerDTO dto = brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(m);
            StateDTO stateDTO = stateService.mapFromStateEntity(stateInformationFromCache.getStateFromCache(m.getState()));
            dto.setStateName(stateDTO);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(brokerPartyAndSegmentationService::mapFromSegmentEntityForPurchase).toList());
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    private List<PartyDto> partyListSMSUpdate(List<Party> parties, boolean smsStatus) {
        return parties.stream().map(m -> {
            PartyDto dto = brokerPartyAndSegmentationService.mapFromPartyEntityForPurchase(m);
            StateDTO stateDTO = stateService.mapFromStateEntity(stateInformationFromCache.getStateFromCache(m.getState()));
            dto.setStateName(stateDTO);
            dto.setBrokers(brokerRepo.findAllById(m.getBrokerIds()).stream().map(brokerPartyAndSegmentationService::mapFromBrokerEntityForPurchase).toList());
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(brokerPartyAndSegmentationService::mapFromSegmentEntityForPurchase).toList());
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    private List<BrokerDTO> getAllBrokers(List<Long> brokerIds, Long bhaavId) {
        return brokerRepo.findAllById(brokerIds).stream().map(m -> {
            BrokerDTO dto = brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(m);
            StateDTO stateDTO = stateService.mapFromStateEntity(stateInformationFromCache.getStateFromCache(m.getState()));
            dto.setStateName(stateDTO);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(brokerPartyAndSegmentationService::mapFromSegmentEntityForPurchase).toList());
            BhaavResponse bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, m.getId()).orElse(null);
            dto.setSaudaResponse(bhaavResponse != null ? mappingToDTO(bhaavResponse) : null);
            dto.setAllowActions(collectAllowActions(bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, m.getId()).orElse(null)));
            return dto;
        }).toList();
    }

    private List<PartyDto> getAllParties(List<Long> partyIds, Long bhaavId) {
        return partyRepo.findAllById(partyIds).stream().map(m -> {
            PartyDto dto = brokerPartyAndSegmentationService.mapFromPartyEntityForPurchase(m);
            dto.setBrokers(
                    brokerRepo.findAllById(m.getBrokerIds()).stream().map(brokerPartyAndSegmentationService::mapFromBrokerEntityForPurchase).toList()
            );
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(brokerPartyAndSegmentationService::mapFromSegmentEntityForPurchase).toList());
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
            BrokerDTO brokerDTO = brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(broker);
            dto.setBroker(brokerDTO);
        } else if (bhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = brokerPartyAndSegmentationService.mapFromPartyEntityForPurchase(party);
            dto.setParty(partyDto);
        }
        StateDTO stateDTO = stateService.mapFromStateEntity(stateInformationFromCache.getStateFromCache(bhaavResponse.getState()));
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
            } else
                return actions.get("negotiate");
        } else {
            return actions.get("new");
        }
    }
}
