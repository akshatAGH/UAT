/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.enums.TransportSaudaType;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;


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
    private RegionRepo regionRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MillService millService;
    @Autowired
    private RegionService regionService;
    @Autowired
    private ProductService productService;
    @Autowired
    private NotificationServiceTransport notificationServiceTransport;
    @Autowired
    private TransportSMSRecordRepo transportSMSRecordRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private MassagesUtil massagesUtil;

    // Update Transport Request For Network
    @Transactional
    public TransportRequestDTO updateTransportRequest(TransportRequestDTO transportRequestDTO, Long transportId) {
        TransportRequest transportRequest = transportRequestRepo.findById(transportId).orElseThrow(
                () -> new RuntimeException("Transport request not found")
        );
        Mill mill = millRepo.findById(transportRequestDTO.getMillId()).orElseThrow(
                () -> new RuntimeException("Mill not found")
        );
        List<Long> productsIds = productBagMappingRepo.findAllById(transportRequestDTO.getProductIds()).stream().map(
                ProductBagMapping::getId
        ).toList();
        PartialUpdateUtil.updateIfNotNull(mill.getId(), transportRequest::setMillId);
        PartialUpdateUtil.updateIfNotNull(productsIds, transportRequest::setProductIds);
        PartialUpdateUtil.updateIfNotNull(transportRequestDTO.getTotalQuantity(), transportRequest::setTotalQuantity);
        PartialUpdateUtil.updateIfNotNull(transportRequestDTO.getType(), transportRequest::setType);
        PartialUpdateUtil.updateIfNotNull(transportRequestDTO.getStatus(), transportRequest::setStatus);
        notificationServiceTransport.sendNotification(transportRequest, transportRequestDTO.getTransporters());
        return mapFromTransportRequestEntity(
                transportRequestRepo.save(transportRequest)
        );
    }

    public TransportRequestDTO getTransportRequest(Long transportId) {
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        return mapFromTransportRequestEntity(
                transportRequestRepo.findByIdAndCreatedByInAndDeletedFalse(transportId, userIds).orElseThrow(
                        () -> new RuntimeException(massagesUtil.languageProcess("global.transport.request.not.found", null))
                )
        );
    }

    // Get All Transport Request
    public List<TransportRequestDTO> getAllTransportRequests(LocalDateTime requestDate) {
        LocalDateTime startDate = requestDate.withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endDate = requestDate.withHour(23).withMinute(59).withSecond(59);
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        return transportRequestRepo.findAllByCreatedAtBetweenAndCreatedByInAndDeletedFalse(startDate, endDate, userIds).stream().map(
                this::mapFromTransportRequestEntity
        ).toList();
    }

    // Direct Transport Sauda
    @Transactional
    public TransportSaudaDTO directTransportSauda(DirectTransportSaudaDTO transportSaudaDTO) {
        transportSaudaDTO.getTransportRequest().setStatus(ResponseStatus.COMMIT);
        transportSaudaDTO.getTransportRequest().setType(TransportSaudaType.DIRECT);

        TransportRequestDTO transportRequestDTO = updateTransportRequest(transportSaudaDTO.getTransportRequest(), transportSaudaDTO.getTransportRequest().getId());
        TransporterSauda transporterSauda = transportSaudaRepo.findByTransportRequestIdAndTransporterIdAndDeletedFalse(transportRequestDTO.getId(), transportSaudaDTO.getTransportSauda().getTransporterId()).
                orElse(modelMapper.map(transportSaudaDTO.getTransportSauda(), TransporterSauda.class));
        transporterSauda.setTransportRequestId(transportRequestDTO.getId());
        transporterSauda.setTransporterStatus(ResponseStatus.ACCEPT);
        transporterSauda.setOfficerStatus(ResponseStatus.COMMIT);
        transporterSauda.setTruckCount(transportSaudaDTO.getTransportSauda().getTruckNumber().size());
        transporterSauda = transportSaudaRepo.save(transporterSauda);
        notificationServiceTransport.sendDirectDispatchNotification(transporterSauda.getTransporterId(), transporterSauda);
        return mapFromEntity(transporterSauda);
    }

    public Map<String, Object> getAllTrucks(Long requestId) {
        List<Long> requestIds = transportRequestRepo.findAllByProductSaudaResponseIdAndDeletedFalse(requestId).stream().map(TransportRequest::getId).toList();
        List<TransporterSauda> transporterSaudas = transportSaudaRepo.findAllByTransportRequestIdInAndOfficerStatusAndDeletedFalse(requestIds, ResponseStatus.COMMIT);
        if (transporterSaudas.isEmpty()) {
            return Map.of("transporter", List.of(), "trackNumber", List.of());
        } else {
            List<String> transporterNames = transporterRepo.findAllByIdAndDeletedFalse(transporterSaudas.get(0).getTransporterId()).stream().map(Transporter::getName).toList();
            return Map.of("transporter", transporterNames, "trackNumber", transporterSaudas.get(0).getTruckNumber());
        }
    }

    // CallBackUrl
    @Transactional
    public TransportSaudaDTO networkCallBackURL(TransportSaudaDTO transportSaudaDTO) throws EntityNotFoundException {
        Transporter transporter = transporterRepo.findByWhatsappNumber(transportSaudaDTO.getWhatsappNumber()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.transporter.not.found", null)));
        TransporterSauda transporterSauda = transportSaudaRepo.findByTransportRequestIdAndTransporterIdAndDeletedFalse(transportSaudaDTO.getTransportRequestId(), transporter.getId()).orElse(TransporterSauda.builder()
                .transporterId(transporter.getId())
                .transportRequestId(transportSaudaDTO.getTransportRequestId())
                .build());
        PartialUpdateUtil.updateIfNotNull(transportSaudaDTO.getTransporterRequestFreightRate(), transporterSauda::setTransporterRequestFreightRate);
        PartialUpdateUtil.updateIfNotNull(transportSaudaDTO.getTruckCount(), transporterSauda::setTruckCount);
        transporterSauda.setTransporterStatus(ResponseStatus.ACCEPT);
        transporterSauda.setOfficerStatus(ResponseStatus.PENDING);
        transporterSauda = transportSaudaRepo.save(transporterSauda);
        return mapFromEntity(transporterSauda);
    }

    public List<TransportSaudaDTO> getAllTransportSauda(LocalDateTime requestDate) {
        LocalDateTime startDate = requestDate.withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endDate = requestDate.withHour(23).withMinute(59).withSecond(59);
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        return transportSaudaRepo.findAllByCreatedAtBetweenAndOfficerStatusAndCreatedByInAndDeletedFalse(startDate, endDate, ResponseStatus.COMMIT, userIds)
                .stream().map(this::mapFromEntity).toList();
    }

    public List<TransportSaudaDTO> getAllTransportSaudaById(Long transportRequestId) {
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        return transportSaudaRepo.findAllByTransportRequestIdAndCreatedByInAndDeletedFalse(transportRequestId, userIds)
                .stream().map(this::mapFromEntity).toList();
    }

    public TransportSaudaDTO getTransportSaudaById(Long transportRequestId) {
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        return this.mapFromEntity(transportSaudaRepo.findByTransportRequestIdAndOfficerStatusAndCreatedByInAndDeletedFalse(transportRequestId, ResponseStatus.COMMIT, userIds).orElse(null));
    }

    public Map<String, Object> sendSMSToUnReceivedUser(TransportRequestDTO transportRequestDTO) throws EntityNotFoundException {
        TransportRequest transporterSauda = transportRequestRepo.findById(transportRequestDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.transport.request.not.found", null)));
        notificationServiceTransport.sendNotification(transporterSauda, transportRequestDTO.getTransporters());
        return Map.of();
    }

    // Collect count of send SMS
    public Map<String, Object> collectGetSMSCount(Long transportId) {
        TransportSMSRecord smsRecord = transportSMSRecordRepo.findByTransportRequestId(transportId).orElse(TransportSMSRecord.builder().transportIds(new ArrayList<>()).build());
        return Map.of(
                "smsCount", (smsRecord.getTransportIds().size())
        );
    }

    // Officer Action
    public TransportSaudaDTO changeStatusNetworkTransport(TransportSaudaDTO transportSaudaDTO, ResponseStatus status, Long transportId) throws InvalidArgumentException {
        TransporterSauda transporterSauda = transportSaudaRepo.findById(transportId).orElseThrow();

        if (status.equals(ResponseStatus.REJECT)) {
            transporterSauda.setOfficerStatus(ResponseStatus.REJECT);
            notificationServiceTransport.sendRejectNotification(transporterSauda.getTransporterId(), transporterSauda);
        }
        if (status.equals(ResponseStatus.COMMIT)) {
            transporterSauda.setTruckNumber(transportSaudaDTO.getTruckNumber());
            transporterSauda.setTruckCount(transportSaudaDTO.getTruckNumber().size());
            transporterSauda.setSaudaTermAdvancePayment(transportSaudaDTO.getSaudaTermAdvancePayment());// Partial Update
            transporterSauda.setSaudaTermAdvancePaymentAmount(transportSaudaDTO.getSaudaTermAdvancePaymentAmount());// Partial Update
            transporterSauda.setOfficerStatus(ResponseStatus.COMMIT);
            notificationServiceTransport.sendApproveNotification(transporterSauda.getTransporterId(), transporterSauda);

            makeOtherReject(transporterSauda);

            TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId()).orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("global.transport.request.not.found", null)));
            transportRequest.setStatus(ResponseStatus.COMMIT);
            transportRequestRepo.save(transportRequest);
        }
        if (status.equals(ResponseStatus.NEGOTIATE)) {
            transporterSauda.setOfficerStatus(ResponseStatus.NEGOTIATE);
            transporterSauda.setOfficerRequestFreightRate(transportSaudaDTO.getOfficerRequestFreightRate());
            notificationServiceTransport.negotiationMassageSend(transporterSauda.getTransporterId(), transporterSauda);
        }
