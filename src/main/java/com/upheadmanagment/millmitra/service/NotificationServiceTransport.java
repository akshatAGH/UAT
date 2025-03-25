/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.records.Supplier;
import com.upheadmanagment.millmitra.dto.records.SuppliersId;
import com.upheadmanagment.millmitra.dto.records.TransporterIds;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.event.TransportWhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.TransportWhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.TransportWhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.TransportWhatsAppRejectMessageEvent;
import com.upheadmanagment.millmitra.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Slf4j
@Service
public class NotificationServiceTransport {

    @Autowired
    private TransporterRepo transporterRepo;
    @Autowired
    private TransportSMSRecordRepo transportSMSRecordRepo;
    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;
    @Autowired
    private SegmentationRepo segmentationRepo;

    // Segment Process Done
    @Async
    public void sendNotification(TransportRequest transportRequest, TransporterIds transporterIds) {
        ArrayList<Long> transporterIdList = new ArrayList<>(transporterIds.transporterIds());
        if (transporterIds.segmentIds() != null && !transporterIds.segmentIds().isEmpty()) {
            convertSegmentToEntity(transporterIdList, transporterIds);
        }

        // Publish event
        TransportWhatsAppNetworkMessageEvent event = new TransportWhatsAppNetworkMessageEvent(this, transportRequest, transporterIds);
        applicationEventPublisher.publishEvent(event);

        // Update SMS record log
        TransportSMSRecord smsRecord = transportSMSRecordRepo.findByTransportRequestId(transportRequest.getId())
                .orElse(TransportSMSRecord.builder().transportRequestId(transportRequest.getId())
                        .transportIds(new ArrayList<>()).build());

        transporterRepo.findAllById(transporterIdList).forEach(transporter -> {
            smsRecord.setTransportIds(updateList(smsRecord.getTransportIds(), transporter.getId()));
            log.info("Sending notification to transporter: {}, Name : {}", transporter.getId(), transporter.getName());
        });
        transportSMSRecordRepo.save(smsRecord);
    }

    @Async
    public void negotiationMassageSend(Long transportId, TransporterSauda transporterSauda) {
        TransportSMSRecord salesSMSRecord = transportSMSRecordRepo.findByTransportRequestId(transporterSauda.getTransportRequestId())
                .orElse(TransportSMSRecord.builder().transportRequestId(transporterSauda.getTransportRequestId())
                        .transportIds(new ArrayList<>()).build());

        if (transportId != null) {
            transporterRepo.findById(transportId).ifPresent(transporter -> {
                salesSMSRecord.setTransportIds(updateList(salesSMSRecord.getTransportIds(), transporter.getId()));
                log.info("Sending negotiation massage to transporter: {}, Name : {}, Negotiate Amount : {}", transporter.getId(), transporter.getName(), transporterSauda.getOfficerRequestFreightRate());

            });
        }
        transportSMSRecordRepo.save(salesSMSRecord);

        TransportWhatsAppNegotiationMessageEvent event = new TransportWhatsAppNegotiationMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendApproveNotification(Long transportId, TransporterSauda transporterSauda) {
        TransportSMSRecord salesSMSRecord = transportSMSRecordRepo.findByTransportRequestId(transporterSauda.getTransportRequestId())
                .orElse(TransportSMSRecord.builder().transportRequestId(transporterSauda.getTransportRequestId())
                        .transportIds(new ArrayList<>()).build());

        if (transportId != null) {
            transporterRepo.findById(transportId).ifPresent(transporter -> {
                salesSMSRecord.setTransportIds(updateList(salesSMSRecord.getTransportIds(), transporter.getId()));
                log.info("Sending Approve massage to transporter: {}, Name : {}", transporter.getId(), transporter.getName());

                // Publish approve event
            });
        }
        transportSMSRecordRepo.save(salesSMSRecord);

        TransportWhatsAppApproveMessageEvent event = new TransportWhatsAppApproveMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendRejectNotification(Long transportId, TransporterSauda transporterSauda) {
        TransportSMSRecord salesSMSRecord = transportSMSRecordRepo.findByTransportRequestId(transporterSauda.getTransportRequestId())
                .orElse(TransportSMSRecord.builder().transportRequestId(transporterSauda.getTransportRequestId())
                        .transportIds(new ArrayList<>()).build());

        if (transportId != null) {
            transporterRepo.findById(transportId).ifPresent(transporter -> {
                salesSMSRecord.setTransportIds(updateList(salesSMSRecord.getTransportIds(), transporter.getId()));
                log.info("Sending Reject massage to transporter: {}, Name : {}", transporter.getId(), transporter.getName());

                // Publish reject event
            });
        }
        transportSMSRecordRepo.save(salesSMSRecord);

        TransportWhatsAppRejectMessageEvent event = new TransportWhatsAppRejectMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendDirectDispatchNotification(Long transportId, TransporterSauda transporterSauda) {
        if (transportId != null) {
            transporterRepo.findById(transportId).ifPresent(transporter -> {
                log.info("Sending Direct Dispatch massage to broker: {}, Name : {}", transporter.getId(), transporter.getName());
                // Optional: Add event if needed
            });
        }
    }

    private void convertSegmentToEntity(ArrayList<Long> ids, TransporterIds transporterIds) {
        segmentationRepo.findAllById(transporterIds.segmentIds()).forEach(segmentation -> {
            if (segmentation.isTransporterId()) {
                updateList(ids, segmentation.getIds());
            }
        });
    }

    private List<Long> updateList(List<Long> previousIds, Long newId) {
        HashSet<Long> idSet = new HashSet<>(previousIds);
        idSet.add(newId);
        previousIds.clear();
        previousIds.addAll(idSet);
        return previousIds;
    }

    private void updateList(List<Long> originalIds, List<Long> newIds) {
        if (newIds != null && originalIds != null) {
            HashSet<Long> idSet = new HashSet<>(originalIds);
            idSet.addAll(newIds);
            originalIds.clear();
            originalIds.addAll(idSet);
        }
    }
}
