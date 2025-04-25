package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.ClaimInformation;
import com.upheadmanagment.millmitra.dto.Claims;
import com.upheadmanagment.millmitra.dto.InboundResponseDTO;
import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.records.DynamicRecord;
import com.upheadmanagment.millmitra.dto.records.InboundUpdateRequest;
import com.upheadmanagment.millmitra.dto.records.PaymentRequest;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.FormSuffix;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InboundService extends BaseService {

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

    @Transactional
    public InboundingDTO saveProductDetails(InboundingDTO requestDTO) throws EntityNotFoundException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("InboundService.saveProductDetails.EntityNotFoundException.message", null));
        } else {
            InwardWeight inwardWeight = inwardWeightRepo.save(InwardWeight.builder()
                    .shipmentId(requestDTO.getShipmentId())
                    .SaudaId(requestDTO.getSaudaId())
                    .grossWeight(null)
                    .netWeight(null)
                    .tareWeight(null)
                    .build());

            UnloadingReport unloadingReport = unloadingReportRepo.save(UnloadingReport.builder()
                    .juteQuality1(null)
                    .juteQuality2(null)
                    .juteQuality3(null)
                    .dankiDamage(null)
                    .reza(null)
                    .mixedBags(null)
                    .totalBags(null)
                    .plasticBags(null)
                    .build());

            InboundDetails inboundDetails = InboundDetails.builder()
                    .brokerId(requestDTO.getBrokerId())
                    .partyId(requestDTO.getPartyId())
                    .shipmentId(requestDTO.getShipmentId())
                    .saudaId(requestDTO.getSaudaId())
                    .inwardWeightId(inwardWeight.getId())
                    .initialQualityCheckReportId(requestDTO.getInitialQualityCheckReportId())
                    .intermediateQualityCheckReportId(requestDTO.getIntermediateQualityCheckReportId())
                    .unloadingReportId(unloadingReport.getId())
                    .millIds(userAuthProvider.getUserDetails().getMills())
                    .saudaStatus(requestDTO.getSaudaStatus())
                    .build();

            inboundDetails = inboundDetailsRepo.save(inboundDetails);
            return modelMapper.map(inboundDetails, InboundingDTO.class);
        }
    }

    @Transactional
    public InboundingDTO updateInboundDetails(InboundUpdateRequest requestDTO) throws EntityNotFoundException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(requestDTO.id()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.EntityNotFoundException.message", null)));

        if (Objects.nonNull(requestDTO.freight())) {
            Shipment shipment = shipmentRepo.findById(inboundDetails.getShipmentId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.updateInboundDetails.ShipmentNotFound.message", null)));
            PartialUpdateUtil.updateIfNotNull(requestDTO.freight(), shipment::setFreightAmount);
            shipmentRepo.save(shipment);
        }

        PartialUpdateUtil.updateIfNotNull(requestDTO.unloadingCharge(), inboundDetails::setUnloadingCharge);
        PartialUpdateUtil.updateIfNotNull(requestDTO.finalWeight(), inboundDetails::setFinalWeight);
        PartialUpdateUtil.updateIfNotNull(requestDTO.less(), inboundDetails::setLess);
        PartialUpdateUtil.updateIfNotNull(requestDTO.additionalDeduction(), inboundDetails::setAdditionalDeduction);

        inboundDetails = inboundDetailsRepo.save(inboundDetails);
        return super.mapFromInboundDetailsEntity(inboundDetails);
    }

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

    public InboundingDTO getInboundDetails(Long id) throws EntityNotFoundException, JsonProcessingException {
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        InboundDetails inboundDetails;
        if (isAdmin) {
            inboundDetails = inboundDetailsRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null)));
        } else {
            inboundDetails = inboundDetailsRepo.findByIdAndMillIdsWithinAndDeletedFalse(id, millsJson).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null)));
        }
        return mapFromInboundDetailsEntity(inboundDetails);
    }

    public List<InboundResponseDTO> getInboundDetailsByDate(LocalDateTime dateTime) throws JsonProcessingException {
        // Convert to LocalDate to compare without time
        LocalDate dateOnly = dateTime.toLocalDate();
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));

        // Fetching all inbound details based on the provided date range
        Map<Long, List<InboundingDTO>> groupedBySaudaId;
        if (isAdmin) {
            groupedBySaudaId = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalse(
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                    .stream()
                    .map(this::mapFromInboundDetailsEntity)
                    .toList()
                    .stream()
                    .collect(Collectors.groupingBy(InboundingDTO::getSaudaId));
        } else {
            groupedBySaudaId = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson)
                    .stream()
                    .map(this::mapFromInboundDetailsEntity)
                    .toList()
                    .stream()
                    .collect(Collectors.groupingBy(InboundingDTO::getSaudaId));
        }

        // Preparing the response list of InboundResponseDTO based on Sauda ID grouping
        return groupedBySaudaId.entrySet().stream()
                .map(entry -> InboundResponseDTO.builder()
                        .inboundingDetails(entry.getValue())
                        .saudaBookDetails(saudaService.mapToSaudaBookEntity(saudaBookRepo.findById(entry.getKey()).orElse(SaudaBook.builder().build()))).build()).toList();
    }

    public List<InboundResponseDTO> getInwardSummery(LocalDateTime fromDate, LocalDateTime toDate, List<Long> millIds) throws JsonProcessingException {
        List<String> saudaStatuses = List.of(
                SaudaStatus.PAYMENT_COMPLETED.name(),
                SaudaStatus.UNLOADING_COMPLETE.name());
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson;
        if (Objects.isNull(millIds)) {
            millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        } else {
            millsJson = objectMapper.writeValueAsString(millIds);
        }
        Map<Long, List<InboundingDTO>> groupedBySaudaId;
        if (isAdmin) {
            groupedBySaudaId = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetween(saudaStatuses, fromDate.toLocalDate().atStartOfDay(), toDate.toLocalDate().plusDays(1).atStartOfDay().minusSeconds(1))
                    .stream()
                    .map(e -> {
                        InboundingDTO inboundingDTO = mapFromInboundDetailsEntity(e);
                        inboundingDTO.setClaims(claimsInformationForTally(inboundingDTO));
                        return inboundingDTO;
                    })
                    .toList()
                    .stream()
                    .collect(Collectors.groupingBy(InboundingDTO::getSaudaId));
        } else {
            groupedBySaudaId = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(saudaStatuses, fromDate.toLocalDate().atStartOfDay(), toDate.toLocalDate().plusDays(1).atStartOfDay().minusSeconds(1), millsJson)
                    .stream()
                    .map(this::mapFromInboundDetailsEntity)
                    .toList()
                    .stream()
                    .collect(Collectors.groupingBy(InboundingDTO::getSaudaId));
        }

        // Preparing the response list of InboundResponseDTO based on Sauda ID grouping
        return groupedBySaudaId.entrySet().stream()
                .map(entry -> InboundResponseDTO.builder()
                        .inboundingDetails(entry.getValue())
                        .saudaBookDetails(saudaService.mapToSaudaBookEntity(saudaBookRepo.findById(entry.getKey()).orElse(SaudaBook.builder().build()))).build()).toList();
    }

    public List<InboundingDTO> getInboundDetailsByDateInList(LocalDateTime dateTime) throws JsonProcessingException {
        // Convert to LocalDate to compare without time
        LocalDate dateOnly = dateTime.toLocalDate();
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        List<InboundingDTO> inbounding;
        if (isAdmin) {
            inbounding = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalse(
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .toList();
        } else {
            inbounding = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson)
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .toList();
        }
        // Fetching all inbound details based on the provided date range
        return inbounding;
    }

    public Map<String, List<InboundingDTO>> getInboundDetailsSummery(LocalDateTime dateTime) throws JsonProcessingException {
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        // Convert to LocalDate to compare without time
        LocalDate dateOnly = dateTime.toLocalDate();
        List<Long> inwardWeightIds = inwardWeightRepo.findAllByNetWeightIsNotNullAndNetWeightGreaterThanAndCreatedAtBetweenAndDeletedFalse(BigDecimal.ZERO,
                        dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                .stream()
                .filter(Objects::nonNull)
                .map(InwardWeight::getId)
                .distinct()
                .toList();

        List<Long> unloadingReportIds = unloadingReportRepo.findAllByTotalBagsIsNotNullAndTotalBagsGreaterThanAndCreatedAtBetweenAndDeletedFalse(0L,
                        dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                .stream()
                .filter(Objects::nonNull)
                .map(UnloadingReport::getId)
                .distinct()
                .toList();

        List<InboundingDTO> inParking;
        List<InboundingDTO> uploadComplete;
        List<InboundingDTO> initialQcStarted;
        List<InboundingDTO> intermediateQcStarted;
        List<InboundingDTO> inwardWeightComplete;
        List<InboundingDTO> unloadReportComplete;
        List<InboundingDTO> claimRequire;
        if (isAdmin) {
            inParking = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetween(
                            List.of(SaudaStatus.QC_NOT_STARTED.name()),
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            uploadComplete = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetween(
                            List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name()),
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            initialQcStarted = inboundDetailsRepo.findAllByInitialQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            unloadReportComplete = inboundDetailsRepo.findAllByUnloadingReportIdInAndDeletedFalseAndCreatedAtBetween(unloadingReportIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            claimRequire = inboundDetailsRepo.findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalse(0, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            inwardWeightComplete = inboundDetailsRepo.findAllByInwardWeightIdInAndDeletedFalseAndCreatedAtBetween(inwardWeightIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay())
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            intermediateQcStarted = inboundDetailsRepo.findAllByIntermediateQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalse(
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
        } else {
            inParking = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(
                            List.of(SaudaStatus.QC_NOT_STARTED.name()),
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson)
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            uploadComplete = inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(
                            List.of(SaudaStatus.PAYMENT_COMPLETED.name(), SaudaStatus.UNLOADING_COMPLETE.name()),
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson)
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            initialQcStarted = inboundDetailsRepo.findAllByInitialQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
                    dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream().map(super::mapFromInboundDetailsEntity).distinct().toList();
            unloadReportComplete = inboundDetailsRepo.findAllByUnloadingReportIdInAndDeletedFalseAndCreatedAtBetweenAndMillIdsWithin(unloadingReportIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson)
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            claimRequire = inboundDetailsRepo.findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(0, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson)
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            inwardWeightComplete = inboundDetailsRepo.findAllByInwardWeightIdInAndDeletedFalseAndCreatedAtBetweenAndMillIdsWithin(inwardWeightIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson)
                    .stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
            intermediateQcStarted = inboundDetailsRepo.findAllByIntermediateQualityCheckReportIdIsNotNullAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
                            dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), millsJson).stream()
                    .map(super::mapFromInboundDetailsEntity)
                    .distinct()
                    .toList();
        }
        return Map.of(
                "InParking", inParking,
                "UploadComplete", uploadComplete,
                "InitialQcComplete", initialQcStarted,
                "IntermediateQcComplete", intermediateQcStarted,
                "InwardWeightComplete", inwardWeightComplete,
                "UnloadReportComplete", unloadReportComplete,
                "ClaimRequire", claimRequire
        );
    }

    public List<InboundResponseDTO> getInboundDetailsByDate(LocalDateTime fromDate, LocalDateTime toDate, boolean cron, List<Long> millIds) throws JsonProcessingException {
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        if (cron) {
            millsJson = objectMapper.writeValueAsString(millIds);
        }
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        toDate = Objects.requireNonNullElse(toDate, fromDate.toLocalDate().atTime(23, 59, 59));
        Map<Long, List<InboundingDTO>> groupedBySaudaId;
        if (isAdmin) {
            groupedBySaudaId = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalse(
                            fromDate, toDate)
                    .stream()
                    .map(this::mapFromInboundDetailsEntity)
                    .toList()
                    .stream()
                    .collect(Collectors.groupingBy(InboundingDTO::getSaudaId));
        } else {
            groupedBySaudaId = inboundDetailsRepo.findByCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
                            fromDate, toDate, millsJson)
                    .stream()
                    .map(this::mapFromInboundDetailsEntity)
                    .toList()
                    .stream()
                    .collect(Collectors.groupingBy(InboundingDTO::getSaudaId));
        }
        return groupedBySaudaId.entrySet().stream()
                .map(entry -> InboundResponseDTO.builder()
                        .inboundingDetails(entry.getValue())
                        .saudaBookDetails(saudaService.mapToSaudaBookEntity(saudaBookRepo.findById(entry.getKey()).orElse(SaudaBook.builder().build()))).build()).toList();
    }

    @Transactional
    public InboundingDTO paymentComplete(PaymentRequest paymentRequest) throws EntityNotFoundException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(paymentRequest.id()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getInboundDetails.EntityNotFoundException.message", null)));
        inboundDetails.setPaymentAmount(paymentRequest.amount());
        inboundDetails.setDeductedPaymentAmount(paymentRequest.deductedAmount());
        inboundDetails.setSaudaStatus(SaudaStatus.PAYMENT_COMPLETED);
        inboundDetails = inboundDetailsRepo.save(inboundDetails);

        SaudaBook saudaBook = saudaBookRepo.findById(inboundDetails.getSaudaId()).orElse(null);
        if (saudaBook != null) {
            saudaBook.setTruckDelivered(saudaBook.getTruckDelivered() + 1);
            saudaBookRepo.save(saudaBook);
        }

        InboundingDTO response = mapFromInboundDetailsEntity(inboundDetails);

        try {
            sendAppNotification(
                    inboundDetails,
                    response
            );
        } catch (Exception e) {
            log.error("INBOUND_PAYMENT_COMPLETE_NOTIFICATION_ERROR", e);
        }
        return response;
    }

    public ClaimInformation getClaimInformation(Long inboundId) throws EntityNotFoundException, JsonProcessingException {
        ClaimInformation claimInformation = new ClaimInformation();
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        InboundDetails inboundDetails;
        if (isAdmin) {
            inboundDetails = inboundDetailsRepo.findById(inboundId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getClaimInformation.EntityNotFoundException.message", null)));

        } else {
            inboundDetails = inboundDetailsRepo.findByIdAndMillIdsWithinAndDeletedFalse(inboundId, millsJson).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("InboundService.getClaimInformation.EntityNotFoundException.message", null)));
        }
        //        if (inboundDetails.getInitialQualityCheckReportId() != null) {
//            claimInformation.setInitialQualityCheckClaim(getQualityCheckClaim(inboundDetails.getInitialQualityCheckReportId()));
//        } else {
        claimInformation.setInitialQualityCheckClaim(new ArrayList<>());
//        }
        if (inboundDetails.getIntermediateQualityCheckReportId() != null) {
            claimInformation.setIntermediateQualityCheckClaim(getQualityCheckClaim(inboundDetails.getIntermediateQualityCheckReportId(), inboundDetails));
        } else
            claimInformation.setIntermediateQualityCheckClaim(new ArrayList<>());
        if (inboundDetails.getInwardWeightId() != null) {
            claimInformation.setWeightShortageClaim(getInwardClaim(inboundDetails.getInwardWeightId(), inboundDetails.getSaudaStatus()));
        } else
            claimInformation.setWeightShortageClaim(new ArrayList<>());
        if (inboundDetails.getUnloadingReportId() != null) {
            claimInformation.setUnloadingReportClaim(getUnloadingClaim(inboundDetails.getUnloadingReportId()));
        } else
            claimInformation.setUnloadingReportClaim(new ArrayList<>());
        if (inboundDetails.getSaudaId() != null) {
            claimInformation.setLateArrivalClaim(getLateArrivalClaim(inboundDetails.getSaudaId()));
        } else
            claimInformation.setLateArrivalClaim(new ArrayList<>());
        return claimInformation;
    }

    @Transactional
    public void updateClaimInformation(ClaimInformation claimInformation, Long inboundId, ResponseStatus requestStatus) {
        AtomicBoolean updated = new AtomicBoolean(false);
        if (claimInformation.getIntermediateQualityCheckClaim() != null) {
            claimInformation.getIntermediateQualityCheckClaim().forEach(record -> {
                QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(record.parentId()).orElse(null);
                if (qcClaim != null) {
                    switch (record.fieldName()) {
                        case "moisture":
                            qcClaim.setMoistureClaimAmount(record.acceptedValue());
                            qcClaim.setMoistureClaimStatus(requestStatus);
                            if (!Objects.requireNonNullElse(qcClaim.getMoistureClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            qcClaim.setMoistureClaimPercentage(record.otherValue());
                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                                inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "hectorLiter":
                            qcClaim.setHectorLiterClaimAmount(record.acceptedValue());
                            qcClaim.setHectorLiterClaimStatus(requestStatus);
                            if (!Objects.requireNonNullElse(qcClaim.getHectorLiterClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            qcClaim.setHectorLiterClaimPercentage(record.otherValue());
                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                                inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "refraction":
                            if (!Objects.requireNonNullElse(qcClaim.getRefractionClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            qcClaim.setRefractionClaimAmount(record.acceptedValue());
                            qcClaim.setRefractionClaimStatus(requestStatus);
                            qcClaim.setRefractionClaimPercentage(record.otherValue());
                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                                inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "gluten":
                            if (!Objects.requireNonNullElse(qcClaim.getGlutenClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            qcClaim.setGlutenClaimAmount(record.acceptedValue());
                            qcClaim.setGlutenClaimStatus(requestStatus);
                            qcClaim.setGlutenClaimPercentage(record.otherValue());
                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                                inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "sedimentationValue":
                            if (!Objects.requireNonNullElse(qcClaim.getSedimentationValueClaimAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            qcClaim.setSedimentationValueClaimAmount(record.acceptedValue());
                            qcClaim.setSedimentationValueClaimStatus(requestStatus);
                            qcClaim.setSedimentationValueClaimPercentage(record.otherValue());
                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                                inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                    }
                    qcClaimRepo.save(qcClaim);
                    if (!requestStatus.equals(ResponseStatus.ACCEPT)) {
                        try {
                            sendQCClaimInformationToPurchaseHead(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
                            sendQCClaimApprovalToUnloadSupervisor(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
                        } catch (Exception e) {
                            log.error("Error occurred while sending notification", e);
                        }
                    } else {
                        if (!updated.get()) {
                            sendQCClaimInformationApproveToPurchaseExecutive(inboundId);
                            sendQCClaimInfoApproveToUnloadSupervisor(inboundId);
                        } else {
                            sendQCClaimInformationUpdatedToPurchaseExecutive(inboundId);
                            sendQCClaimInformationUpdatedUnloadSupervisor(inboundId);
                        }
                    }
                }
            });
        }
        if (claimInformation.getUnloadingReportClaim() != null) {
            claimInformation.getUnloadingReportClaim().forEach(record -> {
                UnloadingReport unloadingReport = unloadingReportRepo.findById(record.parentId()).orElse(null);
                if (unloadingReport != null) {
                    switch (record.fieldName()) {
                        case "dankiDamage":
                            if (!Objects.requireNonNullElse(unloadingReport.getDankiDamageAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setDankiDamageAcceptedAmount(record.acceptedValue());
                            unloadingReport.setDankiDamageStatus(ResponseStatus.ACCEPT);
//                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                            inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "reza":
                            if (!Objects.requireNonNullElse(unloadingReport.getRezaAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setRezaAcceptedAmount(record.acceptedValue());
                            unloadingReport.setRezaStatus(ResponseStatus.ACCEPT);
//                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                            inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "mixedBags":
                            if (!Objects.requireNonNullElse(unloadingReport.getMixedBagsAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setMixedBagsAcceptedAmount(record.acceptedValue());
                            unloadingReport.setMixedBagsStatus(ResponseStatus.ACCEPT);
//                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                            inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "plasticBags":
                            if (!Objects.requireNonNullElse(unloadingReport.getPlasticBagsAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setPlasticBagsAcceptedAmount(record.acceptedValue());
                            unloadingReport.setPlasticBagsStatus(ResponseStatus.ACCEPT);
//                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                            inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                        case "wetBags":
                            if (!Objects.requireNonNullElse(unloadingReport.getWetBagsAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                                updated.set(true);
                            unloadingReport.setWetBagsAcceptedAmount(record.acceptedValue());
                            unloadingReport.setWetBagsStatus(ResponseStatus.ACCEPT);
//                            if (requestStatus.equals(ResponseStatus.ACCEPT))
                            inboundDetailsRepo.claimUpdate(inboundId);
                            break;
                    }
//                    if (!requestStatus.equals(ResponseStatus.ACCEPT)) {
//                        try {
//                            sendDamageClaimInformationToPurchaseHead(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
//                            sendDamageClaimInfoToUnloadSupervisor(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
//                        } catch (JsonProcessingException | AppException | InvalidArgumentException e) {
//                            log.error("Error occurred while sending notification", e);
//                        }
//                    } else {
//                    if (!updated.get()) {
                    sendDamageClaimInformationApproveToPurchaseExecutive(inboundId);
                    sendDamageClaimInfoApproveUnloadSupervisor(inboundId);
//                    } else {
//                        sendDamageClaimInformationUpdatedToPurchaseExecutive(inboundId);
//                        sendDamageClaimInformationUpdatedUnloadSupervisor(inboundId);
//                    }
//                    }
                    unloadingReportRepo.save(unloadingReport);
                }
            });
        }
        if (claimInformation.getWeightShortageClaim() != null) {
            claimInformation.getWeightShortageClaim().forEach(record -> {
                InwardWeight inwardWeight = inwardWeightRepo.findById(record.parentId()).orElse(null);
                if (inwardWeight != null) {
                    if (!Objects.requireNonNullElse(inwardWeight.getAcceptedAmount(), BigDecimal.ZERO).equals(record.acceptedValue()))
                        updated.set(true);
                    inwardWeight.setAcceptedAmount(Objects.requireNonNullElse(record.acceptedValue(), BigDecimal.ZERO));
                    inwardWeight.setClaimStatus(ResponseStatus.ACCEPT);
                    inwardWeightRepo.save(inwardWeight);
                    inwardWeight.setDriverClaimAmount(Objects.requireNonNullElse(record.otherValue(), BigDecimal.ZERO));
//                    if (requestStatus.equals(ResponseStatus.ACCEPT)) {
                    inboundDetailsRepo.claimUpdate(inboundId);
//                    if (!updated.get()) {
                    sendShortageClaimInformationApproveToPurchaseExecutive(inboundId);
                    sendShortageClaimInfoApproveToUnloadSupervisor(inboundId);
//                    } else {
//                        sendShortageClaimInformationUpdatedToPurchaseExecutive(inboundId);
//                        sendShortageClaimInformationUpdatedUnloadSupervisor(inboundId);
//                    }
//                    } else {
//                        try {
//                            sendShortageClaimInformationToPurchaseHead(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
//                            sendShortageClaimInformationToUnloadSupervisor(userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), inboundId);
//                        } catch (JsonProcessingException | AppException | InvalidArgumentException e) {
//                            log.error("Error occurred while sending notification", e);
//                        }
//                    }
                }
            });
        }
        if (claimInformation.getLateArrivalClaim() != null) {
            claimInformation.getLateArrivalClaim().forEach(record -> {
                SaudaBook saudaBook = saudaBookRepo.findById(record.parentId()).orElse(null);
                if (saudaBook != null) {
                    saudaBook.setLateArrivalAmount(record.acceptedValue());
                    saudaBook.setClaimStatus(requestStatus);
                    saudaBookRepo.save(saudaBook);
                }
            });
        }
    }

    @Async
    protected void sendAppNotification(
            InboundDetails inboundDetails,
            InboundingDTO response
    ) throws JsonProcessingException {
        firebaseService.sendNotification(
                "Truck has left the mill",
                String.format("Unloading of %s from %s in %s has been completed.", StringUtils.hasLength(response.getShipment().getTruckNumber()) ? response.getShipment().getTruckNumber() : "--",
                        StringUtils.hasLength(response.getShipment().getSupplier().strip()) ?
                                response.getShipment().getSupplier() :
                                Objects.nonNull(response.getShipment().getBrokerId()) ?
                                        Objects.requireNonNullElse(brokerRepo.findById(response.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                        Objects.nonNull(response.getShipment().getPartyId()) ?
                                                Objects.requireNonNullElse(partyRepo.findById(response.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--",
                        Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "--" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName(), "--")
                ),
                "inwardReport",
                Roles.PURCHASE_HEAD,
                Map.of(
                        "arguments", objectMapper.writeValueAsString(Map.of(
                                "inboundId", inboundDetails.getId(),
                                "truckImage", response.getShipment().getTruckImage(),
                                "truckNo", Objects.requireNonNullElse(response.getShipment().getTruckNumber(), ""),
                                "saudaId", StringUtils.hasLength(response.getSauda().getSaudaId()) ? response.getSauda().getSaudaId() : "--",
                                "saudaPrice", Objects.requireNonNullElse(response.getSauda().getPrice(), BigDecimal.ZERO)
                        ))
                )
        );
        firebaseService.sendNotification(
                "Truck has left the mill",
                String.format("Unloading of %s from %s in %s has been completed.", StringUtils.hasLength(response.getShipment().getTruckNumber()) ? response.getShipment().getTruckNumber() : "--",
                        StringUtils.hasLength(response.getShipment().getSupplier().strip()) ?
                                response.getShipment().getSupplier() :
                                Objects.nonNull(response.getShipment().getBrokerId()) ?
                                        Objects.requireNonNullElse(brokerRepo.findById(response.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                        Objects.nonNull(response.getShipment().getPartyId()) ?
                                                Objects.requireNonNullElse(partyRepo.findById(response.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--",
                        Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "--" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName(), "--")
                ),
                "inwardReport",
                Roles.PURCHASE_EXECUTIVE,
                Map.of(
                        "arguments", objectMapper.writeValueAsString(Map.of(
                                "inboundId", inboundDetails.getId(),
                                "truckImage", response.getShipment().getTruckImage(),
                                "truckNo", Objects.requireNonNullElse(response.getShipment().getTruckNumber(), ""),
                                "saudaId", StringUtils.hasLength(response.getSauda().getSaudaId()) ? response.getSauda().getSaudaId() : "--",
                                "saudaPrice", Objects.requireNonNullElse(response.getSauda().getPrice(), BigDecimal.ZERO)
                        ))
                )
        );
    }

    // FireBase method
    @Async
    protected void sendQCClaimInformationToPurchaseHead(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification(
                    "QC Claim approval required",
                    String.format("%s has raised QC claims for %s from %s in %s",
                            executiveName, inbounding.getShipment().getTruckNumber(),
                            StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                    inbounding.getShipment().getSupplier() :
                                    Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--",
                            Objects.requireNonNullElse(
                                    userRepo.findById(inbounding.getShipment().getCreatedBy())
                                            .map(userService::mapFromUserEntity)
                                            .map(e -> e.getMill().isEmpty() ? "" : e.getMill().get(0).getMillName())
                                            .orElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName()),
                                    ""
                            )
                    ),
                    "claimApproval",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "inboundId", inboundId,
                                    "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                    "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                    "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                    "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                    "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                    "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                            ))
                    )
            );
    }

    @Async
    protected void sendQCClaimApprovalToUnloadSupervisor(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification(
                    "QC claims raised",
                    String.format("%s  has raised QC claims for %s from %s",
                            executiveName, inbounding.getShipment().getTruckNumber(),
                            StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                    inbounding.getShipment().getSupplier() :
                                    Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                    ),
                    "inwardReport",
                    Roles.UNLOAD_SUPERVISOR,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "inboundId", inboundId,
                                    "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                    "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                    "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                    "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO)
                            ))
                    )
            );
    }

    @Async
    protected void sendShortageClaimInformationToPurchaseHead(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification(
                    "Shortage Claim approval required",
                    String.format("%s has raised shortage claims for %s from %s in %s",
                            executiveName, inbounding.getShipment().getTruckNumber(),
                            StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                    inbounding.getShipment().getSupplier() :
                                    Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--",
                            Objects.requireNonNullElse(
                                    userRepo.findById(inbounding.getShipment().getCreatedBy())
                                            .map(userService::mapFromUserEntity)
                                            .map(e -> e.getMill().isEmpty() ? "" : e.getMill().get(0).getMillName())
                                            .orElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName()),
                                    ""
                            )
                    ),
                    "claimApproval",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "inboundId", inboundId,
                                    "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                    "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                    "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                    "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                    "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                    "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                            ))
                    )
            );
    }

    @Async
    protected void sendShortageClaimInformationToUnloadSupervisor(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification(
                    "Shortage claims raised",
                    String.format("%s has raised shortage claims for %s from %s",
                            executiveName, inbounding.getShipment().getTruckNumber(),
                            StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                    inbounding.getShipment().getSupplier() :
                                    Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                    ),
                    "inwardReport",
                    Roles.UNLOAD_SUPERVISOR,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "inboundId", inboundId,
                                    "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                    "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                    "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                    "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO)
                            ))
                    )
            );
    }

    @Async
    protected void sendDamageClaimInformationToPurchaseHead(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification(
                    "Damage Claim approval required",
                    String.format("%s has raised damage claims for %s from %s in %s",
                            executiveName, inbounding.getShipment().getTruckNumber(),
                            StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                    inbounding.getShipment().getSupplier() :
                                    Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--",
                            Objects.requireNonNullElse(
                                    userRepo.findById(inbounding.getShipment().getCreatedBy())
                                            .map(userService::mapFromUserEntity)
                                            .map(e -> e.getMill().isEmpty() ? "" : e.getMill().get(0).getMillName())
                                            .orElse(userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName()),
                                    ""
                            )
                    ),
                    "claimApproval",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "inboundId", inboundId,
                                    "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                    "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                    "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                    "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                    "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                    "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                            ))
                    )
            );
    }

    @Async
    protected void sendDamageClaimInfoToUnloadSupervisor(String executiveName, Long inboundId) throws JsonProcessingException {
        InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
        InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
        if (Objects.nonNull(inbounding))
            firebaseService.sendNotification(
                    "Damage claims raised",
                    String.format("%s has raised damage claims for %s from %s",
                            executiveName, inbounding.getShipment().getTruckNumber(),
                            StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                    inbounding.getShipment().getSupplier() :
                                    Objects.nonNull(inbounding.getBroker()) ?
                                            Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                            Objects.nonNull(inbounding.getParty()) ?
                                                    Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                    ),
                    "inwardReport",
                    Roles.UNLOAD_SUPERVISOR,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "inboundId", inboundId,
                                    "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                    "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                    "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                    "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO)
                            ))
                    )
            );
    }

    @Async
    protected void sendQCClaimInformationApproveToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "QC Claims approved",
                        String.format("QC Claims for %s from %s has been approved",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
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
                firebaseService.sendNotification(
                        "QC Claims approved",
                        String.format("QC Claims for %s from %s has been approved",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckImage", inbounding.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)
                                ))
                        )
                );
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
                firebaseService.sendNotification(
                        "Shortage Claims approved",
                        String.format("Shortage Claims for %s from %s has been approved",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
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
                firebaseService.sendNotification(
                        "Shortage Claims approved",
                        String.format("Shortage Claims for %s from %s has been approved",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckImage", inbounding.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendDamageClaimInformationApproveToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "Damage Claims approved",
                        String.format("Damage Claims for %s from %s has been approved",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendDamageClaimInfoApproveUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "Damage Claims approved",
                        String.format("Damage Claims for %s from %s has been approved",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckImage", inbounding.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendQCClaimInformationUpdatedToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "QC Claims updated",
                        String.format("QC Claims for %s from %s has been updated",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendQCClaimInformationUpdatedUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "QC Claims updated",
                        String.format("QC Claims for %s from %s has been updated",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckImage", inbounding.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendShortageClaimInformationUpdatedToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "Shortage Claims updated",
                        String.format("Shortage Claims for %s from %s has been updated",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendShortageClaimInformationUpdatedUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "Shortage Claims updated",
                        String.format("Shortage Claims for %s from %s has been updated",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckImage", inbounding.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendDamageClaimInformationUpdatedToPurchaseExecutive(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "Damage Claims updated",
                        String.format("Damage Claims for %s from %s has been updated",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO),
                                        "netWeight", Objects.requireNonNullElse(inbounding.getInwardWeight().getNetWeight(), BigDecimal.ZERO),
                                        "brokerOrPartyPic", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getProfileImage(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getProfileImage(), "") : "",
                                        "brokerOrPartyName", Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "") : ""
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    @Async
    protected void sendDamageClaimInformationUpdatedUnloadSupervisor(Long inboundId) {
        try {
            InboundDetails inboundDetails = inboundDetailsRepo.findById(inboundId).orElse(null);
            InboundingDTO inbounding = mapFromInboundDetailsEntity(inboundDetails);
            if (Objects.nonNull(inbounding))
                firebaseService.sendNotification(
                        "Damage Claims updated",
                        String.format("Damage Claims for %s from %s has been updated",
                                inbounding.getShipment().getTruckNumber(),
                                StringUtils.hasLength(inbounding.getShipment().getSupplier().strip()) ?
                                        inbounding.getShipment().getSupplier() :
                                        Objects.nonNull(inbounding.getBroker()) ?
                                                Objects.requireNonNullElse(inbounding.getBroker().getName(), "--") :
                                                Objects.nonNull(inbounding.getParty()) ?
                                                        Objects.requireNonNullElse(inbounding.getParty().getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundId,
                                        "truckImage", inbounding.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inbounding.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inbounding.getSauda().getSaudaId()) ? inbounding.getSauda().getSaudaId() : "--",
                                        "saudaPrice", Objects.requireNonNullElse(inbounding.getSauda().getPrice(), BigDecimal.ZERO)
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error occurred while sending notification", e);
        }
    }

    // Helper methods
    private List<DynamicRecord> getQualityCheckClaim(Long qualityCheckReportId, InboundDetails inboundDetails) {
        List<DynamicRecord> records = new ArrayList<>();
        QualityCheckReport qualityCheckReport = qualityCheckReportRepo.findById(qualityCheckReportId).orElse(null);
        QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(qualityCheckReportId).orElse(null);
        Optional<InwardWeight> inwardWeight = inwardWeightRepo.findById(inboundDetails.getInwardWeightId());
        boolean isTrigger = inwardWeight.map(e -> e.getNetWeight() != null).orElse(false);
        if (qualityCheckReport != null && qcClaim != null) {
            if (qcClaim.isMoistureClaim())
                records.add(new DynamicRecord("moisture",
                        qualityCheckReport.getMoisture(),
                        qualityCheckReportId,
                        FormSuffix.PERCENTAGE.getValue(),
                        qcClaim.getMoistureClaimAmount(),
                        Objects.requireNonNullElse(qcClaim.getMoistureClaimPercentage(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(qcClaim.getMoistureClaimStatus(), ResponseStatus.PENDING),
                        isTrigger
                ));

            if (qcClaim.isHectorLiterClaim())
                records.add(new DynamicRecord("hectorLiter",
                        qualityCheckReport.getHectorLiter(),
                        qualityCheckReportId,
                        FormSuffix.NONE.getValue(),
                        qcClaim.getHectorLiterClaimAmount(),
                        Objects.requireNonNullElse(qcClaim.getHectorLiterClaimPercentage(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(qcClaim.getHectorLiterClaimStatus(), ResponseStatus.PENDING),
                        isTrigger
                ));

            if (qcClaim.isRefractionClaim())
                records.add(new DynamicRecord("refraction",
                        qualityCheckReport.getRefraction(),
                        qualityCheckReportId,
                        FormSuffix.PERCENTAGE.getValue(),
                        qcClaim.getRefractionClaimAmount(),
                        Objects.requireNonNullElse(qcClaim.getRefractionClaimPercentage(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(qcClaim.getRefractionClaimStatus(), ResponseStatus.PENDING),
                        isTrigger
                ));

            if (qcClaim.isGlutenClaim())
                records.add(new DynamicRecord("gluten",
                        qualityCheckReport.getGluten(),
                        qualityCheckReportId,
                        FormSuffix.PERCENTAGE.getValue(),
                        qcClaim.getGlutenClaimAmount(),
                        Objects.requireNonNullElse(qcClaim.getGlutenClaimPercentage(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(qcClaim.getGlutenClaimStatus(), ResponseStatus.PENDING),
                        isTrigger
                ));
            if (qcClaim.isSedimentationValueClaim())
                records.add(new DynamicRecord("sedimentationValue",
                        qualityCheckReport.getSedimentationValue(),
                        qualityCheckReportId,
                        FormSuffix.LIQUID_MILLILITER.getValue(),
                        qcClaim.getSedimentationValueClaimAmount(),
                        Objects.requireNonNullElse(qcClaim.getSedimentationValueClaimPercentage(), BigDecimal.ZERO),
                        Objects.requireNonNullElse(qcClaim.getSedimentationValueClaimStatus(), ResponseStatus.PENDING),
                        isTrigger
                ));
        }
        return records;
    }

    private List<DynamicRecord> getInwardClaim(Long inwardId, SaudaStatus saudaStatus) {
        List<DynamicRecord> records = new ArrayList<>();
        InwardWeight inwardWeight = inwardWeightRepo.findById(inwardId).orElse(null);

        if (inwardWeight != null && inwardWeight.isClaimTrigger()) {
            records.add(new DynamicRecord("netWeight",
                    inwardWeight.getNetWeight(),
                    inwardId,
                    FormSuffix.QUANTITY_KILOGRAM.getValue(),
                    inwardWeight.getAcceptedAmount(),
                    Objects.requireNonNullElse(inwardWeight.getDriverClaimAmount(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(inwardWeight.getClaimStatus(), ResponseStatus.PENDING),
//                    saudaStatus.equals(SaudaStatus.PAYMENT_COMPLETED) || saudaStatus.equals(SaudaStatus.UNLOADING_COMPLETE) || saudaStatus.equals(SaudaStatus.CLOSED)
                    true
            ));
        }

        return records;
    }

    private List<DynamicRecord> getUnloadingClaim(Long unloadingId) {
        List<DynamicRecord> records = new ArrayList<>();
        UnloadingReport unloadingReport = unloadingReportRepo.findById(unloadingId).orElse(null);

        if (unloadingReport != null) {
            if (unloadingReport.getDankiDamage() != null && unloadingReport.getDankiDamage() > 0)
                records.add(new DynamicRecord("dankiDamage",
                        unloadingReport.getDankiDamage(),
                        unloadingId,
                        FormSuffix.QUANTITY_BAG.getValue(),
                        unloadingReport.getDankiDamageAcceptedAmount(),
                        BigDecimal.ZERO,
                        Objects.requireNonNullElse(unloadingReport.getDankiDamageStatus(), ResponseStatus.PENDING),
                        true
                ));

            if (unloadingReport.getReza() != null && unloadingReport.getReza() > 0)
                records.add(new DynamicRecord("reza",
                        unloadingReport.getReza(),
                        unloadingId,
                        FormSuffix.QUANTITY_BAG.getValue(),
                        unloadingReport.getRezaAcceptedAmount(),
                        BigDecimal.ZERO,
                        Objects.requireNonNullElse(unloadingReport.getRezaStatus(), ResponseStatus.PENDING),
                        true
                ));

            if (unloadingReport.getMixedBags() != null && unloadingReport.getMixedBags() > 0)
                records.add(new DynamicRecord("mixedBags",
                        unloadingReport.getMixedBags(),
                        unloadingId,
                        FormSuffix.QUANTITY_BAG.getValue(),
                        unloadingReport.getMixedBagsAcceptedAmount(),
                        BigDecimal.ZERO,
                        Objects.requireNonNullElse(unloadingReport.getMixedBagsStatus(), ResponseStatus.PENDING),
                        true
                ));

            if (unloadingReport.getWetBags() != null && unloadingReport.getWetBags() > 0)
                records.add(new DynamicRecord("wetBags",
                        unloadingReport.getWetBags(),
                        unloadingId,
                        FormSuffix.QUANTITY_BAG.getValue(),
                        unloadingReport.getWetBagsAcceptedAmount(),
                        BigDecimal.ZERO,
                        Objects.requireNonNullElse(unloadingReport.getWetBagsStatus(), ResponseStatus.PENDING),
                        true
                ));

            if (unloadingReport.getPlasticBags() != null && unloadingReport.getPlasticBags() > 0)
                records.add(new DynamicRecord("plasticBags",
                        unloadingReport.getPlasticBags(),
                        unloadingId,
                        FormSuffix.QUANTITY_BAG.getValue(),
                        unloadingReport.getPlasticBagsAcceptedAmount(),
                        BigDecimal.ZERO,
                        Objects.requireNonNullElse(unloadingReport.getPlasticBagsStatus(), ResponseStatus.PENDING),
                        true
                ));
        }

        return records;
    }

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
            records.add(new DynamicRecord("lateArrival",
                    daysLate,
                    saudaId,
                    "days",
                    saudaBook.getLateArrivalAmount(),
                    BigDecimal.ZERO,
                    Objects.requireNonNullElse(saudaBook.getClaimStatus(), ResponseStatus.PENDING),
                    true
            ));
        }

        return records;
    }

    @SneakyThrows
    private List<Claims> claimsInformationForTally(InboundingDTO inboundingDTO) {
        List<Claims> claims = new ArrayList<>();
        ClaimInformation claimInformation = getClaimInformation(inboundingDTO.getId());
        claimInformation.getWeightShortageClaim().forEach(claim -> {
            claims.add(Claims.builder()
                    .claimType(getName(claim.fieldName()))
                    .claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .build());
        });
        claimInformation.getIntermediateQualityCheckClaim().forEach(claim -> {
            claims.add(Claims.builder()
                    .claimType(getName(claim.fieldName()))
                    .claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .build());
        });
        claimInformation.getUnloadingReportClaim().forEach(claim -> {
            claims.add(Claims.builder()
                    .claimType(getName(claim.fieldName()))
                    .claimAmount(Objects.requireNonNullElse(claim.acceptedValue(), BigDecimal.ZERO).doubleValue())
                    .build());
        });
        if (Objects.nonNull(inboundingDTO.getShipment().getFreightAmount()))
            claims.add(Claims.builder()
                    .claimType("Freight Change")
                    .claimAmount(Objects.requireNonNullElse(inboundingDTO.getShipment().getFreightAmount(), BigDecimal.ZERO).doubleValue())
                    .build());
        return claims.stream().filter(e -> e.getClaimAmount() > 0).collect(Collectors.toList());
//        return claims;
    }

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
}
