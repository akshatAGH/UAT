/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.purchase;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaTermDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.notification.SMSRecord;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavResponse;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaTerm;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.BhaavBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.BhaavResponseRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SMSRecordRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaTermRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.setting.purchase.StateService;
import com.upheadmanagment.millmitra.utils.StateInformationFromCache;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SaudaListActionForPartyAndBroker extends BaseService {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private ModelMapper modelMapper;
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
    private StateInformationFromCache stateInformationFromCache;

    /**
     * getPartyAndBrokerListWithAction - Retrieves the list of parties and brokers with their actions.
     * <p>
     * Logic:
     * Fetches SMS record by Bhaav ID and retrieves brokers and parties based on the IDs in the record.
     *
     * @param bhaavId The ID of the Bhaav to fetch the list for.
     * @return A map containing the list of brokers and parties with their actions.
     */
    public Map<String, Object> getPartyAndBrokerListWithAction(Long bhaavId) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().partiesIds(new ArrayList<>()).brokerIds(new ArrayList<>()).build());
        return Map.of("brokers", getAllBrokers(smsRecord.getBrokerIds(), bhaavId), "parties", getAllParties(smsRecord.getPartiesIds(), bhaavId));
    }

    /**
     * getPartyAndBrokerListWithMassageStatus - Retrieves the list of parties and brokers with their message status.
     * <p>
     * Logic:
     * Fetches SMS record by Bhaav ID and state ID, retrieves brokers and parties, and updates their message status.
     *
     * @param bhaavId The ID of the Bhaav to fetch the list for.
     * @param state   The ID of the state to filter brokers and parties.
     * @return A map containing the list of brokers and parties with their message status.
     */
    public Map<String, Object> getPartyAndBrokerListWithMassageStatus(Long bhaavId, String state) {
        if (StringUtils.hasLength(state)) {
            SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavId).orElse(SMSRecord.builder().partiesIds(new ArrayList<>()).brokerIds(new ArrayList<>()).build());
            List<BrokerDTO> brokerList = new ArrayList<>(brokerListSMSUpdate(brokerRepo.findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getBrokerIds(), state), true));
            brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getBrokerIds(), state), false));
            if (brokerList.isEmpty()) {
                brokerList.addAll(brokerListSMSUpdate(brokerRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(state), false));
            }

            List<PartyDto> partyList = new ArrayList<>(partyListSMSUpdate(partyRepo.findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds(), state), true));
            partyList.addAll(partyListSMSUpdate(partyRepo.findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(smsRecord.getPartiesIds(), state), false));
            if (partyList.isEmpty()) {
                partyList.addAll(partyListSMSUpdate(partyRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(state), false));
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

    /**
     * brokerListSMSUpdate - Updates the SMS status for a list of brokers.
     * <p>
     * Logic:
     * Maps broker entities to DTOs, updates their state and segment information, and sets the SMS status.
     *
     * @param brokers   The list of broker entities to update.
     * @param smsStatus The SMS status to set for the brokers.
     * @return A list of updated BrokerDTOs.
     */
    private List<BrokerDTO> brokerListSMSUpdate(List<Broker> brokers, boolean smsStatus) {
        return brokers.stream().map(m -> {
            BrokerDTO dto = this.mapFromBrokerEntityForPurchase(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    /**
     * partyListSMSUpdate - Updates the SMS status for a list of parties.
     * <p>
     * Logic:
     * Maps party entities to DTOs, updates their state, broker, and segment information, and sets the SMS status.
     *
     * @param parties   The list of party entities to update.
     * @param smsStatus The SMS status to set for the parties.
     * @return A list of updated PartyDTOs.
     */
    private List<PartyDto> partyListSMSUpdate(List<Party> parties, boolean smsStatus) {
        return parties.stream().map(m -> {
            PartyDto dto = this.mapFromPartyEntityForPurchase(m);
            dto.setBrokers(brokerRepo.findAllById(m.getBrokerIds()).stream().map(this::mapFromBrokerEntityForPurchase).toList());
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    /**
     * getAllBrokers - Retrieves all brokers for a given Bhaav ID.
     * <p>
     * Logic:
     * Fetches broker entities by their IDs, maps them to DTOs, and retrieves their state, segment, and response information.
     *
     * @param brokerIds The list of broker IDs to fetch.
     * @param bhaavId   The ID of the Bhaav to fetch responses for.
     * @return A list of BrokerDTOs with their details.
     */
    private List<BrokerDTO> getAllBrokers(List<Long> brokerIds, Long bhaavId) {
        return brokerRepo.findAllById(brokerIds).stream().map(m -> {
            BrokerDTO dto = super.mapFromBrokerEntityForPurchase(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
            BhaavResponse bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, m.getId()).orElse(null);
            dto.setSaudaResponse(bhaavResponse != null ? mappingToDTO(bhaavResponse) : null);
            dto.setAllowActions(collectAllowActions(bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavId, m.getId()).orElse(null)));
            return dto;
        }).toList();
    }

    /**
     * getAllParties - Retrieves all parties for a given Bhaav ID.
     * <p>
     * Logic:
     * Fetches party entities by their IDs, maps them to DTOs, and retrieves their broker, segment, and response information.
     *
     * @param partyIds The list of party IDs to fetch.
     * @param bhaavId  The ID of the Bhaav to fetch responses for.
     * @return A list of PartyDTOs with their details.
     */
    private List<PartyDto> getAllParties(List<Long> partyIds, Long bhaavId) {
        return partyRepo.findAllById(partyIds).stream().map(m -> {
            PartyDto dto = this.mapFromPartyEntityForPurchase(m);
            dto.setBrokers(
                    brokerRepo.findAllById(m.getBrokerIds()).stream().map(this::mapFromBrokerEntityForPurchase).toList()
            );
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
            dto.setSaudaResponse(bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavId, m.getId()).map(this::mappingToDTO)
                    .orElse(null));
            dto.setAllowActions(collectAllowActions(bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavId, m.getId()).orElse(null)));
            return dto;
        }).toList();
    }

    /**
     * mappingToDTO - Maps a BhaavResponse entity to a DTO.
     * <p>
     * Logic:
     * Maps the entity to a DTO, retrieves additional details like base price, target truck, broker, party, state, and Sauda term.
     *
     * @param bhaavResponse The BhaavResponse entity to map.
     * @return The mapped BhaavResponseDTO.
     */
    private BhaavResponseDTO mappingToDTO(BhaavResponse bhaavResponse) {
        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);

        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = this.mapFromBrokerEntityForPurchase(broker);
            dto.setBroker(brokerDTO);
        } else if (bhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = this.mapFromPartyEntityForPurchase(party);
            dto.setParty(partyDto);
        }
        StateDTO stateDTO = stateService.mapFromStateEntity(stateInformationFromCache.getStateFromCache(bhaavResponse.getState()));
        dto.setStateName(stateDTO);
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
        return dto;
    }

    /**
     * collectAllowActions - Collects the allowed actions for a given BhaavResponse.
     * <p>
     * Logic:
     * Determines the allowed actions based on the response's approval and broker status.
     *
     * @param bhaavResponse The BhaavResponse entity to evaluate.
     * @return A list of allowed actions as strings.
     */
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
