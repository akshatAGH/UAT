/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.claims.ClaimInformation;
import com.upheadmanagment.millmitra.dto.request_response.inward.claims.Claims;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.record.ClaimReport;
import com.upheadmanagment.millmitra.dto.request_response.inward.record.DynamicRecord;
import com.upheadmanagment.millmitra.dto.request_response.inward.record.InboundUpdateRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.PaymentRequest;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallyPurchaseVoucher;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.helper.QCClaimDynamicInformation;
import com.upheadmanagment.millmitra.entity.helper.QCDynamicField;
import com.upheadmanagment.millmitra.entity.inventory.Godown;
import com.upheadmanagment.millmitra.entity.inward.*;
import com.upheadmanagment.millmitra.entity.inward.qc.QCClaim;
import com.upheadmanagment.millmitra.entity.inward.qc.QualityCheckReport;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.helper.InboundInfoWithClaim;
import com.upheadmanagment.millmitra.repository.inventory.GodownRepo;
import com.upheadmanagment.millmitra.repository.inward.*;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.auth.UserService;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.ReportQueryHelper;
import org.springframework.data.domain.Sort;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InboundService extends BaseService {

    private static final String FEATURE_RECEIVED_DATE_USE_PAYMENT_COMPLETE =
            "feature.wheat_stock.received.use_final_weight";

    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private InwardWeightRepo inwardWeightRepo;
    @Autowired
    private UnloadingReportRepo unloadingReportRepo;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private QCClaimRepo qcClaimRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepo userRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private UserService userService;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private GodownRepo godownRepo;
    @Autowired
    private FeatureSource featureSource;
    @Autowired
    private GatePassRepo gatePassRepo;
    @Autowired
    private WheatStockService wheatStockService;

    /**
     * saveProductDetails
     * <p>
     * Saves product details for inbounding.
     * <p>
     * Logic:
     * - Validates the shipment ID.
     * - Creates and saves InwardWeight and UnloadingReport entities.
     * - Creates and saves InboundDetails entity.
     * - Maps the saved entity to InboundingDTO.
     *
     * @param requestDTO the inbounding request data
     * @return the saved InboundingDTO
     * @throws EntityNotFoundException if the shipment ID is not found
     */
    @Transactional
    public InboundingDTO saveProductDetails(InboundingDTO requestDTO) throws EntityNotFoundException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("InboundService.saveProductDetails.EntityNotFoundException.message", null));
        } else {
            InwardWeight inwardWeight = inwardWeightRepo.save(InwardWeight.builder().shipmentId(requestDTO.getShipmentId()).SaudaId(requestDTO.getSaudaId()).grossWeight(null).netWeight(null).tareWeight(null).build());

            UnloadingReport unloadingReport = unloadingReportRepo.save(UnloadingReport.builder().juteQuality1(null).juteQuality2(null).juteQuality3(null).dankiDamage(null).reza(null).mixedBags(null).totalBags(null).plasticBags(null).build());

            InboundDetails inboundDetails = InboundDetails.builder().brokerId(requestDTO.getBrokerId()).partyId(requestDTO.getPartyId()).shipmentId(requestDTO.getShipmentId()).saudaId(requestDTO.getSaudaId()).inwardWeightId(inwardWeight.getId()).initialQualityCheckReportId(requestDTO.getInitialQualityCheckReportId()).intermediateQualityCheckReportId(requestDTO.getIntermediateQualityCheckReportId()).unloadingReportId(unloadingReport.getId()).millIds(userAuthProvider.getUserDetails().getMills()).saudaStatus(requestDTO.getSaudaStatus()).build();

            inboundDetails = inboundDetailsRepo.save(inboundDetails);
            return modelMapper.map(inboundDetails, InboundingDTO.class);
        }
    }

    /**
     * updateInboundDetails
     * <p>
     * Updates inbound details.
     * <p>
     * Logic:
     * - Validates the inbound details ID.
     * - Updates shipment freight if provided.
     * - Updates other fields of inbound details.
     * - Saves the updated entity and maps it to InboundingDTO.
     *
     * @param requestDTO the inbound update request data
     * @return the updated InboundingDTO
     * @throws EntityNotFoundException if the inbound details or shipment is not found
     */
    @Transactional
    public InboundingDTO updateInboundDetails(InboundUpdateRequest requestDTO) throws EntityNotFoundException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(requestDTO.id()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.EntityNotFoundException.message", null)));

        BigDecimal oldFinalWeight = inboundDetails.getFinalWeight();
        LocalDateTime oldPaymentCompletionTime = inboundDetails.getPaymentCompletionTime();
        LocalDateTime oldCreatedAt = inboundDetails.getCreatedAt();

//        if (Objects.nonNull(requestDTO.freight())) {
//            Shipment shipment = shipmentRepo.findById(inboundDetails.getShipmentId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.ShipmentNotFound.message", null)));
//            PartialUpdateUtil.updateIfNotNull(requestDTO.freight(), shipment::setFreightAmount);
//            shipmentRepo.save(shipment);
//        }

        PartialUpdateUtil.updateIfNotNull(requestDTO.freight(), inboundDetails::setPaymentAmount);
        PartialUpdateUtil.updateIfNotNull(requestDTO.unloadingCharge(), inboundDetails::setUnloadingCharge);
        PartialUpdateUtil.updateIfNotNull(requestDTO.finalWeight(), inboundDetails::setFinalWeight);
        PartialUpdateUtil.updateIfNotNull(requestDTO.less(), inboundDetails::setLess);
        PartialUpdateUtil.updateIfNotNull(requestDTO.additionalDeduction(), inboundDetails::setAdditionalDeduction);
        PartialUpdateUtil.updateBooleanIfNotNull(requestDTO.tdsApplicable(), inboundDetails::setTdsApplicable);
        PartialUpdateUtil.updateIfNotNull(requestDTO.accountName(), inboundDetails::setAccountName);
        PartialUpdateUtil.updateIfNotNull(requestDTO.accountNumber(), inboundDetails::setAccountNumber);
        PartialUpdateUtil.updateIfNotNull(requestDTO.ifscCode(), inboundDetails::setIfscCode);
        PartialUpdateUtil.updateIfNotNull(requestDTO.bankName(), inboundDetails::setBankName);
        PartialUpdateUtil.updateIfNotNull(requestDTO.bankBranch(), inboundDetails::setBankBranch);
        PartialUpdateUtil.updateIfNotNull(requestDTO.bankAddress(), inboundDetails::setBankAddress);

        PartialUpdateUtil.updateIfNotNull(requestDTO.moistureDeduction(), inboundDetails::setMoistureDeduction);
        PartialUpdateUtil.updateIfNotNull(requestDTO.reflectionDeduction(), inboundDetails::setReflectionDeduction);
        PartialUpdateUtil.updateIfNotNull(requestDTO.finalMoisture(), inboundDetails::setFinalMoisture);
        PartialUpdateUtil.updateIfNotNull(requestDTO.finalRefraction(), inboundDetails::setFinalRefraction);
        PartialUpdateUtil.updateIfNotNull(requestDTO.rtgsAmount(), inboundDetails::setRtgsAmount);
        PartialUpdateUtil.updateIfNotNull(requestDTO.rateDifference(), inboundDetails::setRateDifference);
        PartialUpdateUtil.updateIfNotNull(requestDTO.biltyNo(), inboundDetails::setBiltyNo);
        PartialUpdateUtil.updateIfNotNull(requestDTO.deliveryDestination(), inboundDetails::setDeliveryDestination);
        PartialUpdateUtil.updateIfNotNull(requestDTO.form9R(), inboundDetails::setForm9R);
        PartialUpdateUtil.updateIfNotNull(requestDTO.form5R(), inboundDetails::setForm5R);
        PartialUpdateUtil.updateIfNotNull(requestDTO.form9RDate(), inboundDetails::setForm9RDate);
        PartialUpdateUtil.updateIfNotNull(requestDTO.form5RDate(), inboundDetails::setForm5RDate);
        PartialUpdateUtil.updateIfNotNull(requestDTO.tallyVoucherNumber(), inboundDetails::setTallyVoucherNumber);

        inboundDetails = inboundDetailsRepo.save(inboundDetails);

        if (requestDTO.finalWeight() != null
                && featureSource.isEnabled(FEATURE_RECEIVED_DATE_USE_PAYMENT_COMPLETE)) {
            applyWheatStockReceivedChange(inboundDetails, oldFinalWeight, oldPaymentCompletionTime, oldCreatedAt);
        }

        return super.mapFromInboundDetailsEntity(inboundDetails);
    }

    /**
     * getALlInboundDetails
     * <p>
     * Retrieves all inbound details.
     * <p>
     * Logic:
     * - Fetches inbound details based on user role (admin or non-admin).
     * - Maps the entities to a list of InboundingDTO.
     *
     * @return a list of all InboundingDTOs
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public List<InboundingDTO> getALlInboundDetails() throws JsonProcessingException {
        List<InboundDetails> inboundDetails;
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        if (isAdmin) {
            inboundDetails = inboundDetailsRepo.findAllByDeletedFalse();
        } else {
            inboundDetails = inboundDetailsRepo.findAllByDeletedFalseAndMillIdsWithin(millsJson);
        }
        return inboundDetails.stream().map(this::mapFromInboundDetailsEntity).toList();
    }

    /**
     * getInboundDetails
     * <p>
     * Retrieves inbound details by ID.
     * <p>
     * Logic:
     * - Fetches inbound details based on user role (admin or non-admin).
     * - Maps the entity to InboundingDTO.
     *
     * @param id the ID of the inbound details
     * @return the InboundingDTO for the given ID
     * @throws EntityNotFoundException if the inbound details are not found
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public InboundingDTO getInboundDetails(Long id) throws EntityNotFoundException, JsonProcessingException {
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        InboundDetails inboundDetails;
        if (isAdmin) {
            inboundDetails = inboundDetailsRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null)));
        } else {
            inboundDetails = inboundDetailsRepo.findByIdAndMillIdsWithinAndDeletedFalse(id, millsJson).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null)));
        }
        InboundingDTO inboundingDTO = mapFromInboundDetailsEntity(inboundDetails);
        if (inboundingDTO.getShipment().getSupplierResponse() == null)
            if (inboundingDTO.getShipment().getSupplierId() != null)
                partyRepo.findById(inboundingDTO.getShipment().getSupplierId())
                        .ifPresent(party -> inboundingDTO.getShipment().setSupplierResponse(mapFromPartyEntity(party)));
        inboundingDTO.setClaims(claimsInformationForTally(inboundingDTO));
        return inboundingDTO;
    }

    /**
     * getInboundDetailsByDate
     * <p>
     * Retrieves inbound details grouped by Sauda ID for a specific date.
     * <p>
     * Logic:
     * - Fetches inbound details based on the provided date range and user role.
     * - Groups the details by Sauda ID and maps them to InboundResponseDTO.
     *
     * @param dateTime the date to filter inbound details
     * @return a list of InboundResponseDTOs grouped by Sauda ID
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public List<InboundResponseDTO> getInboundDetailsByDate(LocalDateTime dateTime) throws JsonProcessingException {
        if (dateTime == null) {
            dateTime = LocalDateTime.now();
        }
        // Convert to LocalDate to compare without time
        LocalDate dateOnly = dateTime.toLocalDate();
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));

        LocalDateTime startDate = dateOnly.atStartOfDay();
        LocalDateTime endDate = dateOnly.plusDays(1).atStartOfDay();

        // Fetch in deterministic DB order first (newest -> oldest), then group.
        List<InboundDetails> orderedEntities;
        if (isAdmin) {
            orderedEntities = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDescIdDesc(startDate, endDate);
        } else {
            orderedEntities = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithinOrderByCreatedAtDescIdDesc(startDate, endDate, millsJson);
        }

        Map<Long, List<InboundingDTO>> groupedBySaudaId = new LinkedHashMap<>();
        for (InboundDetails entity : orderedEntities) {
            InboundingDTO dto = mapFromInboundDetailsEntity(entity);
            if (!isValidInboundResponseRecord(entity, dto)) {
                continue;
            }
            groupedBySaudaId.computeIfAbsent(dto.getSaudaId(), k -> new ArrayList<>()).add(dto);
        }

        return sortAndBuildInboundResponses(groupedBySaudaId, null);
    }

    /**
     * getInwardSummery
     * <p>
     * Retrieves a summary of inward details for a date range and mill IDs.
     * <p>
     * Logic:
     * - Fetches inbound details based on Sauda statuses, date range, and user role.
     * - Date range uses unload completion ({@code unloading_report.updated_at} when bags are recorded),
     *   otherwise {@link InboundDetails#getPaymentCompletionTime()} — so a truck that entered on an
     *   earlier day but was unloaded/paid later appears on the correct business day.
     * - Groups the details by Sauda ID and maps them to InboundResponseDTO.
     *
     * @param fromDate the start date of the range
     * @param toDate   the end date of the range
     * @param millIds  the list of mill IDs to filter
     * @return a list of InboundResponseDTOs grouped by Sauda ID
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public List<InboundResponseDTO> getInwardSummery(LocalDateTime fromDate, LocalDateTime toDate, List<Long> millIds) throws JsonProcessingException {
        return getInwardSummery(fromDate, toDate, millIds, null);
    }

    public List<InboundResponseDTO> getInwardSummery(
            LocalDateTime fromDate,
            LocalDateTime toDate,
            List<Long> millIds,
            String order
    ) throws JsonProcessingException {
        List<String> saudaStatuses = List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name());
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        LocalDateTime effectiveFromDate = Objects.requireNonNullElse(fromDate, Objects.requireNonNullElse(toDate, LocalDateTime.now()));
        LocalDateTime effectiveToDate = Objects.requireNonNullElse(toDate, effectiveFromDate);
        LocalDateTime startDate = effectiveFromDate.toLocalDate().atStartOfDay();
        LocalDateTime endDate = effectiveToDate.toLocalDate().atTime(23, 59, 59);

        List<Long> resolvedMillIds = millIds;
        if (resolvedMillIds == null || resolvedMillIds.isEmpty()) {
            resolvedMillIds = resolveReportMillIds(null);
        }
        boolean applyMillFilter = !resolvedMillIds.isEmpty();

        List<InboundDetails> summaryEntities;
        if (applyMillFilter) {
            String millsJson = objectMapper.writeValueAsString(resolvedMillIds);
            summaryEntities = inboundDetailsRepo.findAllBySaudaStatusesAndInwardSummaryDateBetweenAndMillIdsWithin(
                    saudaStatuses, startDate, endDate, millsJson);
        } else if (isAdmin) {
            summaryEntities = inboundDetailsRepo.findAllBySaudaStatusesAndInwardSummaryDateBetween(
                    saudaStatuses, startDate, endDate);
        } else {
            String millsJson = objectMapper.writeValueAsString(
                    Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
            summaryEntities = inboundDetailsRepo.findAllBySaudaStatusesAndInwardSummaryDateBetweenAndMillIdsWithin(
                    saudaStatuses, startDate, endDate, millsJson);
        }

        Map<Long, List<InboundingDTO>> groupedBySaudaId = summaryEntities.stream()
                .map(this::mapInwardSummaryInbound)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(InboundingDTO::getSaudaId));

        return sortAndBuildInboundResponses(groupedBySaudaId, order);
    }

    public List<TallyPurchaseVoucher> getPurchaseVoucherPreview(LocalDateTime fromDate, LocalDateTime toDate, List<Long> millIds) throws JsonProcessingException {
        List<String> saudaStatuses = List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name());

        LocalDateTime start = fromDate.toLocalDate().atStartOfDay();
        LocalDateTime end = toDate.toLocalDate().plusDays(1).atStartOfDay().minusSeconds(1);
        List<InboundDetails> inboundEntities = inboundDetailsRepo.findAllBySaudaStatusesAndPaymentCompletionTimeBetween(saudaStatuses, start, end);

        List<InboundingDTO> inboundDTOs = inboundEntities.stream()
                .map(this::mapFromInboundDetailsEntity)
                .toList();

        Set<Long> supplierIds = inboundDTOs.stream()
                .filter(i -> i.getShipment() != null)
                .map(i -> i.getShipment().getSupplierId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, PartyDto> supplierMap =
                partyRepo.findAllById(supplierIds)
                        .stream()
                        .collect(Collectors.toMap(
                                Party::getId,
                                this::mapFromPartyEntity
                        ));
        Set<Long> saudaIds = inboundDTOs.stream()
                .map(InboundingDTO::getSaudaId)
                .collect(Collectors.toSet());

        Map<Long, SaudaBookDTO> saudaMap =
                saudaBookRepo.findAllById(saudaIds)
                        .stream()
                        .collect(Collectors.toMap(
                                SaudaBook::getId,
                                saudaService::mapToSaudaBookEntity
                        ));

        return inboundDTOs.stream()
                .map(inbound -> {

                    inbound.setClaims(claimsInformationForTallyPreview(inbound));

                    if (inbound.getShipment() != null && inbound.getShipment().getSupplierResponse() == null) {
                        Long supplierId = inbound.getShipment().getSupplierId();
                        if (supplierId != null) {
                            inbound.getShipment()
                                    .setSupplierResponse(supplierMap.get(supplierId));
                        }
                    }

                    SaudaBookDTO sauda = saudaMap.get(inbound.getSaudaId());

                    TallyPurchaseVoucher voucher = new TallyPurchaseVoucher();

                    voucher.setInboundId(inbound.getId());
                    voucher.setPartyName(inbound.getParty() != null && inbound.getParty().getName() != null ? inbound.getParty().getName() : null);
                    voucher.setPartyState(inbound.getParty() != null && inbound.getParty().getState() != null ? inbound.getParty().getState() : null);
                    String defaultReference = inbound.getShipment() != null && inbound.getShipment().getInvoiceNumber() != null
                            ? inbound.getShipment().getInvoiceNumber() : null;
                    voucher.setTallyVoucherNumber(inbound.getTallyVoucherNumber());
                    voucher.setReference(StringUtils.hasText(inbound.getTallyVoucherNumber())
                            ? inbound.getTallyVoucherNumber() : defaultReference);
                    // Set invoice number from shipment entity
                    voucher.setInvoiceNumber(inbound.getShipment() != null && inbound.getShipment().getInvoiceNumber() != null ? inbound.getShipment().getInvoiceNumber() : null);
                    voucher.setRate(sauda != null && sauda.getPrice() != null ? sauda.getPrice().doubleValue() : 0);
                    voucher.setQuantity(inbound.getFinalWeight() != null ? inbound.getFinalWeight().doubleValue() : 0);
                    voucher.setGrossWeightOrNetWeight(inbound.getFinalGrossWeight() != null ? "GROSS" : "NET");
                    SaudaTermEnums.PaymentTerm paymentTerm = sauda != null && sauda.getSaudaTerm() != null
                            ? sauda.getSaudaTerm().getPaymentTerm() : null;
                    voucher.setDiscount(paymentTerm != null ? paymentTerm.getCashDiscountPercent() : 0);
                    voucher.setSoudaRetention(calculateSoudaRetentionAmount(sauda, inbound.getFinalWeight()));
                    voucher.setUnloadingCharges(
                            inbound.getUnloadingCharge() != null ?
                                    inbound.getUnloadingCharge().doubleValue() : 0
                    );
                    voucher.setDate(inbound.getPaymentCompletionTime() != null ? inbound.getPaymentCompletionTime().toLocalDate() : (
                            inbound.getCreatedAt() != null ? inbound.getCreatedAt().toLocalDate() : null
                    ));
                    voucher.setBrokerCode(
                            inbound.getBroker() != null && inbound.getBroker().getTallyBrokerCode() != null ?
                                    inbound.getBroker().getTallyBrokerCode() : null
                    );
                    voucher.setTruckNumber(
                            inbound.getShipment() != null ?
                                    inbound.getShipment().getTruckNumber() : null
                    );
                    voucher.setClaims(inbound.getClaims() != null ? inbound.getClaims() : List.of());
                    voucher.setGodownLocation(
                            inbound.getGodown() != null && inbound.getGodown().getName() != null ?
                                    inbound.getGodown().getName() : null
                    );
                    voucher.setLess(
                            inbound.getLess() != null ? inbound.getLess().doubleValue() :
                                    voucher.getQuantity() * 0.01
                    );

                    voucher.setBrokerName(inbound.getBroker() != null ? inbound.getBroker().getName() : null);
                    voucher.setBags(inbound.getUnloadingReport() != null && inbound.getUnloadingReport().getTotalBags() != null ? inbound.getUnloadingReport().getTotalBags().intValue() : null);
                    voucher.setBiltyNo(inbound.getBiltyNo());
                    voucher.setDeliveryDestination(inbound.getDeliveryDestination());
                    voucher.setForm9R(inbound.getForm9R());
                    voucher.setForm5R(inbound.getForm5R());
                    voucher.setNarration(inbound.getRemark());

                    // TDS amount: 1% of (quantity × rate) when tdsApplicable is true
                    if (inbound.isTdsApplicable()) {
                        double purchaseValue = voucher.getQuantity() * voucher.getRate();
                        double tdsPercentage = (inbound.getShipment().getSupplierResponse() != null
                                ? inbound.getShipment().getSupplierResponse().getTdsPercentage() != null
                                ? inbound.getShipment().getSupplierResponse().getTdsPercentage() : 0 : 0) / 100;
                        voucher.setTdsAmount(BigDecimal.valueOf(purchaseValue * tdsPercentage)
                                .setScale(2, RoundingMode.HALF_UP).doubleValue());
                    } else {
                        voucher.setTdsAmount(0);
                    }

                    // RTGS amount stored on the inbound record
                    voucher.setRtgsAmount(
                            inbound.getRtgsAmount() != null ? inbound.getRtgsAmount().doubleValue() : 0
                    );

                    return voucher;

                }).toList();
    }

    /**
     * getInboundDetailsByDateInList
     * <p>
     * Retrieves inbound details for a specific date as a list.
     * <p>
     * Logic:
     * - Fetches inbound details based on the provided date and user role.
     * - Maps the details to a list of InboundingDTO.
     *
     * @param dateTime the date to filter inbound details
     * @return a list of InboundingDTOs for the given date
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public List<InboundingDTO> getInboundDetailsByDateInList(LocalDateTime dateTime) throws JsonProcessingException {
        // Convert to LocalDate to compare without time
        LocalDate dateOnly = dateTime.toLocalDate();
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        List<InboundingDTO> inbounding;
        if (isAdmin) {
            inbounding = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalse(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).toList();
        } else {
            inbounding = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).toList();
        }
        // Fetching all inbound details based on the provided date range
        return inbounding;
    }

    /**
     * getInboundDetailsSummery
     * <p>
     * Retrieves a summary of inbound details for a specific date.
     * <p>
     * Logic:
     * - Fetches inbound details based on Sauda statuses, date, and user role.
     * - Categorizes the details into various statuses and maps them to InboundingDTO.
     *
     * @param dateTime the date to filter inbound details
     * @return a map of categorized inbound details
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public Map<String, List<InboundingDTO>> getInboundDetailsSummery(LocalDateTime dateTime) throws JsonProcessingException {
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        // Convert to LocalDate to compare without time
        LocalDate dateOnly = dateTime.toLocalDate();
        List<Long> inwardWeightIds = inwardWeightRepo.findAllByNetWeightIsNotNullAndNetWeightGreaterThanAndCreatedAtBetweenAndDeletedFalse(BigDecimal.ZERO, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().filter(Objects::nonNull).map(InwardWeight::getId).distinct().toList();

        List<Long> unloadingReportIds = unloadingReportRepo.findAllByTotalBagsIsNotNullAndTotalBagsGreaterThanAndCreatedAtBetweenAndDeletedFalse(0L, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().filter(Objects::nonNull).map(UnloadingReport::getId).distinct().toList();

        List<InboundingDTO> inParking;
        List<InboundingDTO> uploadComplete;
        List<InboundingDTO> initialQcStarted;
        List<InboundingDTO> intermediateQcStarted;
        List<InboundingDTO> inwardWeightComplete;
        List<InboundingDTO> unloadReportComplete;
        List<InboundingDTO> claimRequire;
        if (isAdmin) {
            inParking = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetween(List.of(SaudaStatus.QC_NOT_STARTED.name()), dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            uploadComplete = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetween(List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name()), dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            initialQcStarted = inboundDetailsRepo.findAllByInitialQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            unloadReportComplete = inboundDetailsRepo.findAllByUnloadingReportIdInAndDeletedFalseAndCreatedAtBetween(unloadingReportIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            claimRequire = inboundDetailsRepo.findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalse(0, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            inwardWeightComplete = inboundDetailsRepo.findAllByInwardWeightIdInAndDeletedFalseAndCreatedAtBetween(inwardWeightIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            intermediateQcStarted = inboundDetailsRepo.findAllByIntermediateQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
        } else {
            inParking = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(List.of(SaudaStatus.QC_NOT_STARTED.name()), dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            uploadComplete = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name()), dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            initialQcStarted = inboundDetailsRepo.findAllByInitialQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            unloadReportComplete = inboundDetailsRepo.findAllByUnloadingReportIdInAndDeletedFalseAndCreatedAtBetweenAndMillIdsWithin(unloadingReportIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            claimRequire = inboundDetailsRepo.findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(0, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            inwardWeightComplete = inboundDetailsRepo.findAllByInwardWeightIdInAndDeletedFalseAndCreatedAtBetweenAndMillIdsWithin(inwardWeightIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).filter(Objects::nonNull).distinct().toList();
            intermediateQcStarted = inboundDetailsRepo.findAllByIntermediateQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).distinct().toList();
        }
        return Map.of("InParking", inParking, "UploadComplete", uploadComplete, "InitialQcComplete", initialQcStarted, "IntermediateQcComplete", intermediateQcStarted, "InwardWeightComplete", inwardWeightComplete, "UnloadReportComplete", unloadReportComplete, "ClaimRequire", claimRequire);
    }

    /**
     * getInboundDetailsByDate
     * <p>
     * Retrieves inbound details grouped by Sauda ID for a date range.
     * <p>
     * Logic:
     * - Fetches inbound details based on the provided date range and user role.
     * - Groups the details by Sauda ID and maps them to InboundResponseDTO.
     *
     * @param fromDate the start date of the range
     * @param toDate   the end date of the range
     * @param cron     whether the method is triggered by a cron job
     * @param millIds  the list of mill IDs to filter
     * @return a list of InboundResponseDTOs grouped by Sauda ID
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public List<InboundResponseDTO> getInboundDetailsByDate(LocalDateTime fromDate, LocalDateTime toDate, boolean cron, List<Long> millIds) throws JsonProcessingException {
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        if (cron) {
            millsJson = objectMapper.writeValueAsString(millIds);
        }
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        toDate = Objects.requireNonNullElse(toDate, fromDate.toLocalDate().atTime(23, 59, 59));

        // Always fetch in deterministic DB order (newest first), then group while preserving that order.
        List<InboundDetails> orderedEntities;
        if (isAdmin) {
            orderedEntities = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDescIdDesc(fromDate, toDate);
        } else {
            orderedEntities = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithinOrderByCreatedAtDescIdDesc(fromDate, toDate, millsJson);
        }

        Map<Long, List<InboundingDTO>> groupedBySaudaId = new LinkedHashMap<>();
        for (InboundDetails entity : orderedEntities) {
            InboundingDTO dto = mapFromInboundDetailsEntity(entity);
            if (!isValidInboundResponseRecord(entity, dto)) {
                continue;
            }
            groupedBySaudaId.computeIfAbsent(dto.getSaudaId(), k -> new ArrayList<>()).add(dto);
        }
        return sortAndBuildInboundResponses(groupedBySaudaId, null);
    }

    private boolean isValidInboundResponseRecord(InboundDetails entity, InboundingDTO dto) {
        return entity != null
                && entity.getId() != null
                && dto != null
                && dto.getId() != null;
    }

    private InboundingDTO mapInwardSummaryInbound(InboundDetails entity) {
        if (entity == null || entity.getId() == null) {
            return null;
        }
        InboundingDTO inboundingDTO = mapFromInboundDetailsEntity(entity);
        if (!isValidInboundResponseRecord(entity, inboundingDTO)) {
            return null;
        }
        inboundingDTO.setClaims(claimsInformationForTally(inboundingDTO));
        if (inboundingDTO.getShipment() != null
                && inboundingDTO.getShipment().getSupplierResponse() == null
                && inboundingDTO.getShipment().getSupplierId() != null) {
            partyRepo.findById(inboundingDTO.getShipment().getSupplierId())
                    .ifPresent(party -> inboundingDTO.getShipment().setSupplierResponse(mapFromPartyEntity(party)));
        }
        return inboundingDTO;
    }

    private List<InboundResponseDTO> sortAndBuildInboundResponses(Map<Long, List<InboundingDTO>> groupedBySaudaId, String order) {
        Sort.Direction createdAtOrder = ReportQueryHelper.parseCreatedAtOrder(order);
        boolean desc = createdAtOrder == Sort.Direction.DESC;
        Comparator<LocalDateTime> createdAtComparator = ReportQueryHelper.createdAtComparator(createdAtOrder);
        Comparator<Long> idComparator = desc
                ? Comparator.nullsLast(Comparator.reverseOrder())
                : Comparator.nullsLast(Comparator.naturalOrder());
        Comparator<InboundingDTO> inboundCreatedAtComparator = Comparator
                .comparing(InboundingDTO::getCreatedAt, createdAtComparator)
                .thenComparing(InboundingDTO::getId, idComparator);

        List<Map.Entry<Long, List<InboundingDTO>>> sortedGroups = groupedBySaudaId.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getValue() != null && !entry.getValue().isEmpty())
                .map(entry -> Map.entry(entry.getKey(), entry.getValue().stream()
                        .filter(dto -> dto != null && dto.getId() != null)
                        .toList()))
                .filter(entry -> !entry.getValue().isEmpty())
                .collect(Collectors.toCollection(ArrayList::new));

        for (Map.Entry<Long, List<InboundingDTO>> entry : sortedGroups) {
            if (entry.getValue() != null) {
                entry.getValue().sort(inboundCreatedAtComparator);
            }
        }

        sortedGroups.sort(Comparator
                .comparing((Map.Entry<Long, List<InboundingDTO>> entry) -> getLatestInboundForSort(entry.getValue(), createdAtOrder),
                        Comparator.nullsLast(inboundCreatedAtComparator))
                .thenComparing(Map.Entry::getKey, idComparator));

        return sortedGroups.stream()
                .map(entry -> {
                    InboundingDTO latestInbound = getLatestInboundForSort(entry.getValue(), createdAtOrder);
                    return InboundResponseDTO.builder()
                            .inboundingDetails(entry.getValue())
                            .saudaBookDetails(saudaService.mapToSaudaBookEntity(
                                    saudaBookRepo.findById(entry.getKey()).orElse(SaudaBook.builder().build())
                            ))
                            .latestInboundCreatedAt(latestInbound != null ? latestInbound.getCreatedAt() : null)
                            .build();
                })
                .toList();
    }

    private InboundingDTO getLatestInboundForSort(List<InboundingDTO> inboundingDetails, Sort.Direction createdAtOrder) {
        if (inboundingDetails == null || inboundingDetails.isEmpty()) {
            return null;
        }
        Comparator<InboundingDTO> comparator = Comparator
                .comparing(InboundingDTO::getCreatedAt, ReportQueryHelper.createdAtComparator(createdAtOrder))
                .thenComparing(InboundingDTO::getId, createdAtOrder == Sort.Direction.ASC
                        ? Comparator.nullsLast(Comparator.naturalOrder())
                        : Comparator.nullsLast(Comparator.reverseOrder()));
        return inboundingDetails.stream()
                .filter(Objects::nonNull)
                .sorted(comparator)
                .reduce((first, second) -> second)
                .orElse(null);
    }

    /**
     * paymentComplete
     * <p>
     * Marks payment as complete for an inbound detail.
     * <p>
     * Logic:
     * - Updates payment amount, deducted amount, and Sauda status.
     * - Updates the truck delivery count in SaudaBook.
     * - Sends notifications for the payment completion.
     *
     * @param paymentRequest the payment request data
     * @return the updated InboundingDTO
     * @throws EntityNotFoundException if the inbound details or SaudaBook is not found
     */
    @Transactional
    public InboundingDTO paymentComplete(PaymentRequest paymentRequest) throws EntityNotFoundException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(paymentRequest.id()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null)));
        LocalDateTime paymentTime = LocalDateTime.now();
        if (featureSource.isEnabled(FEATURE_RECEIVED_DATE_USE_PAYMENT_COMPLETE)) {
            reattributeWheatStockReceivedOnPaymentComplete(inboundDetails, paymentTime);
        }
        inboundDetails.setPaymentAmount(paymentRequest.amount());
        inboundDetails.setRemark(paymentRequest.remark());
        inboundDetails.setDeductedPaymentAmount(paymentRequest.deductedAmount());
        inboundDetails.setSaudaStatus(SaudaStatus.PAYMENT_COMPLETED);
        inboundDetails.setPaymentCompletionTime(paymentTime);
        inboundDetails = inboundDetailsRepo.save(inboundDetails);

        // Stamp exit time on the linked gate pass at the moment payment is completed
        stampGatePassExitTime(inboundDetails);

        SaudaBook saudaBook = saudaBookRepo.findById(inboundDetails.getSaudaId()).orElse(null);
        if (saudaBook != null) {
            saudaBook.setTruckDelivered(saudaBook.getTruckDelivered() + 1);
            if (saudaBook.getTruck() == saudaBook.getTruckDelivered())
                saudaBook.setStatus(SaudaStatus.CLOSED);
            saudaBookRepo.save(saudaBook);
        }

        InboundingDTO response = mapFromInboundDetailsEntity(inboundDetails);

        try {
            sendAppNotification(inboundDetails, response);
        } catch (Exception e) {
            log.error("INBOUND_PAYMENT_COMPLETE_NOTIFICATION_ERROR", e);
        }
        return response;
    }

    /**
     * Stamps the exit date-time on the GatePass that is linked to the given InboundDetails via Shipment.
     * <p>
     * Lookup order: invoice number (preferred, more specific) → truck number (fallback).
     * The exit time is set only if it is not already populated.
     * Failures are logged but must not interrupt the payment-complete flow.
     *
     * @param inboundDetails the persisted inbound detail after payment completion
     */
    private void stampGatePassExitTime(InboundDetails inboundDetails) {
        if (inboundDetails.getShipmentId() == null) return;
        try {
            shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(shipment -> {
                Optional<GatePass> gatePassOpt = Optional.empty();

                if (StringUtils.hasLength(shipment.getInvoiceNumber())) {
                    gatePassOpt = gatePassRepo.findTopByInvoiceNumberIgnoreCaseAndDeletedFalseOrderByCreatedAtDesc(
                            shipment.getInvoiceNumber());
                }
                if (gatePassOpt.isEmpty() && StringUtils.hasLength(shipment.getTruckNumber())) {
                    gatePassOpt = gatePassRepo.findTopByTruckNumberIgnoreCaseAndDeletedFalseOrderByCreatedAtDesc(
                            shipment.getTruckNumber());
                }

                if (gatePassOpt.isEmpty()) {
                    log.debug("No linked gate pass found for shipment [id={}] — skipping exit time stamp", shipment.getId());
                    return;
                }

                GatePass gatePass = gatePassOpt.get();
                if (gatePass.getExitDateTime() == null) {
                    gatePass.setExitDateTime(LocalDateTime.now());
                    gatePassRepo.save(gatePass);
                    log.info("Gate pass [id={}] exit time stamped on payment completion for inbound [id={}]",
                            gatePass.getId(), inboundDetails.getId());
                }
            });
        } catch (Exception e) {
            log.error("Failed to stamp gate pass exit time for inbound [id={}]", inboundDetails.getId(), e);
        }
    }

    public List<TallyPurchaseVoucher> getPurchaseVoucherPreview(LocalDateTime fromDate, LocalDateTime toDate) {
        List<String> saudaStatuses = List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name());

        LocalDateTime start = fromDate.toLocalDate().atStartOfDay();
        LocalDateTime end = toDate.toLocalDate().plusDays(1).atStartOfDay().minusSeconds(1);
        List<InboundDetails> inboundEntities = inboundDetailsRepo.findAllBySaudaStatusesAndPaymentCompletionTimeBetween(saudaStatuses, start, end);

        List<InboundingDTO> inboundDTOs = inboundEntities.stream()
                .map(this::mapFromInboundDetailsEntity)
                .toList();

        Set<Long> supplierIds = inboundDTOs.stream()
                .filter(i -> i.getShipment() != null)
                .map(i -> i.getShipment().getSupplierId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, PartyDto> supplierMap =
                partyRepo.findAllById(supplierIds)
                        .stream()
                        .collect(Collectors.toMap(
                                Party::getId,
                                this::mapFromPartyEntity
                        ));

        Set<Long> inwardWeightIds = inboundEntities.stream()
                .map(InboundDetails::getInwardWeightId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, InwardWeight> inwardWeightMap = inwardWeightRepo.findAllById(inwardWeightIds)
                .stream()
                .collect(Collectors.toMap(InwardWeight::getId, iw -> iw));

        return inboundDTOs.stream()
                .map(inbound -> {

                    inbound.setClaims(claimsInformationForTallyPreview(inbound));

                    if (inbound.getShipment() != null && inbound.getShipment().getSupplierResponse() == null) {
                        Long supplierId = inbound.getShipment().getSupplierId();
                        if (supplierId != null) {
                            inbound.getShipment()
                                    .setSupplierResponse(supplierMap.get(supplierId));
                        }
                    }

                    // Use sauda already populated by mapFromInboundDetailsEntity – avoids redundant saudaMap lookup
                    SaudaBookDTO sauda = inbound.getSauda();

                    TallyPurchaseVoucher voucher = new TallyPurchaseVoucher();

                    voucher.setInboundId(inbound.getId());
                    // Tally-declared ledger name takes priority; fall back to display name
                    voucher.setPartyName(inbound.getParty() != null
                            ? (StringUtils.hasLength(inbound.getParty().getTallyPartyLedger())
                            ? inbound.getParty().getTallyPartyLedger()
                            : inbound.getParty().getName())
                            : null);
                    voucher.setPartyState(inbound.getParty() != null && inbound.getParty().getState() != null ? inbound.getParty().getState() : null);
                    String defaultReference = inbound.getShipment() != null && inbound.getShipment().getInvoiceNumber() != null
                            ? inbound.getShipment().getInvoiceNumber() : null;
                    voucher.setTallyVoucherNumber(inbound.getTallyVoucherNumber());
                    voucher.setReference(StringUtils.hasText(inbound.getTallyVoucherNumber())
                            ? inbound.getTallyVoucherNumber() : defaultReference);
                    // Set invoice number from shipment entity
                    voucher.setInvoiceNumber(inbound.getShipment() != null && inbound.getShipment().getInvoiceNumber() != null ? inbound.getShipment().getInvoiceNumber() : null);
                    voucher.setRate(sauda != null && sauda.getPrice() != null ? sauda.getPrice().doubleValue() : 0);
                    voucher.setQuantity(inbound.getFinalWeight() != null ? inbound.getFinalWeight().doubleValue() : 0);
                    voucher.setGrossWeightOrNetWeight(inbound.getFinalGrossWeight() != null ? "GROSS" : "NET");
                    SaudaTermEnums.PaymentTerm paymentTerm = sauda != null && sauda.getSaudaTerm() != null
                            ? sauda.getSaudaTerm().getPaymentTerm() : null;
                    int cashDiscountPercent = paymentTerm != null ? paymentTerm.getCashDiscountPercent() : 0;
                    voucher.setDiscount(cashDiscountPercent);
                    voucher.setUnloadingCharges(
                            inbound.getUnloadingCharge() != null ?
                                    inbound.getUnloadingCharge().doubleValue() : 0
                    );
                    voucher.setDate(inbound.getPaymentCompletionTime() != null ? inbound.getPaymentCompletionTime().toLocalDate() : (
                            inbound.getCreatedAt() != null ? inbound.getCreatedAt().toLocalDate() : null
                            ));
                    voucher.setBrokerCode(
                            inbound.getBroker() != null && inbound.getBroker().getTallyBrokerCode() != null ?
                                    inbound.getBroker().getTallyBrokerCode() : null
                    );
                    voucher.setTruckNumber(
                            inbound.getShipment() != null ?
                                    inbound.getShipment().getTruckNumber() : null
                    );
                    voucher.setClaims(inbound.getClaims() != null ? inbound.getClaims() : List.of());
                    voucher.setGodownLocation(
                            inbound.getGodown() != null && inbound.getGodown().getName() != null ?
                                    inbound.getGodown().getName() : null
                    );

                    if (inbound.getLess() != null) {
                        // Explicit less: round to 0 decimal places
                        voucher.setLess(inbound.getLess().setScale(0, RoundingMode.HALF_UP).doubleValue());

                    } else if (featureSource.isEnabled("feature.less_calculation.on_weight")) {

                        // Weight-based: quantity × less% → rounded
                        BigDecimal wResult = BigDecimal.valueOf(voucher.getQuantity())
                                .multiply(BigDecimal.valueOf(less))
                                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
                        voucher.setLess(wResult.doubleValue());

                    } else {

                        // Amount-based: quantity × rate/100 × less/100 → rounded
                        BigDecimal aResult = BigDecimal.valueOf(voucher.getQuantity())
                                .multiply(BigDecimal.valueOf(voucher.getRate()))
                                .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(less).divide(BigDecimal.valueOf(100), 5, RoundingMode.HALF_UP))
                                .setScale(0, RoundingMode.HALF_UP);
                        voucher.setLess(aResult.doubleValue());
                    }

                    // ---- Calculations matching generatePaymentAdvicePDF ----
                    PartyDto supplierResp = inbound.getShipment() != null ? inbound.getShipment().getSupplierResponse() : null;

                    // Weight chain: same as generatePaymentAdvicePDF
                    BigDecimal grossWeightBD = inbound.getFinalGrossWeight() != null ? inbound.getFinalGrossWeight() : BigDecimal.ZERO;
                    BigDecimal lessBD;
                    if (inbound.getLess() != null) {
                        lessBD = inbound.getLess().setScale(0, RoundingMode.HALF_UP);
                    } else if (featureSource.isEnabled("feature.less_calculation.on_weight")) {
                        // Weight-based: grossWeight × less% from system property
                        lessBD = grossWeightBD.multiply(BigDecimal.valueOf(less))
                                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
                    } else {
                        // Amount-based: grossWeight × saudaPrice/100 × less/100
                        BigDecimal saudaPriceForLess = sauda != null && sauda.getPrice() != null ? sauda.getPrice() : BigDecimal.ZERO;
                        lessBD = grossWeightBD.multiply(saudaPriceForLess)
                                .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP)
                                .multiply(BigDecimal.valueOf(less).divide(BigDecimal.valueOf(100), 5, RoundingMode.HALF_UP))
                                .setScale(0, RoundingMode.HALF_UP);
                    }
                    BigDecimal netWeightBD = grossWeightBD.subtract(lessBD);
                    BigDecimal saudaPriceBD = sauda != null && sauda.getPrice() != null ? sauda.getPrice() : BigDecimal.ZERO;
                    BigDecimal ratePerKgBD = saudaPriceBD.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                    // Effective rate for 1st WHEAT: rateDifference (per 100g → per kg) if set, else sauda rate
                    BigDecimal diffRatePerKg = ratePerKgBD;
                    if (inbound.getRateDifference() != null && inbound.getRateDifference().compareTo(BigDecimal.ZERO) > 0) {
                        diffRatePerKg = inbound.getRateDifference().divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    }

                    // grossAmount = asPerPartyWeight × effectiveRate (matches generatePaymentAdvicePDF)
                    BigDecimal asPerPartyWeightBD = inbound.getShipment() != null && inbound.getShipment().getWeight() != null
                            ? inbound.getShipment().getWeight() : netWeightBD;
                    BigDecimal grossAmountBD = asPerPartyWeightBD.multiply(diffRatePerKg).setScale(0, RoundingMode.HALF_UP);

                    // Discount: TRN_DAYS 1% CD, THREE_TO_FOUR_DAYS 2% CD
                    BigDecimal discountAmountBD = cashDiscountPercent > 0
                            ? grossAmountBD.multiply(BigDecimal.valueOf(cashDiscountPercent))
                                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO;

                    BigDecimal subtotalAfterDiscountBD = grossAmountBD.subtract(discountAmountBD);
                    BigDecimal retentionPctBD = (sauda != null && sauda.getSaudaTerm() != null && sauda.getSaudaTerm().getSaudaRetention() != null)
                            ? sauda.getSaudaTerm().getSaudaRetention().divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO;
                    BigDecimal retentionAmountBD = Objects.requireNonNullElse(inbound.getFinalWeight(), BigDecimal.ZERO)
                            .multiply(retentionPctBD).setScale(0, RoundingMode.HALF_UP);
                    voucher.setSoudaRetention(retentionAmountBD.doubleValue());
                    BigDecimal amountAfterRetentionBD = subtotalAfterDiscountBD.subtract(retentionAmountBD);
                    BigDecimal qualityClaimAmountBD = BigDecimal.ZERO;
                    if (inbound.getClaims() != null) {
                        for (Claims claim : inbound.getClaims()) {
                            if (claim.getClaimType().equalsIgnoreCase("netWeight")) continue;
                            qualityClaimAmountBD = qualityClaimAmountBD.add(BigDecimal.valueOf(claim.getClaimAmount()));
                        }
                    }
                    qualityClaimAmountBD = qualityClaimAmountBD.setScale(0, RoundingMode.HALF_UP);
                    BigDecimal amountAfterQualityClaimBD = amountAfterRetentionBD.subtract(qualityClaimAmountBD);
                    BigDecimal finalSummeryAmountBD = amountAfterQualityClaimBD.add(retentionAmountBD);

                    // TDS: same formula as generatePaymentAdvicePDF (based on finalSummeryAmount)
                    double tdsPercentageVal = supplierResp != null && supplierResp.getTdsPercentage() != null
                            ? supplierResp.getTdsPercentage() : 0;
                    if (inbound.isTdsApplicable()) {
                        voucher.setTdsAmount(finalSummeryAmountBD
                                .multiply(BigDecimal.valueOf(tdsPercentageVal))
                                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                                .doubleValue());
                    } else {
                        voucher.setTdsAmount(0);
                    }

                    // RTGS amount stored on the inbound record
                    voucher.setRtgsAmount(
                            inbound.getRtgsAmount() != null ? inbound.getRtgsAmount().doubleValue() : 0
                    );

                    // --- New fields matching generatePaymentAdvicePDF data points ---
                    voucher.setFinalGrossWeight(inbound.getFinalGrossWeight() != null ? inbound.getFinalGrossWeight().doubleValue() : 0);
                    voucher.setAdvanceDeducted(inbound.getDeductedPaymentAmount() != null ? inbound.getDeductedPaymentAmount().doubleValue() : 0);
                    voucher.setTdsPercentage(tdsPercentageVal);
                    voucher.setTdsApplicable(inbound.isTdsApplicable());
                    // Other deduction from inbound (additionalDeduction field)
                    voucher.setOtherDedication(inbound.getAdditionalDeduction() != null ? inbound.getAdditionalDeduction().doubleValue() : 0);
                    voucher.setBrokerName(inbound.getBroker() != null ? (StringUtils.hasLength(inbound.getBroker().getTallyBrokerCode()) ? inbound.getBroker().getTallyBrokerCode() : inbound.getBroker().getName()) : null);
                    voucher.setSupplierName(
                            supplierResp != null ? StringUtils.hasLength(supplierResp.getTallyPartyLedger()) ? supplierResp.getTallyPartyLedger() : supplierResp.getName() : (inbound.getShipment() != null ? inbound.getShipment().getSupplier() : null)
                    );
                    voucher.setPanNumber(supplierResp != null ? supplierResp.getPanNumber() : null);
                    voucher.setIfscCode(StringUtils.hasLength(inbound.getIfscCode()) ? inbound.getIfscCode()
                            : (supplierResp != null ? supplierResp.getIfscCode() : null));
                    voucher.setAccountNumber(StringUtils.hasLength(inbound.getAccountNumber()) ? inbound.getAccountNumber()
                            : (supplierResp != null ? supplierResp.getAccountNumber() : null));
                    voucher.setBankBranch(StringUtils.hasLength(inbound.getBankBranch()) ? inbound.getBankBranch()
                            : (supplierResp != null ? supplierResp.getBankBranch() : null));
                    voucher.setBankAddress(StringUtils.hasLength(inbound.getBankAddress()) ? inbound.getBankAddress()
                            : (supplierResp != null ? supplierResp.getBankAddress() : null));
                    voucher.setBankName(StringUtils.hasLength(inbound.getBankName()) ? inbound.getBankName()
                            : (supplierResp != null ? supplierResp.getBankName() : null));
                    // saudaId: use the human-readable String saudaId from SaudaBook, not the DB PK
                    voucher.setSaudaId(sauda != null ? sauda.getSaudaId() : null);

                    // asPerPartyWeight = shipment.weight
                    voucher.setAsPerPartyWeight(
                            inbound.getShipment() != null && inbound.getShipment().getWeight() != null
                                    ? inbound.getShipment().getWeight().doubleValue()
                                    : 0
                    );

                    // asPerUsWeight = inwardWeight.netWeight + inwardWeight.extraWeight
                    InwardWeight iw = inbound.getInwardWeightId() != null
                            ? inwardWeightMap.get(inbound.getInwardWeightId())
                            : null;
                    BigDecimal asPerUsWeightBD = iw != null
                            ? Objects.requireNonNullElse(iw.getNetWeight(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(iw.getExtraWeight(), BigDecimal.ZERO))
                            : BigDecimal.ZERO;
                    voucher.setAsPerUsWeight(asPerUsWeightBD.doubleValue());

                    // rateDifference from inbound summary
                    voucher.setRateDifference(inbound.getRateDifference() != null ? inbound.getRateDifference().doubleValue() : null);

                    // Map Bilty No, Form 9R, Form 5R, Bags
                    voucher.setBiltyNo(inbound.getBiltyNo());
                    voucher.setForm9R(inbound.getForm9R());
                    voucher.setForm5R(inbound.getForm5R());
                    voucher.setBags(inbound.getShipment() != null ? inbound.getShipment().getBags() : null);

                    // Dynamic deliveryDestination resolving with fallbacks
                    String deliveryDestination = inbound.getDeliveryDestination();
                    if (!StringUtils.hasLength(deliveryDestination)) {
                        if (inbound.getShipment() != null && inbound.getShipment().getArrivalFrom() != null) {
                            deliveryDestination = inbound.getShipment().getArrivalFrom();
                        } else if (inbound.getShipment() != null && inbound.getShipment().getParkingStation() != null) {
                            deliveryDestination = inbound.getShipment().getParkingStation();
                        } else if (inbound.getMillIds() != null && !inbound.getMillIds().isEmpty()) {
                            Mill mill = millRepo.findById(inbound.getMillIds().get(0)).orElse(null);
                            if (mill != null) {
                                deliveryDestination = mill.getMillCity() != null ? mill.getMillCity() : mill.getMillName();
                            }
                        }
                    }
                    voucher.setDeliveryDestination(deliveryDestination);

                    // Standard narration generation
                    String brkName = voucher.getBrokerName();
                    double dalali = voucher.getSoudaRetention();
                    String defaultNarration = String.format("BEING %.2f KG. WHEAT (%d BAGS) PURCHASED @ %.2f/-",
                            voucher.getQuantity(),
                            voucher.getBags() != null ? voucher.getBags() : 0,
                            voucher.getRate());
                    if (StringUtils.hasLength(brkName)) {
                        defaultNarration += String.format(" [Broker: %s, Dalali: %.2f]", brkName, dalali);
                    }
                    if (StringUtils.hasLength(inbound.getRemark())) {
                        defaultNarration += " - " + inbound.getRemark();
                    }
                    voucher.setNarration(defaultNarration);

                    return voucher;

                }).toList();
    }

    /**
     * getClaimInformation
     * <p>
     * Retrieves claim information for an inbound detail.
     * <p>
     * Logic:
     * - Fetches claim details for quality check, weight shortage, unloading, and late arrival.
     * - Maps the claims to ClaimInformation.
     *
     * @param inboundId the ID of the inbound detail
     * @return the ClaimInformation for the given inbound ID
     * @throws EntityNotFoundException if the inbound details are not found
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    public ClaimInformation getClaimInformation(Long inboundId) throws EntityNotFoundException, JsonProcessingException {
        ClaimInformation claimInformation = new ClaimInformation();
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));

        InboundDetails inboundDetails;
        if (isAdmin) {
            inboundDetails = inboundDetailsRepo.findById(inboundId)
                    .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getClaimInformation.EntityNotFoundException.message", null)));
        } else {
            inboundDetails = inboundDetailsRepo.findByIdAndMillIdsWithinAndDeletedFalse(inboundId, millsJson)
                    .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getClaimInformation.EntityNotFoundException.message", null)));
        }

        claimInformation.setInitialQualityCheckClaim(new ArrayList<>());
        if (inboundDetails.getIntermediateQualityCheckReportId() != null) {
            claimInformation.setIntermediateQualityCheckClaim(getQualityCheckClaim(inboundDetails.getIntermediateQualityCheckReportId(), inboundDetails));
        } else {
            claimInformation.setIntermediateQualityCheckClaim(new ArrayList<>());
        }

        if (featureSource.isEnabled("feature.qc.use_final_qc") && inboundDetails.getFinalQualityCheckReportId() != null) {
            claimInformation.setFinalQualityCheckClaim(getQualityCheckClaim(inboundDetails.getFinalQualityCheckReportId(), inboundDetails));
        } else {
            claimInformation.setFinalQualityCheckClaim(new ArrayList<>());
        }

        if (inboundDetails.getInwardWeightId() != null) {
            claimInformation.setWeightShortageClaim(getInwardClaim(inboundDetails.getInwardWeightId(), inboundDetails.getSaudaStatus()));
        } else {
            claimInformation.setWeightShortageClaim(new ArrayList<>());
        }
        if (inboundDetails.getUnloadingReportId() != null) {
            claimInformation.setUnloadingReportClaim(getUnloadingClaim(inboundDetails.getUnloadingReportId()));
        } else {
            claimInformation.setUnloadingReportClaim(new ArrayList<>());
        }
        if (inboundDetails.getSaudaId() != null) {
            claimInformation.setLateArrivalClaim(getLateArrivalClaim(inboundDetails.getSaudaId()));
        } else {
            claimInformation.setLateArrivalClaim(new ArrayList<>());
        }
        return claimInformation;
    }

    /**
     * getClaimInformationForTally
     * <p>
     * Duplicate of {@link #getClaimInformation(Long)} used exclusively by the Tally voucher
     * preview flow.  Unlike the original it skips the per-user mill-scope filter and fetches
     * the entity directly by ID, so records that are valid but outside the calling user's
     * assigned mills are never rejected with a 404.
     *
     * @param inboundId the ID of the inbound detail
     * @return the ClaimInformation for the given inbound ID, or an empty one if not found
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    private ClaimInformation getClaimInformationForTally(Long inboundId) throws JsonProcessingException {
        ClaimInformation claimInformation = new ClaimInformation();
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        if (inboundDetails == null) {
            claimInformation.setInitialQualityCheckClaim(new ArrayList<>());
            claimInformation.setIntermediateQualityCheckClaim(new ArrayList<>());
            claimInformation.setFinalQualityCheckClaim(new ArrayList<>());
            claimInformation.setWeightShortageClaim(new ArrayList<>());
            claimInformation.setUnloadingReportClaim(new ArrayList<>());
            claimInformation.setLateArrivalClaim(new ArrayList<>());
            return claimInformation;
        }

        claimInformation.setInitialQualityCheckClaim(new ArrayList<>());
        if (inboundDetails.getIntermediateQualityCheckReportId() != null) {
            claimInformation.setIntermediateQualityCheckClaim(getQualityCheckClaim(inboundDetails.getIntermediateQualityCheckReportId(), inboundDetails));
        } else {
            claimInformation.setIntermediateQualityCheckClaim(new ArrayList<>());
        }

        if (inboundDetails.getFinalQualityCheckReportId() != null) {
            claimInformation.setFinalQualityCheckClaim(getQualityCheckClaim(inboundDetails.getFinalQualityCheckReportId(), inboundDetails));
        } else {
            claimInformation.setFinalQualityCheckClaim(new ArrayList<>());
        }

        if (inboundDetails.getInwardWeightId() != null) {
            claimInformation.setWeightShortageClaim(getInwardClaim(inboundDetails.getInwardWeightId(), inboundDetails.getSaudaStatus()));
        } else {
            claimInformation.setWeightShortageClaim(new ArrayList<>());
        }
        if (inboundDetails.getUnloadingReportId() != null) {
            claimInformation.setUnloadingReportClaim(getUnloadingClaim(inboundDetails.getUnloadingReportId()));
        } else {
            claimInformation.setUnloadingReportClaim(new ArrayList<>());
        }
        if (inboundDetails.getSaudaId() != null) {
            claimInformation.setLateArrivalClaim(getLateArrivalClaim(inboundDetails.getSaudaId()));
        } else {
            claimInformation.setLateArrivalClaim(new ArrayList<>());
        }
        return claimInformation;
    }

    /**
     * updateClaimInformation
     * <p>
     * Updates claim information for an inbound detail.
     * <p>
     * Logic:
     * - Updates claims for quality check, unloading, weight shortage, and late arrival.
     * - Sends notifications based on the claim status.
     *
     * @param claimInformation the claim information to update
     * @param inboundId        the ID of the inbound detail
     * @param requestStatus    the status of the request
     */
    @Transactional
    public void updateClaimInformation(ClaimInformation claimInformation, Long inboundId, ResponseStatus requestStatus) {
        AtomicBoolean updated = new AtomicBoolean(false);
        boolean isPurchaseHead = userAuthProvider.getUserDetails().getRoles().contains(Roles.PURCHASE_HEAD.name());
        ResponseStatus effectiveStatus = (isPurchaseHead && requestStatus == ResponseStatus.REQUEST)
                ? ResponseStatus.ACCEPT
                : requestStatus;

        // Acquire pessimistic lock to serialize concurrent requests for the same inbound record
        inboundDetailsRepo.findByIdForUpdate(inboundId);

        // 1. Intermediate Quality Check Claims (QC)
        if (featureSource.isEnabled("feature.qc.use_final_qc")) {
            if (claimInformation.getFinalQualityCheckClaim() != null) {
                claimInformation.getFinalQualityCheckClaim().forEach(record -> {
                    QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(record.parentId()).orElse(null);
                    if (qcClaim != null) {
                        switch (record.fieldName()) {
                            case "moisture":
                                if (effectiveStatus == ResponseStatus.COMMIT) { // PATCH
                                    qcClaim.setMoistureClaimAmount(record.acceptedValue()); // Only update amount
                                    qcClaimRepo.save(qcClaim); // Save changes
                                    break;
                                }
                                boolean moistureWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getMoistureClaimStatus());
                                qcClaim.setMoistureClaimAmount(record.acceptedValue());
                                qcClaim.setMoistureClaimStatus(effectiveStatus);
                                if (!Objects.requireNonNullElse(qcClaim.getMoistureClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setMoistureClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !moistureWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim); // Ensure it gets saved in both cases
                                break;
                            case "hectorLiter":
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    qcClaim.setHectorLiterClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean hectorLiterWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getHectorLiterClaimStatus());
                                qcClaim.setHectorLiterClaimAmount(record.acceptedValue());
                                qcClaim.setHectorLiterClaimStatus(effectiveStatus);
                                if (!Objects.requireNonNullElse(qcClaim.getHectorLiterClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setHectorLiterClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !hectorLiterWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            case "refraction":
                                if (effectiveStatus == ResponseStatus.COMMIT) {  // PATCH
                                    qcClaim.setRefractionClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean refractionWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getRefractionClaimStatus());
                                if (!Objects.requireNonNullElse(qcClaim.getRefractionClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setRefractionClaimAmount(record.acceptedValue());
                                qcClaim.setRefractionClaimStatus(effectiveStatus);
                                qcClaim.setRefractionClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !refractionWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            case "gluten":
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    qcClaim.setGlutenClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean glutenWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getGlutenClaimStatus());
                                if (!Objects.requireNonNullElse(qcClaim.getGlutenClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setGlutenClaimAmount(record.acceptedValue());
                                qcClaim.setGlutenClaimStatus(effectiveStatus);
                                qcClaim.setGlutenClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !glutenWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            case "sedimentationValue":
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    qcClaim.setSedimentationValueClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean sedimentationWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getSedimentationValueClaimStatus());
                                if (!Objects.requireNonNullElse(qcClaim.getSedimentationValueClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setSedimentationValueClaimAmount(record.acceptedValue());
                                qcClaim.setSedimentationValueClaimStatus(effectiveStatus);
                                qcClaim.setSedimentationValueClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !sedimentationWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            default:
                                // Dynamic field — update the corresponding entry in qcDynamicFields
                                Map<String, QCClaimDynamicInformation> dynFieldsFinal =
                                        new HashMap<>(Objects.requireNonNullElse(qcClaim.getQcDynamicFields(), new HashMap<>()));
                                QCClaimDynamicInformation dynInfoFinal = dynFieldsFinal.getOrDefault(
                                        record.fieldName(), QCClaimDynamicInformation.builder().claim(true).build());
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    dynInfoFinal.setClaimAmount(record.acceptedValue());
                                    dynFieldsFinal.put(record.fieldName(), dynInfoFinal);
                                    qcClaim.setQcDynamicFields(dynFieldsFinal);
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean dynFinalWasAccepted = ResponseStatus.ACCEPT.equals(dynInfoFinal.getClaimStatus());
                                if (!Objects.requireNonNullElse(dynInfoFinal.getClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                dynInfoFinal.setClaimAmount(record.acceptedValue());
                                dynInfoFinal.setClaimStatus(effectiveStatus);
                                dynInfoFinal.setClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !dynFinalWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                dynFieldsFinal.put(record.fieldName(), dynInfoFinal);
                                qcClaim.setQcDynamicFields(dynFieldsFinal);
                                qcClaimRepo.save(qcClaim);
                                break;
                        }
                        // only run below notification logic for non-COMMIT
                        if (effectiveStatus != ResponseStatus.COMMIT) { // PATCH
                            if (!effectiveStatus.equals(ResponseStatus.ACCEPT)) {
                                try {
                                    sendQCClaimInformationToPurchaseHead(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
                                    sendQCClaimApprovalToUnloadSupervisor(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
                                } catch (Exception e) {
                                    log.error("Error occurred while sending notification", e);
                                }
                            } else {
                                if (!updated.get()) {
                                    if (!isPurchaseHead) sendQCClaimInformationApproveToPurchaseExecutive(inboundId);
                                    sendQCClaimInfoApproveToUnloadSupervisor(inboundId);
                                } else {
                                    if (!isPurchaseHead) sendQCClaimInformationUpdatedToPurchaseExecutive(inboundId);
                                    sendQCClaimInformationUpdatedUnloadSupervisor(inboundId);
                                }
                            }
                        }
                    }
                });
            }
        } else {
            if (claimInformation.getIntermediateQualityCheckClaim() != null) {
                claimInformation.getIntermediateQualityCheckClaim().forEach(record -> {
                    QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(record.parentId()).orElse(null);
                    if (qcClaim != null) {
                        switch (record.fieldName()) {
                            case "moisture":
                                if (effectiveStatus == ResponseStatus.COMMIT) { // PATCH
                                    qcClaim.setMoistureClaimAmount(record.acceptedValue()); // Only update amount
                                    qcClaimRepo.save(qcClaim); // Save changes
                                    break;
                                }
                                boolean moistureWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getMoistureClaimStatus());
                                qcClaim.setMoistureClaimAmount(record.acceptedValue());
                                qcClaim.setMoistureClaimStatus(effectiveStatus);
                                if (!Objects.requireNonNullElse(qcClaim.getMoistureClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setMoistureClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !moistureWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim); // Ensure it gets saved in both cases
                                break;
                            case "hectorLiter":
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    qcClaim.setHectorLiterClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean hectorLiterWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getHectorLiterClaimStatus());
                                qcClaim.setHectorLiterClaimAmount(record.acceptedValue());
                                qcClaim.setHectorLiterClaimStatus(effectiveStatus);
                                if (!Objects.requireNonNullElse(qcClaim.getHectorLiterClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setHectorLiterClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !hectorLiterWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            case "refraction":
                                if (effectiveStatus == ResponseStatus.COMMIT) {  // PATCH
                                    qcClaim.setRefractionClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean refractionWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getRefractionClaimStatus());
                                if (!Objects.requireNonNullElse(qcClaim.getRefractionClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setRefractionClaimAmount(record.acceptedValue());
                                qcClaim.setRefractionClaimStatus(effectiveStatus);
                                qcClaim.setRefractionClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !refractionWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            case "gluten":
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    qcClaim.setGlutenClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean glutenWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getGlutenClaimStatus());
                                if (!Objects.requireNonNullElse(qcClaim.getGlutenClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setGlutenClaimAmount(record.acceptedValue());
                                qcClaim.setGlutenClaimStatus(effectiveStatus);
                                qcClaim.setGlutenClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !glutenWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            case "sedimentationValue":
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    qcClaim.setSedimentationValueClaimAmount(record.acceptedValue());
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean sedimentationWasAccepted = ResponseStatus.ACCEPT.equals(qcClaim.getSedimentationValueClaimStatus());
                                if (!Objects.requireNonNullElse(qcClaim.getSedimentationValueClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                qcClaim.setSedimentationValueClaimAmount(record.acceptedValue());
                                qcClaim.setSedimentationValueClaimStatus(effectiveStatus);
                                qcClaim.setSedimentationValueClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !sedimentationWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                qcClaimRepo.save(qcClaim);
                                break;
                            default:
                                // Dynamic field — update the corresponding entry in qcDynamicFields
                                Map<String, QCClaimDynamicInformation> dynFieldsInter =
                                        new HashMap<>(Objects.requireNonNullElse(qcClaim.getQcDynamicFields(), new HashMap<>()));
                                QCClaimDynamicInformation dynInfoInter = dynFieldsInter.getOrDefault(
                                        record.fieldName(), QCClaimDynamicInformation.builder().claim(true).build());
                                if (effectiveStatus == ResponseStatus.COMMIT) {
                                    dynInfoInter.setClaimAmount(record.acceptedValue());
                                    dynFieldsInter.put(record.fieldName(), dynInfoInter);
                                    qcClaim.setQcDynamicFields(dynFieldsInter);
                                    qcClaimRepo.save(qcClaim);
                                    break;
                                }
                                boolean dynInterWasAccepted = ResponseStatus.ACCEPT.equals(dynInfoInter.getClaimStatus());
                                if (!Objects.requireNonNullElse(dynInfoInter.getClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                    updated.set(true);
                                dynInfoInter.setClaimAmount(record.acceptedValue());
                                dynInfoInter.setClaimStatus(effectiveStatus);
                                dynInfoInter.setClaimPercentage(record.otherValue());
                                if (effectiveStatus == ResponseStatus.ACCEPT && !dynInterWasAccepted)
                                    inboundDetailsRepo.claimUpdate(inboundId);
                                dynFieldsInter.put(record.fieldName(), dynInfoInter);
                                qcClaim.setQcDynamicFields(dynFieldsInter);
                                qcClaimRepo.save(qcClaim);
                                break;
                        }
                        // only run below notification logic for non-COMMIT
                        if (effectiveStatus != ResponseStatus.COMMIT) { // PATCH
                            if (!effectiveStatus.equals(ResponseStatus.ACCEPT)) {
                                try {
                                    sendQCClaimInformationToPurchaseHead(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
                                    sendQCClaimApprovalToUnloadSupervisor(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
                                } catch (Exception e) {
                                    log.error("Error occurred while sending notification", e);
                                }
                            } else {
                                if (!updated.get()) {
                                    if (!isPurchaseHead) sendQCClaimInformationApproveToPurchaseExecutive(inboundId);
                                    sendQCClaimInfoApproveToUnloadSupervisor(inboundId);
                                } else {
                                    if (!isPurchaseHead) sendQCClaimInformationUpdatedToPurchaseExecutive(inboundId);
                                    sendQCClaimInformationUpdatedUnloadSupervisor(inboundId);
                                }
                            }
                        }
                    }
                });
            }
        }

        // 2. Unloading Report Claim Patch
        if (claimInformation.getUnloadingReportClaim() != null) {
            claimInformation.getUnloadingReportClaim().forEach(record -> {
                UnloadingReport unloadingReport = unloadingReportRepo.findById(record.parentId()).orElse(null);
                if (unloadingReport != null) {
                    switch (record.fieldName()) {
                        case "dankiDamage":
                            if (effectiveStatus == ResponseStatus.COMMIT) {
                                unloadingReport.setDankiDamageAcceptedAmount(record.acceptedValue());
                                unloadingReportRepo.save(unloadingReport);
                                break;
                            }
                            boolean dankiWasAccepted = ResponseStatus.ACCEPT.equals(unloadingReport.getDankiDamageStatus());
                            if (!Objects.requireNonNullElse(unloadingReport.getDankiDamageAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setDankiDamageAcceptedAmount(record.acceptedValue());
                            unloadingReport.setDankiDamageStatus(effectiveStatus);
                            if (!dankiWasAccepted && effectiveStatus == ResponseStatus.ACCEPT)
                                inboundDetailsRepo.claimUpdate(inboundId);
                            unloadingReportRepo.save(unloadingReport);
                            break;
                        case "reza":
                            if (effectiveStatus == ResponseStatus.COMMIT) {
                                unloadingReport.setRezaAcceptedAmount(record.acceptedValue());
                                unloadingReportRepo.save(unloadingReport);
                                break;
                            }
                            boolean rezaWasAccepted = ResponseStatus.ACCEPT.equals(unloadingReport.getRezaStatus());
                            if (!Objects.requireNonNullElse(unloadingReport.getRezaAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setRezaAcceptedAmount(record.acceptedValue());
                            unloadingReport.setRezaStatus(effectiveStatus);
                            if (!rezaWasAccepted && effectiveStatus == ResponseStatus.ACCEPT)
                                inboundDetailsRepo.claimUpdate(inboundId);
                            unloadingReportRepo.save(unloadingReport);
                            break;
                        case "mixedBags":
                            if (effectiveStatus == ResponseStatus.COMMIT) {
                                unloadingReport.setMixedBagsAcceptedAmount(record.acceptedValue());
                                unloadingReportRepo.save(unloadingReport);
                                break;
                            }
                            boolean mixedBagsWasAccepted = ResponseStatus.ACCEPT.equals(unloadingReport.getMixedBagsStatus());
                            if (!Objects.requireNonNullElse(unloadingReport.getMixedBagsAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setMixedBagsAcceptedAmount(record.acceptedValue());
                            unloadingReport.setMixedBagsStatus(effectiveStatus);
                            if (!mixedBagsWasAccepted && effectiveStatus == ResponseStatus.ACCEPT)
                                inboundDetailsRepo.claimUpdate(inboundId);
                            unloadingReportRepo.save(unloadingReport);
                            break;
                        case "plasticBags":
                            if (effectiveStatus == ResponseStatus.COMMIT) {
                                unloadingReport.setPlasticBagsAcceptedAmount(record.acceptedValue());
                                unloadingReportRepo.save(unloadingReport);
                                break;
                            }
                            boolean plasticBagsWasAccepted = ResponseStatus.ACCEPT.equals(unloadingReport.getPlasticBagsStatus());
                            if (!Objects.requireNonNullElse(unloadingReport.getPlasticBagsAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setPlasticBagsAcceptedAmount(record.acceptedValue());
                            unloadingReport.setPlasticBagsStatus(effectiveStatus);
                            if (!plasticBagsWasAccepted && effectiveStatus == ResponseStatus.ACCEPT)
                                inboundDetailsRepo.claimUpdate(inboundId);
                            unloadingReportRepo.save(unloadingReport);
                            break;
                        case "wetBags":
                            if (effectiveStatus == ResponseStatus.COMMIT) {
                                unloadingReport.setWetBagsAcceptedAmount(record.acceptedValue());
                                unloadingReportRepo.save(unloadingReport);
                                break;
                            }
                            boolean wetBagsWasAccepted = ResponseStatus.ACCEPT.equals(unloadingReport.getWetBagsStatus());
                            if (!Objects.requireNonNullElse(unloadingReport.getWetBagsAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setWetBagsAcceptedAmount(record.acceptedValue());
                            unloadingReport.setWetBagsStatus(effectiveStatus);
                            if (!wetBagsWasAccepted && effectiveStatus == ResponseStatus.ACCEPT)
                                inboundDetailsRepo.claimUpdate(inboundId);
                            unloadingReportRepo.save(unloadingReport);
                            break;
                    }
                    // only run notifications for non-COMMIT
                    if (effectiveStatus != ResponseStatus.COMMIT) {
                        if (!isPurchaseHead) sendDamageClaimInformationApproveToPurchaseExecutive(inboundId);
                        sendDamageClaimInfoApproveUnloadSupervisor(inboundId);
                    }
                }
            });
        }

        // 3. Weight Shortage Claim Patch
        if (claimInformation.getWeightShortageClaim() != null) {
            claimInformation.getWeightShortageClaim().forEach(record -> {
                InwardWeight inwardWeight = inwardWeightRepo.findById(record.parentId()).orElse(null);
                if (inwardWeight != null) {
                    if (effectiveStatus == ResponseStatus.COMMIT) {
                        inwardWeight.setAcceptedAmount(Objects.requireNonNullElse(record.acceptedValue(), BigDecimal.ZERO));
                        inwardWeightRepo.save(inwardWeight);
                        return;
                    }
                    if (!Objects.requireNonNullElse(inwardWeight.getAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                        updated.set(true);
                    boolean weightWasAccepted = ResponseStatus.ACCEPT.equals(inwardWeight.getClaimStatus());
                    inwardWeight.setAcceptedAmount(Objects.requireNonNullElse(record.acceptedValue(), BigDecimal.ZERO));
                    inwardWeight.setClaimStatus(effectiveStatus);
                    inwardWeightRepo.save(inwardWeight);
                    inwardWeight.setDriverClaimAmount(Objects.requireNonNullElse(record.otherValue(), BigDecimal.ZERO));
                    if (!weightWasAccepted && effectiveStatus == ResponseStatus.ACCEPT)
                        inboundDetailsRepo.claimUpdate(inboundId);
                    if (effectiveStatus == ResponseStatus.ACCEPT) {
                        if (!isPurchaseHead) sendShortageClaimInformationApproveToPurchaseExecutive(inboundId);
                        sendShortageClaimInfoApproveToUnloadSupervisor(inboundId);
                    }
                }
            });
        }

        // 4. Late Arrival Claim Patch
        if (claimInformation.getLateArrivalClaim() != null) {
            claimInformation.getLateArrivalClaim().forEach(record -> {
                SaudaBook saudaBook = saudaBookRepo.findById(record.parentId()).orElse(null);
                if (saudaBook != null) {
                    if (effectiveStatus == ResponseStatus.COMMIT) {
                        saudaBook.setLateArrivalAmount(record.acceptedValue());
                        saudaBookRepo.save(saudaBook);
                        return;
                    }
                    saudaBook.setLateArrivalAmount(record.acceptedValue());
                    saudaBook.setClaimStatus(effectiveStatus);
                    saudaBookRepo.save(saudaBook);
                }
            });
        }

        reconcileInboundPendingClaims(inboundId);
    }

    private void reconcileInboundPendingClaims(Long inboundId) {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        if (inboundDetails == null) {
            return;
        }

        int pendingCount = 0;
        Long qcReportId = Objects.requireNonNullElse(
                inboundDetails.getFinalQualityCheckReportId(),
                inboundDetails.getIntermediateQualityCheckReportId()
        );
        if (qcReportId != null) {
            QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(qcReportId).orElse(null);
            if (qcClaim != null) {
                pendingCount += countPendingQcClaims(qcClaim);
            }
        }

        if (inboundDetails.getUnloadingReportId() != null) {
            UnloadingReport unloading = unloadingReportRepo.findById(inboundDetails.getUnloadingReportId()).orElse(null);
            if (unloading != null) {
                if (isPendingUnloadingClaim(unloading.getDankiDamage(), unloading.getDankiDamageStatus()))
                    pendingCount++;
                if (isPendingUnloadingClaim(unloading.getReza(), unloading.getRezaStatus())) pendingCount++;
                if (isPendingUnloadingClaim(unloading.getMixedBags(), unloading.getMixedBagsStatus())) pendingCount++;
                if (isPendingUnloadingClaim(unloading.getPlasticBags(), unloading.getPlasticBagsStatus()))
                    pendingCount++;
                if (isPendingUnloadingClaim(unloading.getWetBags(), unloading.getWetBagsStatus())) pendingCount++;
            }
        }

        if (inboundDetails.getInwardWeightId() != null) {
            InwardWeight inwardWeight = inwardWeightRepo.findById(inboundDetails.getInwardWeightId()).orElse(null);
            if (inwardWeight != null && inwardWeight.isClaimTrigger() && !ResponseStatus.ACCEPT.equals(inwardWeight.getClaimStatus())) {
                pendingCount++;
            }
        }

        inboundDetailsRepo.setTotalClaimCount(inboundId, Math.max(pendingCount, 0));
    }

    private int countPendingQcClaims(QCClaim qcClaim) {
        int pendingCount = 0;
        if (qcClaim.isMoistureClaim() && !ResponseStatus.ACCEPT.equals(qcClaim.getMoistureClaimStatus()))
            pendingCount++;
        if (qcClaim.isHectorLiterClaim() && !ResponseStatus.ACCEPT.equals(qcClaim.getHectorLiterClaimStatus()))
            pendingCount++;
        if (qcClaim.isRefractionClaim() && !ResponseStatus.ACCEPT.equals(qcClaim.getRefractionClaimStatus()))
            pendingCount++;
        if (qcClaim.isGlutenClaim() && !ResponseStatus.ACCEPT.equals(qcClaim.getGlutenClaimStatus())) pendingCount++;
        if (qcClaim.isSedimentationValueClaim() && !ResponseStatus.ACCEPT.equals(qcClaim.getSedimentationValueClaimStatus()))
            pendingCount++;

        Map<String, QCClaimDynamicInformation> dynamicFields = qcClaim.getQcDynamicFields();
        if (dynamicFields != null && !dynamicFields.isEmpty()) {
            pendingCount += (int) dynamicFields.values().stream()
                    .filter(Objects::nonNull)
                    .filter(QCClaimDynamicInformation::isClaim)
                    .filter(dyn -> !ResponseStatus.ACCEPT.equals(dyn.getClaimStatus()))
                    .count();
        }
        return pendingCount;
    }

    private boolean isPendingUnloadingClaim(Long claimCount, ResponseStatus status) {
        return claimCount != null && claimCount > 0 && !ResponseStatus.ACCEPT.equals(status);
    }

    /**
     * getClaimReport
     *
     * @param fromDate from date for the report
     * @param toDate   to date for the report
     * @param count    number of record to fetch
     * @return List of ClaimReport objects containing claim information
     * @implNote This method retrieves claim reports for a specified date range and count.
     * @since 01-08-25
     */
    public List<ClaimReport> getClaimReport(LocalDateTime fromDate, LocalDateTime toDate, int count) {
        if (count > 0) {
            Page<InboundInfoWithClaim> claimInformationsPage;
            if (inboundDetailsRepo.findAllByPaymentAtBetweenAndDeletedFalse(fromDate, toDate, Pageable.ofSize(count)).isEmpty()) {
                claimInformationsPage = inboundDetailsRepo.findAllByCreatedAtBetweenAndDeletedFalse(fromDate, toDate, Pageable.ofSize(count));
            } else {
                claimInformationsPage = inboundDetailsRepo.findAllByPaymentAtBetweenAndDeletedFalse(fromDate, toDate, Pageable.ofSize(count));
            }
            return claimInformationsPage.getContent().parallelStream()
                    .map(info -> {
                        InboundDetails b = info.inboundDetails();
                        Shipment s = info.shipment();
                        QCClaim qc = info.qcClaim();
                        InwardWeight iw = info.inwardWeight();
                        UnloadingReport ur = info.unloadingReport();

                        ClaimReport.ClaimInformation claimData = buildClaimInformation(qc, ur, iw);

                        return new ClaimReport(
                                b.getId(),
                                s != null ? s.getSupplier() : "--",
                                s != null ? s.getTruckNumber() : "--",
                                b.getCreatedAt(),
                                b.getSaudaStatus(),
                                claimData
                        );
                    })
                    .collect(Collectors.toList());

        } else {
            List<InboundInfoWithClaim> inboundInfoWithClaims;
            if (inboundDetailsRepo.findAllByPaymentAtBetweenAndDeletedFalse(fromDate, toDate).isEmpty()) {
                inboundInfoWithClaims = inboundDetailsRepo.findAllByCreatedAtBetweenAndDeletedFalse(fromDate, toDate);
            } else {
                inboundInfoWithClaims = inboundDetailsRepo.findAllByPaymentAtBetweenAndDeletedFalse(fromDate, toDate);
            }
            return inboundInfoWithClaims.parallelStream()
                    .map(info -> {
                        InboundDetails b = info.inboundDetails();
                        Shipment s = info.shipment();
                        QCClaim qc = info.qcClaim();
                        InwardWeight iw = info.inwardWeight();
                        UnloadingReport ur = info.unloadingReport();

                        ClaimReport.ClaimInformation claimData = buildClaimInformation(qc, ur, iw);

                        return new ClaimReport(
                                b.getId(),
                                s != null ? s.getSupplier() : "--",
                                s != null ? s.getTruckNumber() : "--",
                                b.getCreatedAt(),
                                b.getSaudaStatus(),
                                claimData
                        );
                    })
                    .collect(Collectors.toList());
        }
    }

    /**
     * buildClaimInformation
     * <p>
     * Builds a {@link ClaimReport.ClaimInformation} from QCClaim, UnloadingReport and InwardWeight,
     * including dynamic QC claim fields flattened as top-level keys.
     */
    private ClaimReport.ClaimInformation buildClaimInformation(QCClaim qc, UnloadingReport ur, InwardWeight iw) {
        ClaimReport.ClaimInformation ci = new ClaimReport.ClaimInformation();
        ci.setMoistureClaimAmount(qc != null ? String.valueOf(qc.getMoistureClaimAmount()) : "--");
        ci.setHectorLiterClaimAmount(qc != null ? String.valueOf(qc.getHectorLiterClaimAmount()) : "--");
        ci.setRefractionClaimAmount(qc != null ? String.valueOf(qc.getRefractionClaimAmount()) : "--");
        ci.setGlutenClaimAmount(qc != null ? String.valueOf(qc.getGlutenClaimAmount()) : "--");
        ci.setSedimentationValueClaimAmount(qc != null ? String.valueOf(qc.getSedimentationValueClaimAmount()) : "--");
        ci.setDankiDamageAcceptedAmount(ur != null ? String.valueOf(ur.getDankiDamageAcceptedAmount()) : "--");
        ci.setRezaAcceptedAmount(ur != null ? String.valueOf(ur.getRezaAcceptedAmount()) : "--");
        ci.setMixedBagsAcceptedAmount(ur != null ? String.valueOf(ur.getMixedBagsAcceptedAmount()) : "--");
        ci.setPlasticBagsAcceptedAmount(ur != null ? String.valueOf(ur.getPlasticBagsAcceptedAmount()) : "--");
        ci.setWetBagsAcceptedAmount(ur != null ? String.valueOf(ur.getWetBagsAcceptedAmount()) : "--");
        ci.setAcceptedAmount(iw != null ? String.valueOf(iw.getAcceptedAmount()) : "--");
        ci.setDriverClaimAmount(iw != null ? String.valueOf(iw.getDriverClaimAmount()) : "--");
        if (qc != null && qc.getQcDynamicFields() != null) {
            qc.getQcDynamicFields().forEach((key, dynInfo) -> {
                ci.putDynamic(key + "Claim", dynInfo.isClaim());
                ci.putDynamic(key + "ClaimAmount", dynInfo.getClaimAmount());
                ci.putDynamic(key + "ClaimPercentage", dynInfo.getClaimPercentage());
                ci.putDynamic(key + "ClaimStatus", dynInfo.getClaimStatus());
            });
        }
        return ci;
    }


    @Transactional
    public void godownAssign(Long inboundId, Long godownId) throws EntityNotFoundException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.godownAssign.InboundDetails.EntityNotFoundException.message", null)));
        Godown godown = godownRepo.findByIdAndDeletedFalse(godownId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.godownAssign.Godown.EntityNotFoundException.message", null)));
        inboundDetails.setGodownId(godown.getId());
        inboundDetailsRepo.save(inboundDetails);
    }

    /**
     * sendAppNotification
     * <p>
     * Sends a notification about the completion of unloading.
     * <p>
     * Logic:
     * - Sends notifications to purchase head and purchase executive with relevant details.
     *
     * @param inboundDetails the inbound details entity
     * @param response       the mapped InboundingDTO
     * @throws JsonProcessingException if there is an error in JSON processing
     */
    @Async
    protected void sendAppNotification(InboundDetails inboundDetails, InboundingDTO response) throws JsonProcessingException {
        firebaseService.sendNotification("Truck has left the mill", String.format("Unloading of %s from %s in %s has been completed.", StringUtils.hasLength(response.getShipment().getTruckNumber()) ? response.getShipment().getTruckNumber() : "--", StringUtils.hasLength(response.getShipment().getSupplier().strip()) ? response.getShipment().getSupplier() : Objects.nonNull(response.getShipment().getBrokerId()) ? Objects.requireNonNullElse(brokerRepo.findById(response.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") : Objects.nonNull(response.getShipment().getPartyId()) ? Objects.requireNonNullElse(partyRepo.findById(response.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--", Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "--" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName(), "--")), "inwardReport", Roles.PURCHASE_HEAD, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundDetails.getId(), "truckImage", response.getShipment().getTruckImage(), "truckNo", Objects.requireNonNullElse(response.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(response.getSauda().getSaudaId()) ? response.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(response.getSauda().getPrice(), BigDecimal.ZERO)))));
        firebaseService.sendNotification("Truck has left the mill", String.format("Unloading of %s from %s in %s has been completed.", StringUtils.hasLength(response.getShipment().getTruckNumber()) ? response.getShipment().getTruckNumber() : "--", StringUtils.hasLength(response.getShipment().getSupplier().strip()) ? response.getShipment().getSupplier() : Objects.nonNull(response.getShipment().getBrokerId()) ? Objects.requireNonNullElse(brokerRepo.findById(response.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") : Objects.nonNull(response.getShipment().getPartyId()) ? Objects.requireNonNullElse(partyRepo.findById(response.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--", Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "--" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName(), "--")), "inwardReport", Roles.PURCHASE_EXECUTIVE, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundDetails.getId(), "truckImage", response.getShipment().getTruckImage(), "truckNo", Objects.requireNonNullElse(response.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(response.getSauda().getSaudaId()) ? response.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(response.getSauda().getPrice(), BigDecimal.ZERO)))));
    }

    // FireBase method
    @Async
    protected void sendQCClaimInformationToPurchaseHead(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification("QC Claim approval required", String.format("%s has raised QC claims for %s from %s in %s", executiveName, inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--", Objects.requireNonNullElse(userRepo.findById(inbounding.getShipment().getCreatedBy()).map(userService::mapFromUserEntity).map(e -> e.getMill().isEmpty() ? "" : e.getMill().get(0).getMillName()).orElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName()), "")), "claimApproval", Roles.PURCHASE_HEAD, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO), "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO), "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "", "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""))));
    }

    @Async
    protected void sendQCClaimApprovalToUnloadSupervisor(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification("QC claims raised", String.format("%s  has raised QC claims for %s from %s", executiveName, inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "inwardReport", Roles.UNLOAD_SUPERVISOR, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO), "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO)))));
    }

    @Async
    protected void sendQCClaimInformationApproveToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("QC Claims approved", String.format("QC Claims for %s from %s has been approved", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "claimApproval", Roles.PURCHASE_EXECUTIVE, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO), "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO), "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "", "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendQCClaimInfoApproveToUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("QC Claims approved", String.format("QC Claims for %s from %s has been approved", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "inwardReport", Roles.UNLOAD_SUPERVISOR, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO), "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO)))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendShortageClaimInformationApproveToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("Shortage Claims approved", String.format("Shortage Claims for %s from %s has been approved", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "claimApproval", Roles.PURCHASE_EXECUTIVE, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO), "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO), "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "", "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendShortageClaimInfoApproveToUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("Shortage Claims approved", String.format("Shortage Claims for %s from %s has been approved", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "claimApproval", Roles.UNLOAD_SUPERVISOR, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckImage", inbounding.getShipment().getTruckImage(), "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    /**
     * sendDamageClaimInformationApproveToPurchaseExecutive
     * <p>
     * Sends a notification about the approval of damage claims to the purchase executive.
     * <p>
     * Logic:
     * - Fetches the inbound details and maps them to a DTO.
     * - Sends a notification with relevant details.
     *
     * @param inboundId the ID of the inbound detail
     */
    @Async
    protected void sendDamageClaimInformationApproveToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("Damage Claims approved", String.format("Damage Claims for %s from %s has been approved", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "claimApproval", Roles.PURCHASE_EXECUTIVE, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO), "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO), "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "", "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    /**
     * sendDamageClaimInfoApproveUnloadSupervisor
     * <p>
     * Sends a notification about the approval of damage claims to the unload supervisor.
     * <p>
     * Logic:
     * - Fetches the inbound details and maps them to a DTO.
     * - Sends a notification with relevant details.
     *
     * @param inboundId the ID of the inbound detail
     */
    @Async
    protected void sendDamageClaimInfoApproveUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("Damage Claims approved", String.format("Damage Claims for %s from %s has been approved", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "inwardReport", Roles.UNLOAD_SUPERVISOR, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckImage", inbounding.getShipment().getTruckImage(), "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    /**
     * sendQCClaimInformationApproveToPurchaseExecutive
     * <p>
     * Sends a notification about the approval of QC claims to the purchase executive.
     * <p>
     * Logic:
     * - Fetches the inbound details and maps them to a DTO.
     * - Sends a notification with relevant details.
     *
     * @param inboundId the ID of the inbound detail
     */
    @Async
    protected void sendQCClaimInformationUpdatedToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("QC Claims updated", String.format("QC Claims for %s from %s has been updated", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "claimApproval", Roles.PURCHASE_EXECUTIVE, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO), "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO), "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "", "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    /**
     * sendQCClaimInfoApproveToUnloadSupervisor
     * <p>
     * Sends a notification about the approval of QC claims to the unload supervisor.
     * <p>
     * Logic:
     * - Fetches the inbound details and maps them to a DTO.
     * - Sends a notification with relevant details.
     *
     * @param inboundId the ID of the inbound detail
     */
    @Async
    protected void sendQCClaimInformationUpdatedUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification("QC Claims updated", String.format("QC Claims for %s from %s has been updated", inbounding.getShipment().getTruckNumber(), StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ? inbounding.getShipment().getSupplier() : Objects.nonNull(inbounding.getBroker()) ? Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") : Objects.nonNull(inbounding.getParty()) ? Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"), "inwardReport", Roles.UNLOAD_SUPERVISOR, Map.of("arguments", objectMapper.writeValueAsString(Map.of("inboundId", inboundId, "truckImage", inbounding.getShipment().getTruckImage(), "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""), "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--", "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)))));
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    /**
     * getQualityCheckClaim
     * <p>
     * Retrieves quality check claims for a given quality check report ID.
     * <p>
     * Logic:
     * - Fetches the quality check report and associated claims.
     * - Maps the claims to a list of DynamicRecord objects.
     *
     * @param qualityCheckReportId the ID of the quality check report
     * @param inboundDetails       the inbound details entity
     * @return a list of DynamicRecord objects representing the claims
     */
    private List<DynamicRecord> getQualityCheckClaim(Long qualityCheckReportId, InboundDetails inboundDetails) {
        List<DynamicRecord> records = new ArrayList<>();
        QualityCheckReport qualityCheckReport = qualityCheckReportRepo.findById(qualityCheckReportId).orElse(null);
        QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(qualityCheckReportId).orElse(null);
        // Guard: inwardWeightId may be null for some records; skip lookup to avoid IllegalArgumentException
        Optional<InwardWeight> inwardWeight = inboundDetails.getInwardWeightId() != null
                ? inwardWeightRepo.findById(inboundDetails.getInwardWeightId())
                : Optional.empty();
        boolean isTrigger = inwardWeight.map(e -> e.getNetWeight() != null).orElse(false);
        if (qualityCheckReport != null && qcClaim != null) {
            if (qcClaim.isMoistureClaim())
                records.add(new DynamicRecord("moisture", qualityCheckReport.getMoisture(), qualityCheckReportId, FormSuffix.PERCENTAGE.getValue(), qcClaim.getMoistureClaimAmount(), Objects.requireNonNullElse(qcClaim.getMoistureClaimPercentage(), BigDecimal.ZERO), Objects.requireNonNullElse(qcClaim.getMoistureClaimStatus(), ResponseStatus.PENDING), isTrigger));

            if (qcClaim.isHectorLiterClaim())
                records.add(new DynamicRecord("hectorLiter", qualityCheckReport.getHectorLiter(), qualityCheckReportId, FormSuffix.NONE.getValue(), qcClaim.getHectorLiterClaimAmount(), Objects.requireNonNullElse(qcClaim.getHectorLiterClaimPercentage(), BigDecimal.ZERO), Objects.requireNonNullElse(qcClaim.getHectorLiterClaimStatus(), ResponseStatus.PENDING), isTrigger));

            if (qcClaim.isRefractionClaim())
                records.add(new DynamicRecord("refraction", qualityCheckReport.getRefraction(), qualityCheckReportId, FormSuffix.PERCENTAGE.getValue(), qcClaim.getRefractionClaimAmount(), Objects.requireNonNullElse(qcClaim.getRefractionClaimPercentage(), BigDecimal.ZERO), Objects.requireNonNullElse(qcClaim.getRefractionClaimStatus(), ResponseStatus.PENDING), isTrigger));

            if (qcClaim.isGlutenClaim())
                records.add(new DynamicRecord("gluten", qualityCheckReport.getGluten(), qualityCheckReportId, FormSuffix.PERCENTAGE.getValue(), qcClaim.getGlutenClaimAmount(), Objects.requireNonNullElse(qcClaim.getGlutenClaimPercentage(), BigDecimal.ZERO), Objects.requireNonNullElse(qcClaim.getGlutenClaimStatus(), ResponseStatus.PENDING), isTrigger));
            if (qcClaim.isSedimentationValueClaim())
                records.add(new DynamicRecord("sedimentationValue", qualityCheckReport.getSedimentationValue(), qualityCheckReportId, FormSuffix.LIQUID_MILLILITER.getValue(), qcClaim.getSedimentationValueClaimAmount(), Objects.requireNonNullElse(qcClaim.getSedimentationValueClaimPercentage(), BigDecimal.ZERO), Objects.requireNonNullElse(qcClaim.getSedimentationValueClaimStatus(), ResponseStatus.PENDING), isTrigger));

            // Dynamic claim fields
            Map<String, QCClaimDynamicInformation> dynamicClaimFields = qcClaim.getQcDynamicFields();
            if (dynamicClaimFields != null && !dynamicClaimFields.isEmpty()) {
                Map<String, QCDynamicField> reportDynamicFields = qualityCheckReport.getQcDynamicFields();
                dynamicClaimFields.forEach((key, dynInfo) -> {
                    if (dynInfo != null && dynInfo.isClaim()) {
                        QCDynamicField reportField = reportDynamicFields != null ? reportDynamicFields.get(key) : null;
                        BigDecimal fieldValue = reportField != null ? reportField.getValue() : null;
                        String unitType = reportField != null && reportField.getSuffix() != null ? reportField.getSuffix().getValue() : FormSuffix.NONE.getValue();
                        records.add(new DynamicRecord(
                                key,
                                fieldValue,
                                qualityCheckReportId,
                                unitType,
                                dynInfo.getClaimAmount(),
                                Objects.requireNonNullElse(dynInfo.getClaimPercentage(), BigDecimal.ZERO),
                                Objects.requireNonNullElse(dynInfo.getClaimStatus(), ResponseStatus.PENDING),
                                isTrigger
                        ));
                    }
                });
            }
        }
        return records;
    }

    /**
     * getInwardClaim
     * <p>
     * Retrieves inward claims for a given inward weight ID.
     * <p>
     * Logic:
     * - Fetches the inward weight and maps the claims to a list of DynamicRecord objects.
     *
     * @param inwardId    the ID of the inward weight
     * @param saudaStatus the status of the Sauda
     * @return a list of DynamicRecord objects representing the claims
     */
    private List<DynamicRecord> getInwardClaim(Long inwardId, SaudaStatus saudaStatus) {
        List<DynamicRecord> records = new ArrayList<>();
        InwardWeight inwardWeight = inwardWeightRepo.findById(inwardId).orElse(null);

        if (inwardWeight != null && inwardWeight.isClaimTrigger()) {
            records.add(new DynamicRecord("netWeight", inwardWeight.getNetWeight(), inwardId, FormSuffix.QUANTITY_KILOGRAM.getValue(), inwardWeight.getAcceptedAmount(), Objects.requireNonNullElse(inwardWeight.getDriverClaimAmount(), BigDecimal.ZERO), Objects.requireNonNullElse(inwardWeight.getClaimStatus(), ResponseStatus.PENDING),
//                    saudaStatus.equals(SaudaStatus.PAYMENT_COMPLETED) || saudaStatus.equals(SaudaStatus.UNLOADING_COMPLETE) || saudaStatus.equals(SaudaStatus.CLOSED)
                    true));
        }

        return records;
    }

    /**
     * getUnloadingClaim
     * <p>
     * Retrieves unloading claims for a given unloading report ID.
     * <p>
     * Logic:
     * - Fetches the unloading report and maps the claims to a list of DynamicRecord objects.
     *
     * @param unloadingId the ID of the unloading report
     * @return a list of DynamicRecord objects representing the claims
     */
    private List<DynamicRecord> getUnloadingClaim(Long unloadingId) {
        List<DynamicRecord> records = new ArrayList<>();
        UnloadingReport unloadingReport = unloadingReportRepo.findById(unloadingId).orElse(null);

        if (unloadingReport != null) {
            if (unloadingReport.getDankiDamage() != null && unloadingReport.getDankiDamage() > 0)
                records.add(new DynamicRecord("dankiDamage", unloadingReport.getDankiDamage(), unloadingId, FormSuffix.QUANTITY_BAG.getValue(), unloadingReport.getDankiDamageAcceptedAmount(), BigDecimal.ZERO, Objects.requireNonNullElse(unloadingReport.getDankiDamageStatus(), ResponseStatus.PENDING), true));

            if (unloadingReport.getReza() != null && unloadingReport.getReza() > 0)
                records.add(new DynamicRecord("reza", unloadingReport.getReza(), unloadingId, FormSuffix.QUANTITY_BAG.getValue(), unloadingReport.getRezaAcceptedAmount(), BigDecimal.ZERO, Objects.requireNonNullElse(unloadingReport.getRezaStatus(), ResponseStatus.PENDING), true));

            if (unloadingReport.getMixedBags() != null && unloadingReport.getMixedBags() > 0)
                records.add(new DynamicRecord("mixedBags", unloadingReport.getMixedBags(), unloadingId, FormSuffix.QUANTITY_BAG.getValue(), unloadingReport.getMixedBagsAcceptedAmount(), BigDecimal.ZERO, Objects.requireNonNullElse(unloadingReport.getMixedBagsStatus(), ResponseStatus.PENDING), true));

            if (unloadingReport.getWetBags() != null && unloadingReport.getWetBags() > 0)
                records.add(new DynamicRecord("wetBags", unloadingReport.getWetBags(), unloadingId, FormSuffix.QUANTITY_BAG.getValue(), unloadingReport.getWetBagsAcceptedAmount(), BigDecimal.ZERO, Objects.requireNonNullElse(unloadingReport.getWetBagsStatus(), ResponseStatus.PENDING), true));

            if (unloadingReport.getPlasticBags() != null && unloadingReport.getPlasticBags() > 0)
                records.add(new DynamicRecord("plasticBags", unloadingReport.getPlasticBags(), unloadingId, FormSuffix.QUANTITY_BAG.getValue(), unloadingReport.getPlasticBagsAcceptedAmount(), BigDecimal.ZERO, Objects.requireNonNullElse(unloadingReport.getPlasticBagsStatus(), ResponseStatus.PENDING), true));
        }

        return records;
    }

    /**
     * getLateArrivalClaim
     * <p>
     * Retrieves late arrival claims for a given Sauda ID.
     * <p>
     * Logic:
     * - Calculates the late arrival days and maps the claims to a list of DynamicRecord objects.
     *
     * @param saudaId the ID of the Sauda
     * @return a list of DynamicRecord objects representing the claims
     */
    private List<DynamicRecord> getLateArrivalClaim(Long saudaId) {
        List<DynamicRecord> records = new ArrayList<>();
        SaudaBook saudaBook = saudaBookRepo.findById(saudaId).orElse(null);

        if (saudaBook == null || saudaBook.getExpectedDeliveryDate() == null) {
            return records;
        }

        LocalDate today = LocalDate.now();
        LocalDate expectedDate = saudaBook.getExpectedDeliveryDate().toLocalDate();

        if (expectedDate.isBefore(today)) {
            long daysLate = ChronoUnit.DAYS.between(expectedDate, today);
            records.add(new DynamicRecord("lateArrival", daysLate, saudaId, "days", saudaBook.getLateArrivalAmount(), BigDecimal.ZERO, Objects.requireNonNullElse(saudaBook.getClaimStatus(), ResponseStatus.PENDING), true));
        }

        return records;
    }

    /**
     * claimsInformationForTally
     * <p>
     * Retrieves claims information for tally purposes.
     * <p>
     * Logic:
     * - Fetches claim details for various categories like weight shortage, QC, and unloading.
     * - Maps the claims to a list of Claims objects.
     *
     * @param inboundingDTO the InboundingDTO containing inbound details
     * @return a list of Claims objects
     */
    @SneakyThrows
    private List<Claims> claimsInformationForTally(InboundingDTO inboundingDTO) {
        if (inboundingDTO == null || inboundingDTO.getId() == null) {
            return List.of();
        }
        List<Claims> claims = new ArrayList<>();
        ClaimInformation claimInformation = getClaimInformationForTally(inboundingDTO.getId());
        claimInformation.getWeightShortageClaim().forEach(claim -> {
            claims.add(Claims.builder().claimType(getName(claim.fieldName())).claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .claimDescription(String.format("shortage of %.2f kg", claim.otherValue()))
                    .build());
        });
        // Use final QC claims (which hold accepted/approved amounts) first; fall back to intermediate if empty
        List<DynamicRecord> qcClaims =
                (claimInformation.getFinalQualityCheckClaim() != null && !claimInformation.getFinalQualityCheckClaim().isEmpty())
                        ? claimInformation.getFinalQualityCheckClaim()
                        : Objects.requireNonNullElse(claimInformation.getIntermediateQualityCheckClaim(), java.util.Collections.emptyList());
        qcClaims.forEach(claim -> {
            claims.add(Claims.builder().claimType(getName(claim.fieldName())).claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .claimDescription("on " + claim.otherValue() + "%")
                    .build());
        });
        claimInformation.getUnloadingReportClaim().forEach(claim -> {
            claims.add(Claims.builder().claimType(getName(claim.fieldName())).claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .claimDescription(claim.fieldData() + " no of bags")
                    .build());
        });
        if (inboundingDTO.getShipment() != null && Objects.nonNull(inboundingDTO.getShipment().getFreightAmount()))
//            claims.add(Claims.builder().claimType("Freight Change").claimAmount(Objects.requireNonNullElse(inboundingDTO.getShipment().getFreightAmount(), BigDecimal.ZERO).doubleValue()).build());
            claims.add(Claims.builder().claimType("Freight Change").claimAmount(Objects.requireNonNullElse(inboundingDTO.getPaymentAmount(), BigDecimal.ZERO).doubleValue()).build());
        return claims.stream().filter(e -> e.getClaimAmount() > 0).collect(Collectors.toList());
//        return claims;
    }

    /**
     * claimsInformationForTallyPreview
     * <p>
     * Duplicate of {@link #claimsInformationForTally} used exclusively by
     * {@link #getPurchaseVoucherPreview}.  Differences from the original:
     * <ul>
     *   <li>Uses {@link #getClaimInformationForTally} which fetches by ID without a
     *       per-user mill-scope filter, so valid records are never rejected with 404.</li>
     *   <li>Guards against a {@code null} shipment before accessing freight amount.</li>
     * </ul>
     *
     * @param inboundingDTO the InboundingDTO containing inbound details
     * @return a list of Claims objects
     */
    @SneakyThrows
    private List<Claims> claimsInformationForTallyPreview(InboundingDTO inboundingDTO) {
        List<Claims> claims = new ArrayList<>();
        ClaimInformation claimInformation = getClaimInformationForTally(inboundingDTO.getId());
        claimInformation.getWeightShortageClaim().forEach(claim -> {
            claims.add(Claims.builder().claimType(getName(claim.fieldName())).claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .claimDescription(String.format("shortage of %.2f kg", claim.otherValue()))
                    .build());
        });
        // Use final QC claims (which hold accepted/approved amounts) first; fall back to intermediate if empty
        List<DynamicRecord> qcClaims =
                (claimInformation.getFinalQualityCheckClaim() != null && !claimInformation.getFinalQualityCheckClaim().isEmpty())
                        ? claimInformation.getFinalQualityCheckClaim()
                        : Objects.requireNonNullElse(claimInformation.getIntermediateQualityCheckClaim(), java.util.Collections.emptyList());

        qcClaims.forEach(claim -> {
            claims.add(Claims.builder().claimType(getName(claim.fieldName())).claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .claimDescription("on " + claim.otherValue() + "%")
                    .build());
        });
        claimInformation.getUnloadingReportClaim().forEach(claim -> {
            claims.add(Claims.builder().claimType(getName(claim.fieldName())).claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .claimDescription(claim.fieldData() + " no of bags")
                    .build());
        });
        if (inboundingDTO.getShipment() != null && Objects.nonNull(inboundingDTO.getShipment().getFreightAmount()))
//            claims.add(Claims.builder().claimType("Freight Change").claimAmount(Objects.requireNonNullElse(inboundingDTO.getShipment().getFreightAmount(), BigDecimal.ZERO).doubleValue()).build());
            claims.add(Claims.builder().claimType("Freight Change").claimAmount(Objects.requireNonNullElse(inboundingDTO.getPaymentAmount(), BigDecimal.ZERO).doubleValue()).build());
        return claims.stream().filter(e -> e.getClaimAmount() > 0).collect(Collectors.toList());
    }

    /**
     * getName
     * <p>
     * Retrieves the display name for a given key.
     * <p>
     * Logic:
     * - Maps predefined keys to their corresponding display names.
     *
     * @param key the key to retrieve the name for
     * @return the display name for the key
     */
    private String getName(String key) {
        return switch (key) {
            case "hectorLiter" -> "Hector Liter";
            case "moisture" -> "Moisture";
            case "refraction" -> "Refraction";
            case "gluten" -> "Gluten";
            case "sedimentationValue" -> "Sedimentation Value";
            case "netWeight" -> "Weight Shorage";
            case "dankiDamage" -> "Danki Damage";
            case "reza" -> "Reza";
            case "mixedBags" -> "Mixed Bags";
            case "wetBags" -> "Wet Bags";
            case "plasticBags" -> "Plastic Bags";
            default -> key;
        };
    }

    public QualityCheckReportDTO getAverageQcByShipmentId(Long shipmentId) {
        List<QualityCheckReport> checkReports = qualityCheckReportRepo.findByShipmentIdAndDeletedFalse(shipmentId);
        if (checkReports.isEmpty()) {
            return new QualityCheckReportDTO();
        }

        BigDecimal totalMoisture = BigDecimal.ZERO;
        int moistureCount = 0;
        BigDecimal totalHectorLiter = BigDecimal.ZERO;
        int hectorLiterCount = 0;
        BigDecimal totalRefraction = BigDecimal.ZERO;
        int refractionCount = 0;
        BigDecimal totalGluten = BigDecimal.ZERO;
        int glutenCount = 0;
        BigDecimal totalSedimentationValue = BigDecimal.ZERO;
        int sedimentationValueCount = 0;

        for (QualityCheckReport report : checkReports) {
            if (report.getMoisture() != null) {
                totalMoisture = totalMoisture.add(report.getMoisture());
                moistureCount++;
            }
            if (report.getHectorLiter() != null) {
                totalHectorLiter = totalHectorLiter.add(report.getHectorLiter());
                hectorLiterCount++;
            }
            if (report.getRefraction() != null) {
                totalRefraction = totalRefraction.add(report.getRefraction());
                refractionCount++;
            }
            if (report.getGluten() != null) {
                totalGluten = totalGluten.add(report.getGluten());
                glutenCount++;
            }
            if (report.getSedimentationValue() != null) {
                totalSedimentationValue = totalSedimentationValue.add(report.getSedimentationValue());
                sedimentationValueCount++;
            }
        }

        QualityCheckReportDTO avgReport = new QualityCheckReportDTO();
        if (moistureCount > 0) {
            avgReport.setMoisture(totalMoisture.divide(BigDecimal.valueOf(moistureCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (hectorLiterCount > 0) {
            avgReport.setHectorLiter(totalHectorLiter.divide(BigDecimal.valueOf(hectorLiterCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (refractionCount > 0) {
            avgReport.setRefraction(totalRefraction.divide(BigDecimal.valueOf(refractionCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (glutenCount > 0) {
            avgReport.setGluten(totalGluten.divide(BigDecimal.valueOf(glutenCount), 2, RoundingMode.HALF_UP).toString());
        }
        if (sedimentationValueCount > 0) {
            avgReport.setSedimentationValue(totalSedimentationValue.divide(BigDecimal.valueOf(sedimentationValueCount), 2, RoundingMode.HALF_UP).toString());
        }

        avgReport.setShipmentId(shipmentId);

        return avgReport;
    }

    /**
     * Rebuilds wheat-stock "received" for each day in [fromDate, toDate] from inbound
     * final gross weights bucketed by {@link InboundDetails#getPaymentCompletionTime()},
     * matching the inward summary report. Use once to correct historical mismatches.
     */
    @Transactional
    public void rebuildWheatStockReceivedFromInbounds(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null) {
            fromDate = LocalDate.now();
        }
        if (toDate == null) {
            toDate = fromDate;
        }
        if (toDate.isBefore(fromDate)) {
            LocalDate swap = fromDate;
            fromDate = toDate;
            toDate = swap;
        }

        List<String> saudaStatuses = List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name());
        List<InboundDetails> inbounds = inboundDetailsRepo.findAllBySaudaStatusesAndPaymentCompletionTimeBetween(
                saudaStatuses, fromDate.atStartOfDay(), toDate.atTime(23, 59, 59));

        Map<Long, BigDecimal> shipmentWeights = loadShipmentWeights(inbounds);

        Map<LocalDate, BigDecimal> expectedByDate = new HashMap<>();
        for (InboundDetails inbound : inbounds) {
            if (inbound.getFinalWeight() == null || inbound.getPaymentCompletionTime() == null) {
                continue;
            }
            BigDecimal partyWeight = shipmentWeights.getOrDefault(inbound.getShipmentId(), BigDecimal.ZERO);
            BigDecimal stockKg = resolveReceivedStockKg(inbound.getFinalWeight(), partyWeight);
            if (stockKg.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            expectedByDate.merge(inbound.getPaymentCompletionTime().toLocalDate(), stockKg, BigDecimal::add);
        }

        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            BigDecimal expected = expectedByDate.getOrDefault(cursor, BigDecimal.ZERO);
            wheatStockService.setReceivedForDate(cursor, expected);
            cursor = cursor.plusDays(1);
        }
        log.info("rebuildWheatStockReceivedFromInbounds: rebuilt received for {} to {} ({} inbound rows)",
                fromDate, toDate, inbounds.size());
    }

    private void applyWheatStockReceivedChange(InboundDetails inbound, BigDecimal oldFinalWeight,
            LocalDateTime oldPaymentCompletionTime, LocalDateTime oldCreatedAt) {
        BigDecimal partyWeight = resolvePartyWeight(inbound.getShipmentId());
        BigDecimal oldKg = Objects.requireNonNullElse(resolveReceivedStockKg(oldFinalWeight, partyWeight),
                BigDecimal.ZERO);
        BigDecimal newKg = Objects.requireNonNullElse(resolveReceivedStockKg(inbound.getFinalWeight(), partyWeight),
                BigDecimal.ZERO);

        LocalDateTime oldDate = resolveReceivedStockDate(oldPaymentCompletionTime, oldCreatedAt);
        LocalDateTime newDate = resolveReceivedStockDate(inbound.getPaymentCompletionTime(), inbound.getCreatedAt());

        if (oldDate.toLocalDate().equals(newDate.toLocalDate())) {
            BigDecimal delta = newKg.subtract(oldKg);
            if (delta.compareTo(BigDecimal.ZERO) != 0) {
                log.info(
                        "InboundService.applyWheatStockReceivedChange: inboundId={}, date={}, oldKg={}, newKg={}, delta={}",
                        inbound.getId(), newDate.toLocalDate(), oldKg, newKg, delta);
                wheatStockService.addReceivedForDate(newDate, delta);
            }
            return;
        }

        if (oldKg.compareTo(BigDecimal.ZERO) > 0) {
            log.info(
                    "InboundService.applyWheatStockReceivedChange: inboundId={}, removing {} kg from {}",
                    inbound.getId(), oldKg, oldDate.toLocalDate());
            wheatStockService.addReceivedForDate(oldDate, oldKg.negate());
        }
        if (newKg.compareTo(BigDecimal.ZERO) > 0) {
            log.info(
                    "InboundService.applyWheatStockReceivedChange: inboundId={}, adding {} kg to {}",
                    inbound.getId(), newKg, newDate.toLocalDate());
            wheatStockService.addReceivedForDate(newDate, newKg);
        }
    }

    /**
     * When payment completes after final weight was already entered, stock was booked on
     * {@code createdAt}. Move it to {@code paymentCompletionTime} so wheat stock summary
     * matches the inward summary date.
     */
    private void reattributeWheatStockReceivedOnPaymentComplete(InboundDetails inbound, LocalDateTime paymentTime) {
        if (inbound.getFinalWeight() == null || inbound.getPaymentCompletionTime() != null) {
            return;
        }

        BigDecimal partyWeight = resolvePartyWeight(inbound.getShipmentId());
        BigDecimal stockKg = resolveReceivedStockKg(inbound.getFinalWeight(), partyWeight);
        if (stockKg == null || stockKg.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        LocalDateTime priorDate = Objects.requireNonNullElse(inbound.getCreatedAt(), paymentTime);
        if (priorDate.toLocalDate().equals(paymentTime.toLocalDate())) {
            return;
        }

        log.info(
                "InboundService.reattributeWheatStockReceivedOnPaymentComplete: inboundId={}, moving {} kg from {} to {}",
                inbound.getId(), stockKg, priorDate.toLocalDate(), paymentTime.toLocalDate());
        wheatStockService.addReceivedForDate(priorDate, stockKg.negate());
        wheatStockService.addReceivedForDate(paymentTime, stockKg);
    }

    /**
     * Same value shown as "Final Gross Weight" in inward summary:
     * min(finalWeight, shipment party weight) when mill weight exceeds party weight.
     */
    private BigDecimal resolveReceivedStockKg(BigDecimal finalWeight, BigDecimal partyWeight) {
        if (finalWeight == null) {
            return null;
        }
        BigDecimal safePartyWeight = Objects.requireNonNullElse(partyWeight, BigDecimal.ZERO);
        return finalWeight.compareTo(safePartyWeight) > 0 ? safePartyWeight : finalWeight;
    }

    private BigDecimal resolvePartyWeight(Long shipmentId) {
        if (shipmentId == null) {
            return BigDecimal.ZERO;
        }
        return shipmentRepo.findById(shipmentId)
                .map(shipment -> Objects.requireNonNullElse(shipment.getWeight(), BigDecimal.ZERO))
                .orElse(BigDecimal.ZERO);
    }

    private Map<Long, BigDecimal> loadShipmentWeights(List<InboundDetails> inbounds) {
        Set<Long> shipmentIds = inbounds.stream()
                .map(InboundDetails::getShipmentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (shipmentIds.isEmpty()) {
            return Map.of();
        }
        return shipmentRepo.findAllById(shipmentIds).stream()
                .collect(Collectors.toMap(Shipment::getId,
                        shipment -> Objects.requireNonNullElse(shipment.getWeight(), BigDecimal.ZERO),
                        (a, b) -> a));
    }

    private LocalDateTime resolveReceivedStockDate(LocalDateTime paymentCompletionTime, LocalDateTime createdAt) {
        if (paymentCompletionTime != null) {
            return paymentCompletionTime;
        }
        return Objects.requireNonNullElse(createdAt, LocalDateTime.now());
    }

    /**
     * Retention charge amount = finalWeight × (saudaRetention% / 100).
     * Matches payment advice ({@code ReceiptGenerated}) and Tally DALALI line item.
     */
    private double calculateSoudaRetentionAmount(SaudaBookDTO sauda, BigDecimal finalWeight) {
        BigDecimal retentionPct = (sauda != null && sauda.getSaudaTerm() != null && sauda.getSaudaTerm().getSaudaRetention() != null)
                ? sauda.getSaudaTerm().getSaudaRetention().divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return Objects.requireNonNullElse(finalWeight, BigDecimal.ZERO)
                .multiply(retentionPct)
                .setScale(0, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
