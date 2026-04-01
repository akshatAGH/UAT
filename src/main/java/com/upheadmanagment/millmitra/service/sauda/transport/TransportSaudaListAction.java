/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.transport;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.TransporterDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.sales.RegionDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Transporter;
import com.upheadmanagment.millmitra.entity.notification.TransportSMSRecord;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransporterSauda;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.TransporterRepo;
import com.upheadmanagment.millmitra.repository.sauda.transport.TransportSMSRecordRepo;
import com.upheadmanagment.millmitra.repository.sauda.transport.TransportSaudaRepo;
import com.upheadmanagment.millmitra.repository.setting.RegionRepo;
import com.upheadmanagment.millmitra.service.contactmanagement.TransportService;
import com.upheadmanagment.millmitra.service.setting.sales.RegionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class TransportSaudaListAction {
    @Autowired
    private TransporterRepo transporterRepo;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private TransportSaudaRepo transportSaudaRepo;
    @Autowired
    private TransportSMSRecordRepo transportSMSRecordRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private RegionService regionService;
    @Autowired
    private TransportService transportService;
    @Autowired
    private TransportSaudaService transportSaudaService;

    /**
     * getTransporterListWithAction - Retrieves a list of transporters with actions.
     * <p>
     * Logic: Fetches transporters associated with a specific transport request and maps them to a list with their actions.
     *
     * @param transporterRequestId The ID of the transport request.
     * @return A map containing the list of transporters with their actions.
     */
    public Map<String, Object> getTransporterListWithAction(Long transporterRequestId) {
        TransportSMSRecord transportSMSRecord = transportSMSRecordRepo.findByTransportRequestId(transporterRequestId).orElse(TransportSMSRecord.builder().transportIds(new ArrayList<>()).build());
        return Map.of("transporters", getAllTransporters(transportSMSRecord.getTransportIds(), transporterRequestId));
    }

    /**
     * getTransportersListWithMassageStatus - Retrieves a list of transporters with SMS status.
     * <p>
     * Logic: Fetches transporters based on region and SMS status, and maps them to a list.
     *
     * @param transporterRequestId The ID of the transport request.
     * @param regionId             The ID of the region to filter transporters.
     * @return A map containing the list of transporters with their SMS status.
     */
    public Map<String, Object> getTransportersListWithMassageStatus(Long transporterRequestId, Long regionId) {
        TransportSMSRecord transportSMSRecord = transportSMSRecordRepo.findByTransportRequestId(transporterRequestId).orElse(TransportSMSRecord.builder().transportIds(new ArrayList<>()).build());
        List<TransporterDTO> transporterDTOList;
        if (regionId != null) {
            transporterDTOList = new ArrayList<>(transporterListSMSUpdate(transporterRepo.findAllByIdInAndRegionIdAndBlockFalse(transportSMSRecord.getTransportIds(), regionId), true));
            transporterDTOList.addAll(transporterListSMSUpdate(transporterRepo.findAllByIdNotInAndRegionIdAndBlockFalse(transportSMSRecord.getTransportIds(), regionId), false));
            if (transporterDTOList.isEmpty()) {
                transporterDTOList.addAll(transporterListSMSUpdate(transporterRepo.findAllByRegionIdAndBlockFalseAndDeletedFalse(regionId), false));
            }
        } else {
            transporterDTOList = new ArrayList<>(transporterListSMSUpdate(transporterRepo.findAllById(transportSMSRecord.getTransportIds()), true));
            transporterDTOList.addAll(transporterListSMSUpdate(transporterRepo.findAllByIdNotInAndBlockFalse(transportSMSRecord.getTransportIds()), false));
            if (transporterDTOList.isEmpty()) {
                transporterDTOList.addAll(transporterListSMSUpdate(transporterRepo.findAllByBlockFalseAndDeletedFalse(), false));
            }
        }
        return Map.of("transporters", transporterDTOList);
    }

    /**
     * transporterListSMSUpdate - Updates the SMS status for a list of transporters.
     * <p>
     * Logic: Maps transporters to DTOs and updates their SMS status.
     *
     * @param transporters The list of transporters to update.
     * @param smsStatus    The SMS status to set for the transporters.
     * @return A list of TransporterDTOs with updated SMS status.
     */
    private List<TransporterDTO> transporterListSMSUpdate(List<Transporter> transporters, boolean smsStatus) {
        return transporters.stream().map(m -> {
            TransporterDTO dto = transportService.mapFromTransportEntity(m);
            RegionDTO regionDTO = regionService.mapFromRegionEntity(regionRepo.findById(m.getRegionId()).orElse(null));
            dto.setRegion(regionDTO);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(transportService::mapFromSegmentEntityForTransport).toList());
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    /**
     * getAllTransporters - Retrieves all transporters for a specific transport request.
     * <p>
     * Logic: Fetches transporters by their IDs and maps them to DTOs with their actions and sauda details.
     *
     * @param transporterIds       The list of transporter IDs to fetch.
     * @param transporterRequestId The ID of the transport request.
     * @return A list of TransporterDTOs with their actions and sauda details.
     */
    private List<TransporterDTO> getAllTransporters(List<Long> transporterIds, Long transporterRequestId) {
        return transporterRepo.findAllById(transporterIds).stream().map(m -> {
            TransporterDTO dto = transportService.mapFromTransportEntity(m);
            RegionDTO regionDTO = regionService.mapFromRegionEntity(regionRepo.findById(m.getRegionId()).orElse(null));
            dto.setRegion(regionDTO);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(transportService::mapFromSegmentEntityForTransport).toList());
            dto.setAllowActions(collectAllowActions(transportSaudaRepo.findByTransportRequestIdAndTransporterIdAndDeletedFalse(transporterRequestId, m.getId()).orElse(null)));
            dto.setTransportSauda(transportSaudaService.mapFromTransporterSaudaEntity(transportSaudaRepo.findByTransportRequestIdAndTransporterIdAndDeletedFalse(transporterRequestId, m.getId()).orElse(null)));
            return dto;
        }).toList();
    }

    /**
     * collectAllowActions - Collects allowed actions for a transporter sauda.
     * <p>
     * Logic: Determines the allowed actions based on the status of the transporter sauda.
     *
     * @param transporterSauda The transporter sauda to evaluate.
     * @return A list of allowed actions for the transporter sauda.
     */
    private List<String> collectAllowActions(TransporterSauda transporterSauda) {
        Map<String, List<String>> actions = Map.of(
                "new", List.of("ADD_SAUDA"),
                "commit", List.of(),
                "request", List.of("REJECT", "NEGOTIATE", "COMMIT"),
                "reject", List.of(),
                "negotiate", List.of("REJECT", "NEGOTIATE")
        );

        if (transporterSauda == null) {
            return actions.get("new");
        } else if (transporterSauda.getOfficerStatus().equals(ResponseStatus.COMMIT)) {
            return actions.get("commit");
        } else if (transporterSauda.getOfficerStatus().equals(ResponseStatus.REJECT)) {
            return actions.get("reject");
        } else if (transporterSauda.getTransporterStatus().equals(ResponseStatus.ACCEPT)) {
            return actions.get("request");
        } else if (transporterSauda.getTransporterStatus().equals(ResponseStatus.REQUEST)) {
            if (!transporterSauda.isNegotiated()) {
                return actions.get("request");
            } else
                return actions.get("negotiate");
        } else {
            return actions.get("new");
        }
    }
}
