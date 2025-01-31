/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DirectTransportSaudaDTO;
import com.upheadmanagment.millmitra.dto.TransportRequestDTO;
import com.upheadmanagment.millmitra.dto.TransportSaudaDTO;
import com.upheadmanagment.millmitra.dto.TransporterDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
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
    private TransporterRepo transporterRepo;
    @Autowired
    private TransportService transportService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private CustomerRepo customerRepo;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private MillService millService;
    @Autowired
    private RegionService regionService;
    @Autowired
    private ProductService productService;
    @Autowired
    private NotificationServiceTransport notificationServiceTransport;

    // Update Transport Request For Network
    public TransportRequestDTO updateTransportRequest(TransportRequestDTO transportRequestDTO, Long transportId) {
        TransportRequest transportRequest = transportRequestRepo.findById(transportId).orElseThrow(
                () -> new RuntimeException("Transport request not found")
        );
        Mill mill = millRepo.findById(transportRequestDTO.getMillId()).orElseThrow(
                () -> new RuntimeException("Mill not found")
        );
        List<Long> productsIds = productsRepo.findAllById(transportRequestDTO.getProductIds()).stream().map(
                Products::getId
        ).toList();
        PartialUpdateUtil.updateIfNotNull(mill.getId(), transportRequest::setMillId);
        PartialUpdateUtil.updateIfNotNull(productsIds, transportRequest::setProductIds);
        PartialUpdateUtil.updateIfNotNull(transportRequestDTO.getTotalQuantity(), transportRequest::setTotalQuantity);
        // sendNotificationNetworkTransportSauda(transporterSauda, transportSaudaDTO.getTransport());
        return mapFromTransportRequestEntity(
                transportRequestRepo.save(transportRequest)
        );
    }

    public TransportRequestDTO getTransportRequest(Long transportId) {
        return mapFromTransportRequestEntity(
                transportRequestRepo.findById(transportId).orElseThrow(
                        () -> new RuntimeException("Transport request not found")
                )
        );
    }

    // Get All Transport Request
    public List<TransportRequestDTO> getAllTransportRequests() {
        return transportRequestRepo.findAll().stream().map(
                this::mapFromTransportRequestEntity
        ).toList();
    }

    // Direct Transport Sauda
    public TransportSaudaDTO directTransportSauda(DirectTransportSaudaDTO transportSaudaDTO) {
        updateTransportRequest(transportSaudaDTO.getTransportRequest(), transportSaudaDTO.getTransporterRequestId());
        TransporterSauda transporterSauda = new TransporterSauda();
        modelMapper.map(transportSaudaDTO.getTransportSauda(), transporterSauda);
        transporterSauda.setTransporterStatus(ResponseStatus.ACCEPT);
        transporterSauda.setOfficerStatus(ResponseStatus.COMMIT);
        transporterSauda.setTruckCount(transportSaudaDTO.getTransportSauda().getTruckNumber().size());
        transporterSauda = transportSaudaRepo.save(transporterSauda);
        return mapFromEntity(transporterSauda);
    }

    //TODO: Implement this method
//    @Async
//    public void sendNotificationNetworkTransportSauda(TransportSaudaDTO transportSaudaDTO) {
//        List<Transporter> transporters = transporterRepo.findAllById(transportSaudaDTO.getTransporterId());
//        List<String> transporterNumbers = transporters.stream().map(Transporter::getWhatsappNumber).toList();
//    }

    // CallBackUrl
    @Transactional
    public TransportSaudaDTO networkCallBackURL(TransportSaudaDTO transportSaudaDTO) {
        List<Long> transporterIds = transporterRepo.findAllByWhatsappNumber(transportSaudaDTO.getWhatsappNumber()).stream().map(
                Transporter::getId
        ).toList();
        // Send notification to Transporter
        TransporterSauda transporterSauda = new TransporterSauda();
        modelMapper.map(transportSaudaDTO, transporterSauda);
        transporterSauda.setTransporterStatus(ResponseStatus.ACCEPT);
        transporterSauda.setOfficerStatus(ResponseStatus.PENDING);
        transporterSauda = transportSaudaRepo.save(transporterSauda);
        return mapFromEntity(transporterSauda);
    }

    // Officer Action
    public TransportSaudaDTO changeStatusNetworkTransport(TransportSaudaDTO transportSaudaDTO, ResponseStatus status, Long transportId) {
        TransporterSauda transporterSauda = transportSaudaRepo.findById(transportId).orElseThrow();

        if (status.equals(ResponseStatus.REJECT)) {
            transporterSauda.setOfficerStatus(ResponseStatus.REJECT);
            // Send SMS to Transporter
        }
        if (status.equals(ResponseStatus.COMMIT)) {
            transporterSauda.setTruckNumber(transportSaudaDTO.getTruckNumber());
            transporterSauda.setTruckCount(transportSaudaDTO.getTruckNumber().size());
            transporterSauda.setSaudaTermAdvancePayment(transportSaudaDTO.getSaudaTermAdvancePayment());// Partial Update
            transporterSauda.setSaudaTermAdvancePaymentAmount(transportSaudaDTO.getSaudaTermAdvancePaymentAmount());// Partial Update
            transporterSauda.setOfficerStatus(ResponseStatus.COMMIT);
            // Send SMS to Transporter
        }
        if (status.equals(ResponseStatus.NEGOTIATE)) {
            transporterSauda.setOfficerStatus(ResponseStatus.NEGOTIATE);
            transporterSauda.setOfficerRequestFreightRate(transportSaudaDTO.getOfficerRequestFreightRate());
            // Send SMS to Transporter
        }

        transporterSauda = transportSaudaRepo.save(transporterSauda);

        return mapFromEntity(transporterSauda);
    }

    public TransportRequestDTO mapFromTransportRequestEntity(TransportRequest transportRequest) {
        Mill mill = millRepo.findById(transportRequest.getMillId()).orElse(
                null
        );
        Region region = regionRepo.findById(transportRequest.getRegionId()).orElse(
                null
        );
        List<Products> products = productsRepo.findAllById(transportRequest.getProductIds());
        TransportRequestDTO transportRequestDTO = modelMapper.map(transportRequest, TransportRequestDTO.class);
        transportRequestDTO.setMill(millService.mapFromEntity(mill));
        transportRequestDTO.setRegion(regionService.mapFromEntity(region));
        transportRequestDTO.setProducts(products.stream().map(productService::mapFromProductEntity).toList());
        return transportRequestDTO;
    }

    public TransportSaudaDTO mapFromEntity(TransporterSauda transporterSauda) {
        TransporterDTO transporterDTO = modelMapper.map(transporterRepo.findById(transporterSauda.getTransporterId()).orElseThrow(), TransporterDTO.class);
        TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId()).orElseThrow();
        TransportSaudaDTO transportSaudaDTO = new TransportSaudaDTO();
        modelMapper.map(transporterSauda, transportSaudaDTO);
        transportSaudaDTO.setTransportRequest(
                mapFromTransportRequestEntity(transportRequest)
        );
        transportSaudaDTO.setTransporter(transporterDTO);
        transportSaudaDTO.setTotalAmount(transporterSauda.getTransporterRequestFreightRate().multiply(transportRequest.getTotalQuantity()));
        return transportSaudaDTO;
    }

}
