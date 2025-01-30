/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.TransportDTO;
import com.upheadmanagment.millmitra.dto.TransportSaudaDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.repository.*;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;


@Slf4j
@Service
public class TransportSaudaService {
    @Autowired
    private TransportSaudaRepo transportSaudaRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private TransportRequestRepo transportRequestRepo;
    @Autowired
    private TransportRepo transporterRepo;
    @Autowired
    private TransportRequestService transportRequestService;
    @Autowired
    private TransportService transportService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private CustomerRepo customerRepo;

    public TransportSaudaDTO directTransportSauda(TransportSaudaDTO transportSaudaDTO) {
        TransporterSauda transporterSauda = new TransporterSauda();
        modelMapper.map(transportSaudaDTO, transporterSauda);
        transporterSauda.setTransporterStatus(ResponseStatus.ACCEPT);
        transporterSauda.setOfficerStatus(ResponseStatus.COMMIT);
        transporterSauda.setTruckCount(transportSaudaDTO.getTruckNumber().size());
        transporterSauda = transportSaudaRepo.save(transporterSauda);
        return mapFromEntity(transporterSauda);
    }

    @Async
    public void sendNotificationNetworkTransportSauda(TransportSaudaDTO transportSaudaDTO) {
        List<Transporter> transporters = transporterRepo.findAllById(transportSaudaDTO.getTransporterId());
        List<String> transporterNumbers = transporters.stream().map(Transporter::getWhatsappNumber).toList();
        List<Long> brokerIds = brokerRepo.findAllByWhatsappNumberInAndPurchaseSupplierTrue(transporterNumbers).stream().map(Broker::getId).toList();
        List<Long> customerIds = customerRepo.findAllByWhatsappNumberIn(transporterNumbers).stream().map(Customer::getId).toList();
    }

    @Transactional
    public TransportSaudaDTO networkTransportSauda(TransportSaudaDTO transportSaudaDTO) {
        TransporterSauda transporterSauda = new TransporterSauda();
        modelMapper.map(transportSaudaDTO, transporterSauda);
        transporterSauda.setTransporterStatus(ResponseStatus.ACCEPT);
        transporterSauda.setOfficerStatus(ResponseStatus.PENDING);
        transporterSauda = transportSaudaRepo.save(transporterSauda);
        sendNotificationNetworkTransportSauda(transportSaudaDTO);
        return mapFromEntity(transporterSauda);
    }

    public TransportSaudaDTO changeStatusNetworkTransport(TransportSaudaDTO transportSaudaDTO, ResponseStatus status) {
        TransporterSauda transporterSauda = transportSaudaRepo.findById(transportSaudaDTO.getId()).orElseThrow();

        if (status == ResponseStatus.REJECT) {
            transporterSauda.setOfficerStatus(ResponseStatus.REJECT);
        }
        if (status == ResponseStatus.COMMIT) {
            transporterSauda.setOfficerStatus(ResponseStatus.COMMIT);
        }

        return mapFromEntity(transporterSauda);
    }

    public TransportSaudaDTO mapFromEntity(TransporterSauda transporterSauda) {
        List<Transporter> transporters = transporterRepo.findAllById(transporterSauda.getTransporterId());
        List<TransportDTO> transportDTOS = transporters.stream().map(transportService::mapFromEntity).toList();
        TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId()).orElseThrow();
        TransportSaudaDTO transportSaudaDTO = new TransportSaudaDTO();
        modelMapper.map(transporterSauda, transportSaudaDTO);
        transportSaudaDTO.setTransportRequest(transportRequestService.mapFromEntity(transportRequest));
        transportSaudaDTO.setTransport(transportDTOS);
        return transportSaudaDTO;
    }

}
