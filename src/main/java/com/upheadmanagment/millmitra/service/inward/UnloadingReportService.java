/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.ShipmentDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.UnloadingReportDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.inward.UnloadingReport;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.inward.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.inward.ShipmentRepo;
import com.upheadmanagment.millmitra.repository.inward.UnloadingReportRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class UnloadingReportService extends BaseService {

    @Autowired
    private UnloadingReportRepo unloadingReportRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserAuthProvider userAuthProvider;

    /**
     * createUnloadingReport - Creates a new unloading report.
     * <p>
     * Logic: Maps the DTO to an entity, checks if the report already exists, saves it, and returns the saved report as a DTO.
     *
     * @param unloadingReportDTO The DTO containing unloading report details.
     * @return The created UnloadingReportDTO.
     * @throws InvalidArgumentException If the unloading report already exists.
     * @throws AppException             If an error occurs during saving.
     */
    public UnloadingReportDTO createUnloadingReport(UnloadingReportDTO unloadingReportDTO) throws InvalidArgumentException, AppException {
        UnloadingReport unloadingReport = modelMapper.map(unloadingReportDTO, UnloadingReport.class);
        if (unloadingReportRepo.unloadingReportExists(unloadingReport.getId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("UnloadingReportService.createUnloadingReport.InvalidArgumentException.message", null));
        }
        try {
            UnloadingReport savedReport = unloadingReportRepo.save(unloadingReport);
            return modelMapper.map(savedReport, UnloadingReportDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("UnloadingReportService.createUnloadingReport.AppException.message", null));
        }
    }

    /**
     * getUnloadingReports - Retrieves unloading reports with pagination.
     * <p>
     * Logic: Fetches unloading reports from the repository, maps them to DTOs, and returns them with pagination information.
     *
     * @param page The page number to retrieve.
     * @param size The number of record per page.
     * @return A ContainWithPageInformation object containing the reports and pagination details.
     */
    public ContainWithPageInformation getUnloadingReports(int page, int size) {
        // Create a Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<UnloadingReport> reportPage = unloadingReportRepo.findByDeletedFalse(pageable);

        // Convert each UnloadingReport entity to UnloadingReportDTO
        List<UnloadingReportDTO> reportDTOS = reportPage.getContent().stream()
                .map(report -> modelMapper.map(report, UnloadingReportDTO.class))
                .collect(Collectors.toList());

        // Return response as a ContainWithPageInformation object
        return new ContainWithPageInformation(
                reportDTOS,
                new Pagination(reportPage.getNumber(), reportPage.getTotalElements(), reportPage.getTotalPages())
        );
    }

    /**
     * updateUnloadingReport - Updates an existing unloading report.
     * <p>
     * Logic: Fetches the existing report, updates its fields if not null, updates claim count, and saves the updated report.
     *
     * @param unloadingReportDTO The DTO containing updated unloading report details.
     * @return The updated UnloadingReportDTO.
     * @throws EntityNotFoundException If the unloading report is not found.
     */
    public UnloadingReportDTO updateUnloadingReport(UnloadingReportDTO unloadingReportDTO) throws EntityNotFoundException {
        UnloadingReport oldReportData = unloadingReportRepo.findById(unloadingReportDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UnloadingReportService.global.EntityNotFoundException.message", null)));

        // Snapshot claim count BEFORE applying new values to compute only the net delta
        int countBefore = (int) Stream.of(oldReportData.getPlasticBags(), oldReportData.getMixedBags(), oldReportData.getDankiDamage(), oldReportData.getReza(), oldReportData.getWetBags()).filter(e -> e != null && e > 0).count();

        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getJuteQuality1(), oldReportData::setJuteQuality1);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getJuteQuality2(), oldReportData::setJuteQuality2);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getJuteQuality3(), oldReportData::setJuteQuality3);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getDankiDamage(), oldReportData::setDankiDamage);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getReza(), oldReportData::setReza);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getMixedBags(), oldReportData::setMixedBags);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getPlasticBags(), oldReportData::setPlasticBags);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getTotalBags(), oldReportData::setTotalBags);
        PartialUpdateUtil.updateIfNotNull(unloadingReportDTO.getWetBags(), oldReportData::setWetBags);

        // Compute count AFTER updates; only apply the net difference to avoid re-inflating on every edit
        int countAfter = (int) Stream.of(oldReportData.getPlasticBags(), oldReportData.getMixedBags(), oldReportData.getDankiDamage(), oldReportData.getReza(), oldReportData.getWetBags()).filter(e -> e != null && e > 0).count();
        int delta = countAfter - countBefore;
        if (delta != 0) {
            inboundDetailsRepo.findIdByUnloadingReportId(oldReportData.getId()).ifPresent(
                    id -> inboundDetailsRepo.updateClaimCount(id, delta)
            );
        }

        UnloadingReport updatedReport = unloadingReportRepo.save(oldReportData);
        sendUnloadingComplete(updatedReport.getId(), userAuthProvider.getUserDetails().getMills());
        sendUnloadingCompleteToPurchaseExecutive(updatedReport.getId(), userAuthProvider.getUserDetails().getMills());
        return modelMapper.map(updatedReport, UnloadingReportDTO.class);
    }

    /**
     * deleteUnloadingReport - Marks an unloading report as deleted.
     * <p>
     * Logic: Fetches the report by ID, marks it as deleted, saves it, and returns the updated report as a DTO.
     *
     * @param id The ID of the unloading report to delete.
     * @return The updated UnloadingReportDTO.
     * @throws EntityNotFoundException If the unloading report is not found.
     */
    public UnloadingReportDTO deleteUnloadingReport(Long id) throws EntityNotFoundException {

        UnloadingReport unloadingReport = unloadingReportRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("UnloadingReportService.global.EntityNotFoundException.message", null)));
        unloadingReport.setDeleted(true);
        unloadingReportRepo.save(unloadingReport);
        return modelMapper.map(unloadingReport, UnloadingReportDTO.class);
    }

    /**
     * sendUnloadingComplete - Sends a notification for unloading completion.
     * <p>
     * Logic: Fetches inbound details, maps them to a DTO, and sends a notification to the purchase head.
     *
     * @param unloadReportId The ID of the unloading report.
     * @param mills          The list of mill IDs associated with the report.
     */
    @Async
    protected void sendUnloadingComplete(Long unloadReportId, List<Long> mills) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findByUnloadingReportId(unloadReportId).orElse(InboundDetails.builder().build());
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);

            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "Bag Unloading report updated",
                        String.format("Bag unloading report has been updated for %s from %s in %s",
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                                Objects.requireNonNullElse(mills.isEmpty() ? "" : millRepo.findById(mills.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                        ),
                        "inwardReport",
                        Roles.PURCHASE_HEAD,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckImage(), ""),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification: {}", e.getMessage());
        }
    }

    /**
     * sendUnloadingCompleteToPurchaseExecutive - Sends a notification for unloading completion to purchase executives.
     * <p>
     * Logic: Fetches inbound details, maps them to a DTO, and sends a notification to purchase executives.
     *
     * @param unloadReportId The ID of the unloading report.
     * @param mills          The list of mill IDs associated with the report.
     */
    @Async
    protected void sendUnloadingCompleteToPurchaseExecutive(Long unloadReportId, List<Long> mills) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findByUnloadingReportId(unloadReportId).orElse(InboundDetails.builder().build());
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);

            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "Bag Unloading report updated",
                        String.format("Bag unloading report has been updated for %s from %s in %s",
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "") : "",
                                Objects.requireNonNullElse(mills.isEmpty() ? "" : millRepo.findById(mills.get(0)).orElse(Mill.builder().build()).getMillName(), "")
                        ),
                        "inwardReport",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckImage(), ""),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification to purchase executive: {}", e.getMessage());
        }
    }
}
