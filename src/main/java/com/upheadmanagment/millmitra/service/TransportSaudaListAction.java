/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.RegionDTO;
import com.upheadmanagment.millmitra.dto.TransporterDTO;
import com.upheadmanagment.millmitra.entity.TransportSMSRecord;
import com.upheadmanagment.millmitra.entity.Transporter;
import com.upheadmanagment.millmitra.entity.TransporterSauda;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.modelmapper.ModelMapper;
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
    private ModelMapper modelMapper;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private TransportSaudaRepo transportSaudaRepo;
    @Autowired
    private TransportSMSRecordRepo transportSMSRecordRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private TransportRequestRepo transportRequestRepo;
    @Autowired
    private RegionService regionService;
    @Autowired
    private TransportService transportService;
    @Autowired
    private TransportSaudaService transportSaudaService;

    public Map<String, Object> getTransporterListWithAction(Long transporterRequestId) {
        TransportSMSRecord transportSMSRecord = transportSMSRecordRepo.findByTransportRequestId(transporterRequestId).orElse(TransportSMSRecord.builder().transportIds(new ArrayList<>()).build());
        return Map.of("transporters", getAllTransporters(transportSMSRecord.getTransportIds(), transporterRequestId));
    }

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

    private List<TransporterDTO> transporterListSMSUpdate(List<Transporter> transporters, boolean smsStatus) {
        return transporters.stream().map(m -> {
            TransporterDTO dto = transportService.mapFromEntity(m);
            RegionDTO regionDTO = regionService.mapFromEntity(regionRepo.findById(m.getRegionId()).orElse(null));
            dto.setRegion(regionDTO);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(transportService::mapFromSegmentEntity).toList());
            dto.setSmsSent(smsStatus);
            return dto;
        }).toList();
    }

    private List<TransporterDTO> getAllTransporters(List<Long> transporterIds, Long transporterRequestId) {
        return transporterRepo.findAllById(transporterIds).stream().map(m -> {
            TransporterDTO dto = transportService.mapFromEntity(m);
            RegionDTO regionDTO = regionService.mapFromEntity(regionRepo.findById(m.getRegionId()).orElse(null));
            dto.setRegion(regionDTO);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllById(m.getSegmentIds()).stream().map(transportService::mapFromSegmentEntity).toList());
            dto.setAllowActions(collectAllowActions(transportSaudaRepo.findByTransportRequestIdAndTransporterIdAndDeletedFalse(transporterRequestId, m.getId()).orElse(null)));
            dto.setTransportSauda(transportSaudaService.mapFromEntity(transportSaudaRepo.findByTransportRequestIdAndTransporterIdAndDeletedFalse(transporterRequestId, m.getId()).orElse(null)));
            return dto;
        }).toList();
    }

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
        } else if (transporterSauda.getTransporterStatus().equals(ResponseStatus.ACCEPT)) {
            return actions.get("request");
        } else if (transporterSauda.getTransporterStatus().equals(ResponseStatus.REJECT)) {
            return actions.get("reject");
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