//        transporterSauda.setOfficerId(userAuthProvider.getUser().getId());
        transporterSauda.setOfficerResponseTime(LocalDateTime.now());

        transporterSauda = transportSaudaRepo.save(transporterSauda);

        return mapFromEntity(transporterSauda);
    }

    // Direct Sauda
    @Transactional
    public TransportSaudaDTO directSauda(TransportSaudaDTO transportSaudaDTO) throws InvalidArgumentException {
        TransporterSauda transporterSauda = transportSaudaRepo.findByTransportRequestIdAndTransporterIdAndDeletedFalse(transportSaudaDTO.getTransportRequestId(), transportSaudaDTO.getTransporterId()).
                orElse(TransporterSauda.builder()
                        .transportRequestId(transportSaudaDTO.getTransportRequestId())
                        .transporterId(transportSaudaDTO.getTransporterId())
                        .build());

        transporterSauda.setTruckNumber(transportSaudaDTO.getTruckNumber());
        transporterSauda.setTruckCount(transportSaudaDTO.getTruckNumber().size());
        PartialUpdateUtil.updateIfNotNull(transportSaudaDTO.getSaudaTermAdvancePayment(), transporterSauda::setSaudaTermAdvancePayment);
        PartialUpdateUtil.updateIfNotNull(transportSaudaDTO.getSaudaTermAdvancePaymentAmount(), transporterSauda::setSaudaTermAdvancePaymentAmount);
        PartialUpdateUtil.updateIfNotNull(transportSaudaDTO.getTransporterRequestFreightRate(), transporterSauda::setOfficerRequestFreightRate);
        transporterSauda.setOfficerStatus(ResponseStatus.COMMIT);
        transporterSauda.setTransporterStatus(ResponseStatus.ACCEPT);
//        transporterSauda.setOfficerId(userAuthProvider.getUser().getId());
        transporterSauda.setOfficerResponseTime(LocalDateTime.now());
        notificationServiceTransport.sendApproveNotification(transporterSauda.getTransporterId(), transporterSauda);

        TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId())
                .orElseThrow(() -> new InvalidArgumentException("Transport Request not found"));
        transportRequest.setStatus(ResponseStatus.COMMIT);
        transportRequestRepo.save(transportRequest);

        transporterSauda = transportSaudaRepo.save(transporterSauda);

        return mapFromEntity(transporterSauda);
    }

    @Transactional
    public TransportSaudaDTO cancelSauda(Long transportSaudaId) throws InvalidArgumentException {
        TransporterSauda transporterSauda = transportSaudaRepo.findById(transportSaudaId).orElseThrow(
                () -> new InvalidArgumentException(massagesUtil.languageProcess("global.transport.sauda.not.found", null))
        );

        transporterSauda.setOfficerStatus(ResponseStatus.REJECT);
        transporterSauda.setOfficerResponseTime(LocalDateTime.now());
        notificationServiceTransport.sendRejectNotification(transporterSauda.getTransporterId(), transporterSauda);

        TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId())
                .orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("global.transport.request.not.found", null)));
        transportRequest.setStatus(ResponseStatus.PENDING);
        transportRequest.setType(TransportSaudaType.INITIAL);
        transportRequestRepo.save(transportRequest);

        transporterSauda = transportSaudaRepo.save(transporterSauda);
        return mapFromEntity(transporterSauda);
    }

    public boolean allowActions(Long transportRequestId) {
        TransportRequest transportRequest = transportRequestRepo.findById(transportRequestId).orElse(null);
        return transportRequest == null || transportRequest.getStatus().equals(ResponseStatus.COMMIT);
    }

    public List<TransporterRegisterDTO> getTransporterRegister(LocalDateTime fromDate, LocalDateTime toDate) {
        if (fromDate == null || toDate == null) {
            fromDate = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
            toDate = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        } else {
            fromDate = fromDate.withHour(0).withMinute(0).withSecond(0);
            toDate = toDate.withHour(23).withMinute(59).withSecond(59);
        }
        List<Long> userIDs = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        List<TransporterSauda> transporterSaudas = transportSaudaRepo.findAllByCreatedAtBetweenAndOfficerStatusAndCreatedByInAndDeletedFalse(fromDate, toDate, ResponseStatus.COMMIT, userIDs);
        List<TransporterRegisterDTO> transporterRegisterDTOS = new ArrayList<>();
        for (TransporterSauda transporterSauda : transporterSaudas) {
            StringBuilder stringBuilder = new StringBuilder();
            TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId()).orElseThrow();
            BigDecimal totalAmount = transporterSauda.getTransporterRequestFreightRate().multiply(transportRequest.getTotalQuantity());
            BigDecimal totalQuantity = transportRequest.getTotalQuantity();
            BigDecimal freightRate = transporterSauda.getTransporterRequestFreightRate();

            TransporterRegisterDTO transporterRegisterDTO = new TransporterRegisterDTO();
            transporterRegisterDTO.setSerialNo(transporterSauda.getId());
            transporterRegisterDTO.setDate(transporterSauda.getCreatedAt());
            transporterRegisterDTO.setVehicleNo(transporterSauda.getTruckNumber());
            transporterRegisterDTO.setInvoiceNo("IN" + transporterSauda.getId());
            transporterRegisterDTO.setTransporterName(transporterRepo.findById(transporterSauda.getTransporterId()).orElseThrow().getName());
            transporterRegisterDTO.setRate(stringBuilder.append(totalQuantity).append("MT@").append(freightRate).append("Rs/MT").toString());
            transporterRegisterDTO.setFreightAmount(totalAmount);
            transporterRegisterDTO.setAdvanceAmount(transporterSauda.getSaudaTermAdvancePaymentAmount());
            transporterRegisterDTO.setAdvanceDate(transporterSauda.getLastPaymentDate());
            transporterRegisterDTO.setBalance(Objects.requireNonNullElse(transporterSauda.getBalance(), BigDecimal.ZERO));
            transporterRegisterDTO.setDateOfPayment(Objects.requireNonNullElse(transporterSauda.getLastPaymentDate(), LocalDateTime.now()));
            transporterRegisterDTO.setPaidToTDS(transporterSauda.isTDS());
            transporterRegisterDTO.setRemarks(Objects.requireNonNullElse(transporterSauda.getRemarks(), ""));
            transporterRegisterDTOS.add(transporterRegisterDTO);
        }
        return transporterRegisterDTOS;
    }

    public TransportSaudaDTO updateTransportSauda(TransportSaudaDTO transportSaudaDTO) {
        TransporterSauda transporterSauda = transportSaudaRepo.findById(transportSaudaDTO.getId()).orElseThrow();
        PartialUpdateUtil.updateIfNotNull(transportSaudaDTO.getRemarks(), transporterSauda::setRemarks);
        PartialUpdateUtil.updateIfNotNull(transportSaudaDTO.getBalance(), transporterSauda::setBalance);
        if (transporterSauda.getBalance() != null) {
            PartialUpdateUtil.updateIfNotNull(LocalDateTime.now(), transporterSauda::setLastPaymentDate);
        }
        PartialUpdateUtil.updateBooleanIfNotNull(transportSaudaDTO.isTDS(), transporterSauda::setTDS);
        return mapFromEntity(transportSaudaRepo.save(transporterSauda));
    }

    public TransportRequestDTO mapFromTransportRequestEntity(TransportRequest transportRequest) {
        if (transportRequest == null) {
            return null;
        }
        Mill mill;
        if (transportRequest.getMillId() != null) {
            mill = millRepo.findById(transportRequest.getMillId()).orElse(
                    null
            );
        } else {
            mill = null;
        }

        Region region;
        if (transportRequest.getRegionId() != null) {
            region = regionRepo.findById(transportRequest.getRegionId()).orElse(
                    null
            );
        } else {
            region = null;
        }

        List<ProductBagMapping> products;
        if (transportRequest.getProductIds() == null) {
            products = List.of();
        } else {
            products = productBagMappingRepo.findAllById(transportRequest.getProductIds());
        }

        TransportRequestDTO transportRequestDTO = modelMapper.map(transportRequest, TransportRequestDTO.class);
        transportRequestDTO.setMill(millService.mapFromEntity(mill));
        transportRequestDTO.setRegion(regionService.mapFromEntity(region));
        transportRequestDTO.setProducts(products.stream().map(productService::mapFromProductBagMapping).toList());
        return transportRequestDTO;
    }

    public TransportSaudaDTO mapFromEntity(TransporterSauda transporterSauda) {
        if (transporterSauda == null) {
            return null;
        }
        TransporterDTO transporterDTO = transportService.mapFromEntity(transporterRepo.findById(transporterSauda.getTransporterId()).orElse(null));
        TransportRequest transportRequest = transportRequestRepo.findById(transporterSauda.getTransportRequestId()).orElse(null);
        TransportSaudaDTO transportSaudaDTO = modelMapper.map(transporterSauda, TransportSaudaDTO.class);
        transportSaudaDTO.setTransportRequest(mapFromTransportRequestEntity(transportRequest));
        transportSaudaDTO.setTransporter(transporterDTO);
        assert transportRequest != null;
        transportSaudaDTO.setTotalAmount(Objects.requireNonNullElse(transporterSauda.getTransporterRequestFreightRate(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(transportRequest.getTotalQuantity(), BigDecimal.ONE)));
        return transportSaudaDTO;
    }

    protected void makeOtherReject(TransporterSauda transporterSauda) {
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream().map(UserMill::getUserId).toList();
        transportSaudaRepo.saveAllAndFlush(transportSaudaRepo.findAllByTransportRequestIdAndCreatedByInAndDeletedFalse(transporterSauda.getTransportRequestId(), userIds).stream().filter(
                e -> !e.getId().equals(transporterSauda.getId())
        ).peek(
                e -> e.setOfficerStatus(ResponseStatus.REJECT)
        ).toList());
    }

}
