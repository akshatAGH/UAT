/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward;

import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.ShipmentDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.inward.ShipmentRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
public class ShipmentService {

    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private InboundService inboundService;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private MillRepo millRepo;

    /**
     * saveShipment - Saves a new shipment record.
     * Saves the shipment details, sets the arrival date, and handles inbounding details.
     *
     * @param requestDTO The ShipmentDTO containing shipment details.
     * @return ShipmentDTO containing the saved shipment details.
     * @throws AppException If an error occurs while saving the shipment or inbounding details.
     */
    @Transactional
    public ShipmentDTO saveShipment(ShipmentDTO requestDTO) throws AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Shipment shipment = modelMapper.map(requestDTO, Shipment.class);
        partyRepo.findByNameOrTallyPartyLedgerAndDeletedFalse(shipment.getSupplier()).ifPresent(
                party -> shipment.setSupplierId(party.getId())
        );
        Shipment finalShipment = shipment;
        finalShipment.setArrivalDate(LocalDateTime.now());
        try {
            if (!StringUtils.hasLength(finalShipment.getTruckImage())) {
                finalShipment.setTruckImage(baseUrl + "/media/truck.png");
            }
            finalShipment = shipmentRepo.save(finalShipment);
        } catch (Exception e) {
            log.error("Error while saving shipment", e);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.saveShipment.AppException.message", null));
        }
        InboundingDTO inboundingDTO = InboundingDTO.builder()
                .shipmentId(finalShipment.getId())
                .brokerId(requestDTO.getBrokerId())
                .partyId(requestDTO.getPartyId())
                .saudaId(requestDTO.getSaudaId())
                .saudaStatus(SaudaStatus.QC_NOT_STARTED)
                .build();
        try {
            inboundService.saveProductDetails(inboundingDTO);
        } catch (Exception e) {
            log.error("Error while saving inbound details", e);
            shipmentRepo.delete(finalShipment);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.saveShipment.AppException.message", null));
        }
        notificationSendToPurchaseHead(finalShipment, userAuthProvider.getUserDetails().getMills());
        notificationSendToPurchaseExecutive(finalShipment);
        notificationSendToLabTechnician(finalShipment);
        return modelMapper.map(finalShipment, ShipmentDTO.class);
    }

    /**
     * updateShipment - Updates an existing shipment record.
     * Updates the shipment details and sets the arrival date.
     *
     * @param shipmentId The ID of the shipment to update.
     * @param requestDTO The ShipmentDTO containing updated shipment details.
     * @return ShipmentDTO containing the updated shipment details.
     * @throws EntityNotFoundException  If the shipment with the given ID is not found.
     * @throws AppException             If an error occurs while updating the shipment.
     * @throws InvalidArgumentException If invalid arguments are provided.
     */
    @Transactional
    public ShipmentDTO updateShipment(Long shipmentId, ShipmentDTO requestDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Shipment shipment = shipmentRepo.findById(shipmentId).orElseThrow(() ->
                new EntityNotFoundException(massagesUtil.languageProcess(
                        "ShipmentService.updateShipment.EntityNotFoundException.message", null)));

        modelMapper.map(requestDTO, shipment);
        shipment.setArrivalDate(LocalDateTime.now());

        try {
            if (!StringUtils.hasLength(shipment.getTruckImage())) {
                shipment.setTruckImage(baseUrl + "/media/truck.png");
            }
            shipment = shipmentRepo.save(shipment);
            return modelMapper.map(shipment, ShipmentDTO.class);
        } catch (Exception e) {
            log.error("Error while updating shipment", e);
            throw new AppException(massagesUtil.languageProcess("ShipmentService.updateShipment.AppException.message", null));
        }
    }

    /**
     * notificationSendToPurchaseHead - Sends a notification to the purchase head.
     * Sends a notification about a new truck entering the mill to the purchase head.
     *
     * @param shipment The Shipment entity containing shipment details.
     * @param millIds  The list of mill IDs associated with the shipment.
     */
    @Async
    public void notificationSendToPurchaseHead(Shipment shipment, List<Long> millIds) {
        firebaseService.sendNotification(
                "New truck has entered the mill",
                String.format("%s from %s has entered %s",
                        shipment.getTruckNumber(),
                        StringUtils.hasLength(shipment.getSupplier().strip()) ?
                                shipment.getSupplier() :
                                Objects.nonNull(shipment.getBrokerId()) ?
                                        Objects.requireNonNullElse(brokerRepo.findById(shipment.getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                        Objects.nonNull(shipment.getPartyId()) ?
                                                Objects.requireNonNullElse(partyRepo.findById(shipment.getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                        Objects.requireNonNullElse(
                                millIds.isEmpty() ? "" :
                                        millRepo.findById(millIds.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                ),
                "dashboard",
                Roles.PURCHASE_HEAD,
                Map.of("index", "1", "subindex", "1")
        );
    }

    /**
     * notificationSendToPurchaseExecutive - Sends a notification to the purchase executive.
     * Sends a notification about a new truck entering the mill to the purchase executive.
     *
     * @param shipment The Shipment entity containing shipment details.
     */
    @Async
    public void notificationSendToPurchaseExecutive(Shipment shipment) {
        firebaseService.sendNotification(
                "New truck has entered the mill",
                String.format("%s from %s has entered mill",
                        shipment.getTruckNumber(),
                        StringUtils.hasLength(shipment.getSupplier().strip()) ?
                                shipment.getSupplier() :
                                Objects.nonNull(shipment.getBrokerId()) ?
                                        Objects.requireNonNullElse(brokerRepo.findById(shipment.getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                        Objects.nonNull(shipment.getPartyId()) ?
                                                Objects.requireNonNullElse(partyRepo.findById(shipment.getPartyId()).orElse(Party.builder().build()).getName(), "") : ""
                ),
                "dashboard",
                Roles.PURCHASE_EXECUTIVE,
                Map.of("index", "1", "subindex", "1")
        );
    }

    /**
     * notificationSendToLabTechnician - Sends a notification to the lab technician.
     * Sends a notification about a new truck arriving for QC testing to the lab technician.
     *
     * @param shipment The Shipment entity containing shipment details.
     */
    @Async
    public void notificationSendToLabTechnician(Shipment shipment) {
        firebaseService.sendNotification(
                "New Truck arrived for QC test",
                String.format("%s at parking dock",
                        shipment.getTruckNumber()
                ),
                "dashboard",
                Roles.LAB_TECHNICIAN,
                Map.of("index", "0")
        );
    }

}
