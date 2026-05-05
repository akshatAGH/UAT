/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward.qc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.inward.InboundingDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.InwardWeightDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.ShipmentDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckMarginValuesDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.record.DeclareFieldValue;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.ElementTemplateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.UserAnswerDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.helper.QCClaimDynamicInformation;
import com.upheadmanagment.millmitra.entity.helper.QCDynamicField;
import com.upheadmanagment.millmitra.entity.inventory.Godown;
import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.inward.qc.QCClaim;
import com.upheadmanagment.millmitra.entity.inward.qc.QualityCheckMarginValues;
import com.upheadmanagment.millmitra.entity.inward.qc.QualityCheckReport;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.dynamic_form.Questions;
import com.upheadmanagment.millmitra.entity.settings.purchase.QualityCardView;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.purchase.QualityCheckType;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.enums.purchase.form.ElementType;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.inventory.GodownRepo;
import com.upheadmanagment.millmitra.repository.inward.*;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.repository.setting.QuestionsRepo;
import com.upheadmanagment.millmitra.repository.setting.purchase.QualityCardViewRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class QualityCheckService extends BaseService {
    private List<String> DEFAULT_CLAIM_FIELDS = List.of("moisture", "hectorLiter", "refraction", "gluten", "sedimentationValue");
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private FormDataService formDataService;
    @Autowired
    private QualityCheckMarginValuesRepo qualityCheckMarginValuesRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private QCClaimRepo qcClaimRepo;
    @Autowired
    private QuestionsRepo questionsRepo;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private GodownRepo godownRepo;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private FeatureSource featureSource;
    @Autowired
    private QualityCardViewRepo qualityCardViewRepo;

    /**
     * calculateTimeInterval - Calculates the time interval between two dates.
     * <p>
     * Logic:
     * This method calculates the duration between two LocalDateTime objects and formats it into a readable string.
     *
     * @param startDateTime The start date and time.
     * @param endDateTime   The end date and time.
     * @return A formatted string representing the time interval.
     */
    public static String calculateTimeInterval(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        if (startDateTime == null || endDateTime == null) {
            return "00:00 mins";
        }

        Duration duration = Duration.between(startDateTime, endDateTime);

        long days = duration.toDays();
        long hours = duration.toHours() % 24; // hours after days are removed
        long minutes = duration.toMinutes() % 60; // minutes after hours are removed
        long seconds = duration.getSeconds() % 60; // seconds after minutes are removed

        // Format based on duration
        if (days > 0) {
            return String.format("%d days %02d:%02d mins", days, hours, minutes);
        } else if (hours > 0) {
            return String.format("%02d:%02d:%02d hours", hours, minutes, seconds);
        } else if (minutes > 0) {
            return String.format("%02d:%02d mins", minutes, seconds);
        } else {
            return String.format("%d sec", seconds);
        }
    }

    /**
     * getShipmentList - Retrieves a list of shipments for a specific date.
     * <p>
     * Logic:
     * This method fetches inbound details based on sauda statuses and maps them into a structured format.
     * Applies multi-tenancy filtering by user's assigned mills (ADMIN sees all mills).
     *
     * @param requestDate The date for which shipments are to be retrieved.
     * @return A list of shipments with their statuses and related details.
     */
    public List<Map<String, Serializable>> getShipmentList(LocalDateTime requestDate) {
        LocalDate dateOnly = requestDate.toLocalDate();
        List<String> saudaStatuses = List.of(
                SaudaStatus.QC_NOT_STARTED.name(),
                SaudaStatus.QC_STARTED.name(),
                SaudaStatus.QC_INITIAL_COMPLETE.name(),
                SaudaStatus.QC_INTERMEDIATE_COMPLETE.name(),
                SaudaStatus.QC_FINAL_COMPLETE.name(),
                SaudaStatus.PAYMENT_COMPLETED.name(),
                SaudaStatus.UNLOADING_COMPLETE.name());

        return inboundDetailsRepo.findAllBySaudaStatusesAndCreatedAtBetween(saudaStatuses, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(
                entity -> {
                    Godown godown = entity.getGodownId() != null
                            ? godownRepo.findById(entity.getGodownId()).orElse(null)
                            : null;
                    return Map.of(
                            "inboundId", entity.getId(),
                            "godownId", godown != null ? godown.getId() : -1,
                            "godownName", godown != null ? godown.getName() : "--",
                            "Shipment",
                            modelMapper.map(
                                    entity.getShipmentId() != null
                                            ? shipmentRepo.findById(entity.getShipmentId()).orElse(Shipment.builder().build())
                                            : Shipment.builder().build(),
                                    ShipmentDTO.class
                            ),
                            "Status",
                            entity.getSaudaStatus().name(),
                            "initialQualityCheckReportId", entity.getInitialQualityCheckReportId() == null ? -1 : entity.getInitialQualityCheckReportId(),
                            "intermediateQualityCheckReportId", entity.getIntermediateQualityCheckReportId() != null ? entity.getIntermediateQualityCheckReportId() : -1,
                            "finalQualityCheckReportId", entity.getFinalQualityCheckReportId() != null ? entity.getFinalQualityCheckReportId() : -1
                    );
                }
        ).toList();
    }

    /**
     * getQCResult - Retrieves the quality check result for a given report ID.
     * <p>
     * Logic:
     * This method fetches a quality check report by its ID and maps the result along with the time interval.
     *
     * @param id The ID of the quality check report.
     * @return A map containing the time interval and the quality check result.
     * @throws EntityNotFoundException If the quality check report is not found.
     */
    public Map<String, Object> getQCResult(Long id) throws EntityNotFoundException {
        QualityCheckReport qualityCheckReport = qualityCheckReportRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("QualityCheckService.report.notFound", null)));
        return Map.of(
                "timeInterval", calculateTimeInterval(qualityCheckReport.getStateAt(), qualityCheckReport.getCreatedAt()),
                "result", formDataService.collectQCAnswer(qualityCheckReport.getElementId(), qualityCheckReport.getId())
        );
    }

    /**
     * saveQualityReportAnswer - Saves the quality check report and user answers.
     * <p>
     * Logic:
     * This method saves the quality check report, processes user answers, and updates related entities.
     * The claim-triggering strategy is controlled by the {@code mill_mitra.qc.use-final-qc} flag:
     * <ul>
     *   <li><b>true  (3-QC mode)</b>: Initial → Intermediate → Final QC.
     *       Claim is triggered ONLY after the Final QC is submitted, using the AVERAGE of all 3 QC values.</li>
     *   <li><b>false (2-QC mode)</b>: Initial → Intermediate (Intermediate acts as Final QC).
     *       Claim is triggered at Intermediate QC using the Intermediate QC values directly.</li>
     * </ul>
     *
     * @param qcFieldValuesDTO The DTO containing quality check field values and user answers.
     * @return The updated element template with answers.
     * @throws EntityNotFoundException  If related entities are not found.
     * @throws AppException             If an application-specific error occurs.
     * @throws InvalidArgumentException If invalid arguments are provided.
     */
    //    If isUpperLimit is true, the parameter should not exceed the mergingValue.
//    If isUpperLimit is false, the parameter should not fall below the mergingValue.
    @Transactional
    public ElementTemplateDTO saveQualityReportAnswer(QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        if (isQcEditRequest(qcFieldValuesDTO)) {
            return editExistingQualityReport(qcFieldValuesDTO);
        }
        if (featureSource.isEnabled("feature.qc.use_final_qc")) {
            return saveQualityReportAnswerWithFinalQC(qcFieldValuesDTO);
        } else {
            return saveQualityReportAnswerIntermediateAsFinal(qcFieldValuesDTO);
        }
    }

    private boolean isQcEditRequest(QCFieldValuesDTO qcFieldValuesDTO) {
        return qcFieldValuesDTO != null
                && qcFieldValuesDTO.getQualityCheckReport() != null
                && qcFieldValuesDTO.getQualityCheckReport().getId() != null;
    }

    private ElementTemplateDTO editExistingQualityReport(QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, InvalidArgumentException {
        Long reportId = qcFieldValuesDTO.getQualityCheckReport().getId();
        validateQcEditAllowed(reportId);

        QualityCheckReport existingReport = qualityCheckReportRepo.findById(reportId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("QualityCheckService.report.notFound", null)));

        List<UserAnswerDTO> userAnswer = formDataService.replaceUserAnswerForQC(
                qcFieldValuesDTO.getUserAnswers(),
                existingReport.getId(),
                existingReport.getElementId()
        );

        // Load all QualityCardView keys once; used both to gate default-field claims
        // and to derive the non-default dynamic field set.
        Set<String> allViewKeys = qualityCardViewRepo.findAllByDeletedFalse().stream()
                .map(QualityCardView::getViewElement)
                .filter(key -> key != null && !key.trim().isEmpty())
                .collect(Collectors.toSet());
        Set<String> viewKeys = allViewKeys.stream()
                .filter(key -> !DEFAULT_CLAIM_FIELDS.contains(key))
                .collect(Collectors.toSet());

        DeclareFieldValue moisture = getClaimFieldValue("moisture", userAnswer);
        DeclareFieldValue hectorLiter = getClaimFieldValue("hectorLiter", userAnswer);
        DeclareFieldValue refraction = getClaimFieldValue("refraction", userAnswer);
        DeclareFieldValue gluten = getClaimFieldValue("gluten", userAnswer);
        String glutenType = (String) getClaimFieldValueInObject("glutenType", userAnswer, String.class);
        DeclareFieldValue sedimentationValue = getClaimFieldValue("sedimentationValue", userAnswer);

        // Gate each default-field claim on its presence in QualityCardView.
        boolean isMoistureClaim = allViewKeys.contains("moisture") && isExceedingLimit("moisture", moisture.value());
        boolean isHectorLiterClaim = allViewKeys.contains("hectorLiter") && isExceedingLimit("hectorLiter", hectorLiter.value());
        boolean isRefractionClaim = allViewKeys.contains("refraction") && isExceedingLimit("refraction", refraction.value());
        boolean isGlutenClaim = allViewKeys.contains("gluten") && isExceedingLimit("gluten", gluten.value());
        boolean isSedimentationClaim = allViewKeys.contains("sedimentationValue") && isExceedingLimit("sedimentationValue", sedimentationValue.value());

        Map<String, QCDynamicField> qcDynamicFields =
                viewKeys.stream()
                        .filter(key -> key != null && !key.trim().isEmpty())
                        .map(key -> {
                            DeclareFieldValue fieldValue = getClaimFieldValue(key, userAnswer);
                            return Map.entry(key, QCDynamicField.builder().suffix(fieldValue.suffix()).value(fieldValue.value()).build());
                        })
                        .filter(entry -> entry.getValue() != null)
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        existingReport.setMoisture(moisture.value());
        existingReport.setMoistureSuffix(moisture.suffix());
        existingReport.setHectorLiter(hectorLiter.value());
        existingReport.setHectorLiterSuffix(hectorLiter.suffix());
        existingReport.setRefraction(refraction.value());
        existingReport.setRefractionSuffix(refraction.suffix());
        existingReport.setGluten(gluten.value());
        existingReport.setGlutenSuffix(gluten.suffix());
        existingReport.setGlutenType(glutenType);
        existingReport.setSedimentationValue(sedimentationValue.value());
        existingReport.setSedimentationValueSuffix(sedimentationValue.suffix());
        existingReport.setClaim(isMoistureClaim || isHectorLiterClaim || isRefractionClaim || isGlutenClaim || isSedimentationClaim);
        existingReport.setQcDynamicFields(qcDynamicFields);
        qualityCheckReportRepo.save(existingReport);

        // Build from QualityCardView non-default keys only.
        Map<String, QCClaimDynamicInformation> updatedDynamicClaimFields = buildDynamicClaimFields(userAnswer, viewKeys);

        qcClaimRepo.findByQualityCheckReportId(existingReport.getId()).ifPresent(qcClaim -> {
            qcClaim.setMoistureClaim(isMoistureClaim);
            qcClaim.setHectorLiterClaim(isHectorLiterClaim);
            qcClaim.setRefractionClaim(isRefractionClaim);
            qcClaim.setGlutenClaim(isGlutenClaim);
            qcClaim.setSedimentationValueClaim(isSedimentationClaim);
            // Preserve existing claimAmount/claimPercentage/claimStatus for each key; only refresh the claim flag
            if (qcClaim.getQcDynamicFields() != null) {
                qcClaim.getQcDynamicFields().forEach((key, existing) -> {
                    QCClaimDynamicInformation refreshed = updatedDynamicClaimFields.getOrDefault(key,
                            QCClaimDynamicInformation.builder().claim(false).build());
                    refreshed.setClaimAmount(existing.getClaimAmount());
                    refreshed.setClaimPercentage(existing.getClaimPercentage());
                    refreshed.setClaimStatus(existing.getClaimStatus());
                    updatedDynamicClaimFields.put(key, refreshed);
                });
            }
            qcClaim.setQcDynamicFields(updatedDynamicClaimFields);
            qcClaimRepo.save(qcClaim);
        });

        return formDataService.collectFormWithAnswer(existingReport.getElementId(), existingReport.getId());
    }

    private void validateQcEditAllowed(Long reportId) throws InvalidArgumentException {
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        if (!isAdmin) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.allowed.message", null));
        }

        QCClaim qcClaim = qcClaimRepo.findByQualityCheckReportId(reportId).orElse(null);
        if (qcClaim != null && hasClaimAmountEntered(qcClaim)) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.allowed.message", null));
        }
    }

    private boolean hasClaimAmountEntered(QCClaim qcClaim) {
        boolean staticHasClaim = qcClaim.getMoistureClaimAmount() != null
                || qcClaim.getHectorLiterClaimAmount() != null
                || qcClaim.getRefractionClaimAmount() != null
                || qcClaim.getGlutenClaimAmount() != null
                || qcClaim.getSedimentationValueClaimAmount() != null;
        if (staticHasClaim) return true;
        Map<String, QCClaimDynamicInformation> dynamicFields = qcClaim.getQcDynamicFields();
        if (dynamicFields == null || dynamicFields.isEmpty()) return false;
        return dynamicFields.values().stream().anyMatch(info -> info.getClaimAmount() != null);
    }

    /**
     * saveQualityReportAnswerWithFinalQC - 3-QC mode claim logic.
     * <p>
     * Supports three QC stages: Initial → Intermediate → Final.
     * Claim is ONLY triggered at Final QC, using the average of all 3 QC report values
     * (both static default fields and dynamic fields are averaged).
     * QCClaim is saved at every stage: Initial/Intermediate with current-stage values;
     * Final with averaged claim flags so the edit flow can always find a QCClaim by reportId.
     */
    private ElementTemplateDTO saveQualityReportAnswerWithFinalQC(QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        QualityCheckReport qualityCheckReport = qualityCheckReportRepo.save(modelMapper.map(qcFieldValuesDTO.getQualityCheckReport(), QualityCheckReport.class));
        List<UserAnswerDTO> userAnswer = formDataService.saveUserAnswerForQC(qcFieldValuesDTO.getUserAnswers(), qualityCheckReport.getId(), qualityCheckReport.getElementId());

        // Load all QualityCardView keys once; used both to gate default-field claims
        // and to derive the non-default dynamic field set.
        Set<String> allViewKeys = qualityCardViewRepo.findAllByDeletedFalse().stream()
                .map(QualityCardView::getViewElement)
                .filter(key -> key != null && !key.trim().isEmpty())
                .collect(Collectors.toSet());
        Set<String> viewKeys = allViewKeys.stream()
                .filter(key -> !DEFAULT_CLAIM_FIELDS.contains(key))
                .collect(Collectors.toSet());

        DeclareFieldValue moisture = getClaimFieldValue("moisture", userAnswer);
        DeclareFieldValue hectorLiter = getClaimFieldValue("hectorLiter", userAnswer);
        DeclareFieldValue refraction = getClaimFieldValue("refraction", userAnswer);
        DeclareFieldValue gluten = getClaimFieldValue("gluten", userAnswer);
        String glutenType = (String) getClaimFieldValueInObject("glutenType", userAnswer, String.class);
        DeclareFieldValue sedimentationValue = getClaimFieldValue("sedimentationValue", userAnswer);

        // Gate each default-field claim on its presence in QualityCardView.
        boolean isMoistureClaim = allViewKeys.contains("moisture") && isExceedingLimit("moisture", moisture.value());
        boolean isHectorLiterClaim = allViewKeys.contains("hectorLiter") && isExceedingLimit("hectorLiter", hectorLiter.value());
        boolean isRefractionClaim = allViewKeys.contains("refraction") && isExceedingLimit("refraction", refraction.value());
        boolean isGluten = allViewKeys.contains("gluten") && isExceedingLimit("gluten", gluten.value());
        boolean isSedimentationValue = allViewKeys.contains("sedimentationValue") && isExceedingLimit("sedimentationValue", sedimentationValue.value());

        AtomicBoolean isDynamicValueTrigger = new AtomicBoolean(false);
        Map<String, QCDynamicField> qcDynamicFields = viewKeys.stream()
                        .filter(key -> key != null && !key.trim().isEmpty()) // skip empty key
                        .map(key -> {
                            DeclareFieldValue fieldValue = getClaimFieldValue(key, userAnswer);
                            isDynamicValueTrigger.set(isDynamicValueTrigger.get() || isExceedingLimit(key, fieldValue.value()));
                            return Map.entry(key, QCDynamicField.builder().suffix(fieldValue.suffix()).value(fieldValue.value()).build());
                        })
                        .filter(entry -> entry.getValue() != null) // skip null value
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue
                        ));

        // Build current-stage dynamic claim fields (used for QCClaim at Initial/Intermediate stages).
        Map<String, QCClaimDynamicInformation> currentStageDynamicClaimFields = buildDynamicClaimFields(userAnswer, viewKeys);

        qualityCheckReport.setMoisture(moisture.value());
        qualityCheckReport.setMoistureSuffix(moisture.suffix());
        qualityCheckReport.setHectorLiter(hectorLiter.value());
        qualityCheckReport.setHectorLiterSuffix(hectorLiter.suffix());
        qualityCheckReport.setRefraction(refraction.value());
        qualityCheckReport.setRefractionSuffix(refraction.suffix());
        qualityCheckReport.setGluten(gluten.value());
        qualityCheckReport.setGlutenSuffix(gluten.suffix());
        qualityCheckReport.setGlutenType(glutenType);
        qualityCheckReport.setSedimentationValue(sedimentationValue.value());
        qualityCheckReport.setSedimentationValueSuffix(sedimentationValue.suffix());
        qualityCheckReport.setClaim(isMoistureClaim || isHectorLiterClaim || isRefractionClaim || isGluten || isSedimentationValue || isDynamicValueTrigger.get());
        qualityCheckReport.setQcDynamicFields(qcDynamicFields);

        InboundDetails inboundDetails = inboundDetailsRepo.findByShipmentIdAndSaudaId(
                qcFieldValuesDTO.getQualityCheckReport().getShipmentId(),
                qcFieldValuesDTO.getQualityCheckReport().getSaudaId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("QualityCheckService.inboundDetails.notFound", null)));
        if (inboundDetails.getInitialQualityCheckReportId() == null) {
            initialQualityInformationUpdate(qualityCheckReport, inboundDetails);
        } else if (inboundDetails.getIntermediateQualityCheckReportId() == null) {
            intermediateQualityInformationUpdate(qualityCheckReport, inboundDetails);
        } else {
            finalQualityInformationUpdate(qualityCheckReport, inboundDetails);
        }
        LocalDateTime qcStartedAt = inboundDetails.getQcStartedAt();
        inboundDetails.setQcStartedAt(null);
        inboundDetailsRepo.save(inboundDetails);

        log.info("Quality Status check isMoistureClaim:{} isHectorLiterClaim:{} isRefractionClaim:{} isGluten:{} isSedimentationValue:{} isDynamicValueTrigger:{}",
                isMoistureClaim, isHectorLiterClaim, isRefractionClaim, isGluten, isSedimentationValue, isDynamicValueTrigger.get());

        // Claim calculation only triggers when all 3 QC reports are complete (at Final QC).
        // Claim flags are re-evaluated using the average of all 3 QC values (static + dynamic).
        if (inboundDetails.getInitialQualityCheckReportId() != null
                && inboundDetails.getIntermediateQualityCheckReportId() != null
                && inboundDetails.getFinalQualityCheckReportId() != null) {

            QCDataRecord allQcData = collectAllQCData(qualityCheckReport.getSaudaId(), qualityCheckReport.getShipmentId());

            BigDecimal avgMoisture = moisture.value() != null && moisture.value().compareTo(BigDecimal.ZERO) > 0 ?
                    moisture.value().add(allQcData.moisture()).divide(BigDecimal.valueOf(allQcData.moistureCount() + 1), 2, RoundingMode.HALF_UP)
                    : allQcData.moisture().divide(BigDecimal.valueOf(Math.max(allQcData.moistureCount(), 1)), 2, RoundingMode.HALF_UP);
            BigDecimal avgHectorLiter = hectorLiter.value() != null && hectorLiter.value().compareTo(BigDecimal.ZERO) > 0 ?
                    hectorLiter.value().add(allQcData.hectorLiter()).divide(BigDecimal.valueOf(allQcData.hectorLiterCount() + 1), 2, RoundingMode.HALF_UP)
                    : allQcData.hectorLiter().divide(BigDecimal.valueOf(Math.max(allQcData.hectorLiterCount(), 1)), 2, RoundingMode.HALF_UP);
            BigDecimal avgRefraction = refraction.value() != null && refraction.value().compareTo(BigDecimal.ZERO) > 0 ?
                    refraction.value().add(allQcData.refraction()).divide(BigDecimal.valueOf(allQcData.refractionCount() + 1), 2, RoundingMode.HALF_UP)
                    : allQcData.refraction().divide(BigDecimal.valueOf(Math.max(allQcData.refractionCount(), 1)), 2, RoundingMode.HALF_UP);
            BigDecimal avgGluten = gluten.value() != null && gluten.value().compareTo(BigDecimal.ZERO) > 0 ?
                    gluten.value().add(allQcData.gluten()).divide(BigDecimal.valueOf(allQcData.glutenCount() + 1), 2, RoundingMode.HALF_UP)
                    : allQcData.gluten().divide(BigDecimal.valueOf(Math.max(allQcData.glutenCount(), 1)), 2, RoundingMode.HALF_UP);
            BigDecimal avgSedVal = sedimentationValue.value() != null && sedimentationValue.value().compareTo(BigDecimal.ZERO) > 0 ?
                    sedimentationValue.value().add(allQcData.sedimentationValue()).divide(BigDecimal.valueOf(allQcData.sedimentationValueCount() + 1), 2, RoundingMode.HALF_UP)
                    : allQcData.sedimentationValue().divide(BigDecimal.valueOf(Math.max(allQcData.sedimentationValueCount(), 1)), 2, RoundingMode.HALF_UP);

            boolean isFinalMoistureClaim = allViewKeys.contains("moisture") && isExceedingLimit("moisture", avgMoisture);
            boolean isFinalHectorLiterClaim = allViewKeys.contains("hectorLiter") && isExceedingLimit("hectorLiter", avgHectorLiter);
            boolean isFinalRefractionClaim = allViewKeys.contains("refraction") && isExceedingLimit("refraction", avgRefraction);
            boolean isFinalGluten = allViewKeys.contains("gluten") && isExceedingLimit("gluten", avgGluten);
            boolean isFinalSedimentationValue = allViewKeys.contains("sedimentationValue") && isExceedingLimit("sedimentationValue", avgSedVal);

            // Average dynamic field values across all 3 QC reports (previous saved + current submission).
            Map<String, QCClaimDynamicInformation> finalDynamicClaimFields =
                    buildAvgDynamicClaimFields(viewKeys, qualityCheckReport.getSaudaId(), qualityCheckReport.getShipmentId(), qcDynamicFields);
            boolean isFinalDynamicClaim = finalDynamicClaimFields.values().stream().anyMatch(QCClaimDynamicInformation::isClaim);

            log.info("Avg QC - moisture:{} hl:{} refr:{} gluten:{} sed:{} dynamicClaim:{}",
                    avgMoisture, avgHectorLiter, avgRefraction, avgGluten, avgSedVal, isFinalDynamicClaim);

            boolean hasAnyClaim = isFinalMoistureClaim || isFinalHectorLiterClaim || isFinalRefractionClaim || isFinalGluten || isFinalSedimentationValue || isFinalDynamicClaim;
            if (hasAnyClaim) {
                long dynamicClaimCount = finalDynamicClaimFields.values().stream().filter(QCClaimDynamicInformation::isClaim).count();
                int count = (int) (Stream.of(isFinalMoistureClaim, isFinalHectorLiterClaim, isFinalRefractionClaim, isFinalGluten, isFinalSedimentationValue)
                        .filter(Boolean::booleanValue).count() + dynamicClaimCount);
                log.info("Claim count (3-QC mode, final averaged): {}", count);
                inboundDetailsRepo.findByShipmentIdAndSaudaId(qualityCheckReport.getShipmentId(), qualityCheckReport.getSaudaId())
                        .ifPresent(e -> inboundDetailsRepo.updateClaimCount(e.getId(), count));
                sendQCclaimRequiredNotification(inboundDetails);
            }

            // Save QCClaim for Final stage with averaged claim flags.
            qcClaimRepo.save(QCClaim.builder()
                    .qualityCheckReportId(qualityCheckReport.getId())
                    .moistureClaim(isFinalMoistureClaim)
                    .hectorLiterClaim(isFinalHectorLiterClaim)
                    .refractionClaim(isFinalRefractionClaim)
                    .glutenClaim(isFinalGluten)
                    .sedimentationValueClaim(isFinalSedimentationValue)
                    .qcDynamicFields(finalDynamicClaimFields)
                    .build());
        } else {
            // Save QCClaim for Initial/Intermediate stages with current-stage values
            // so the edit flow can always locate a QCClaim by reportId.
            qcClaimRepo.save(QCClaim.builder()
                    .qualityCheckReportId(qualityCheckReport.getId())
                    .moistureClaim(isMoistureClaim)
                    .hectorLiterClaim(isHectorLiterClaim)
                    .refractionClaim(isRefractionClaim)
                    .glutenClaim(isGluten)
                    .sedimentationValueClaim(isSedimentationValue)
                    .qcDynamicFields(currentStageDynamicClaimFields)
                    .build());
        }

        qualityCheckReport.setStateAt(qcStartedAt);
        qualityCheckReport = qualityCheckReportRepo.save(qualityCheckReport);
        return formDataService.collectFormWithAnswer(qualityCheckReport.getElementId(), qualityCheckReport.getId());
    }

    private void initialQualityInformationUpdate(QualityCheckReport qualityCheckReport, InboundDetails inboundDetails) throws AppException, InvalidArgumentException {
        inboundDetails.setInitialQualityCheckReportId(qualityCheckReport.getId());
        qualityCheckReport.setQualityCheckType(QualityCheckType.INITIAL);
        inboundDetails.setSaudaStatus(SaudaStatus.QC_INITIAL_COMPLETE);
        sendInitialQCComplete(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
        sendInitialQCCompleteToUnloadSupervisor(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
        sendInitialQCCompleteToPurchaseHead(inboundDetails, userAuthProvider.getUserDetails().getMills(), userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
    }

    private void intermediateQualityInformationUpdate(QualityCheckReport qualityCheckReport, InboundDetails inboundDetails) throws AppException, InvalidArgumentException {
        inboundDetails.setIntermediateQualityCheckReportId(qualityCheckReport.getId());
        qualityCheckReport.setQualityCheckType(QualityCheckType.INTERMEDIATE);
        inboundDetails.setSaudaStatus(SaudaStatus.QC_INTERMEDIATE_COMPLETE);
        sendIntermediateQCComplete(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
        sendIntermediateQCCompleteUnloadSupervisor(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
        sendIntermediateQCCompleteToPurchaseHead(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
    }

    private void finalQualityInformationUpdate(QualityCheckReport qualityCheckReport, InboundDetails inboundDetails) throws AppException, InvalidArgumentException {
        inboundDetails.setFinalQualityCheckReportId(qualityCheckReport.getId());
        qualityCheckReport.setQualityCheckType(QualityCheckType.FINAL);
        inboundDetails.setSaudaStatus(SaudaStatus.QC_FINAL_COMPLETE);
        sendFinalQCComplete(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
        sendFinalQCCompleteUnloadSupervisor(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
        sendFinalQCCompleteToPurchaseHead(inboundDetails, userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName());
    }

    /**
     * saveQualityReportAnswerIntermediateAsFinal - 2-QC mode claim logic.
     * <p>
     * Supports two QC stages: Initial → Intermediate (Intermediate acts as the Final QC).
     * Claim is triggered at Intermediate QC using the Intermediate QC values directly.
     * No Final QC stage exists in this mode; the shipment status jumps to QC_INTERMEDIATE_COMPLETE.
     */
    private ElementTemplateDTO saveQualityReportAnswerIntermediateAsFinal(QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        QualityCheckReport qualityCheckReport = qualityCheckReportRepo.save(modelMapper.map(qcFieldValuesDTO.getQualityCheckReport(), QualityCheckReport.class));
        List<UserAnswerDTO> userAnswer = formDataService.saveUserAnswerForQC(qcFieldValuesDTO.getUserAnswers(), qualityCheckReport.getId(), qualityCheckReport.getElementId());

        // Load all QualityCardView keys once; used both to gate default-field claims
        // and to derive the non-default dynamic field set.
        Set<String> allViewKeys = qualityCardViewRepo.findAllByDeletedFalse().stream()
                .map(QualityCardView::getViewElement)
                .filter(key -> key != null && !key.trim().isEmpty())
                .collect(Collectors.toSet());
        Set<String> viewKeys = allViewKeys.stream()
                .filter(key -> !DEFAULT_CLAIM_FIELDS.contains(key))
                .collect(Collectors.toSet());

        DeclareFieldValue moisture = getClaimFieldValue("moisture", userAnswer);
        DeclareFieldValue hectorLiter = getClaimFieldValue("hectorLiter", userAnswer);
        DeclareFieldValue refraction = getClaimFieldValue("refraction", userAnswer);
        DeclareFieldValue gluten = getClaimFieldValue("gluten", userAnswer);
        String glutenType = (String) getClaimFieldValueInObject("glutenType", userAnswer, String.class);
        DeclareFieldValue sedimentationValue = getClaimFieldValue("sedimentationValue", userAnswer);

        // Gate each default-field claim on its presence in QualityCardView.
        boolean isMoistureClaim = allViewKeys.contains("moisture") && isExceedingLimit("moisture", moisture.value());
        boolean isHectorLiterClaim = allViewKeys.contains("hectorLiter") && isExceedingLimit("hectorLiter", hectorLiter.value());
        boolean isRefractionClaim = allViewKeys.contains("refraction") && isExceedingLimit("refraction", refraction.value());
        boolean isGluten = allViewKeys.contains("gluten") && isExceedingLimit("gluten", gluten.value());
        boolean isSedimentationValue = allViewKeys.contains("sedimentationValue") && isExceedingLimit("sedimentationValue", sedimentationValue.value());

        AtomicBoolean isDynamicValueTrigger = new AtomicBoolean(false);
        Map<String, QCDynamicField> qcDynamicFields =
                viewKeys.stream()
                        .filter(key -> key != null && !key.trim().isEmpty())
                        .map(key -> {
                            DeclareFieldValue fieldValue = getClaimFieldValue(key, userAnswer);
                            isDynamicValueTrigger.set(isDynamicValueTrigger.get() || isExceedingLimit(key, fieldValue.value()));
                            return Map.entry(key, QCDynamicField.builder().suffix(fieldValue.suffix()).value(fieldValue.value()).build());
                        })
                        .filter(entry -> entry.getValue() != null)
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                Map.Entry::getValue
                        ));

        // Build dynamic claim map from QualityCardView non-default keys only.
        Map<String, QCClaimDynamicInformation> dynamicClaimFields = buildDynamicClaimFields(userAnswer, viewKeys);

        boolean hasDynamicClaim = isDynamicValueTrigger.get();

        qualityCheckReport.setMoisture(moisture.value());
        qualityCheckReport.setMoistureSuffix(moisture.suffix());
        qualityCheckReport.setHectorLiter(hectorLiter.value());
        qualityCheckReport.setHectorLiterSuffix(hectorLiter.suffix());
        qualityCheckReport.setRefraction(refraction.value());
        qualityCheckReport.setRefractionSuffix(refraction.suffix());
        qualityCheckReport.setGluten(gluten.value());
        qualityCheckReport.setGlutenSuffix(gluten.suffix());
        qualityCheckReport.setGlutenType(glutenType);
        qualityCheckReport.setSedimentationValue(sedimentationValue.value());
        qualityCheckReport.setSedimentationValueSuffix(sedimentationValue.suffix());
        qualityCheckReport.setClaim(isMoistureClaim || isHectorLiterClaim || isRefractionClaim || isGluten || isSedimentationValue || hasDynamicClaim);
        qualityCheckReport.setQcDynamicFields(qcDynamicFields);

        InboundDetails inboundDetails = inboundDetailsRepo.findByShipmentIdAndSaudaId(qcFieldValuesDTO.getQualityCheckReport().getShipmentId(), qcFieldValuesDTO.getQualityCheckReport().getSaudaId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("QualityCheckService.inboundDetails.notFound", null)));
        if (inboundDetails.getInitialQualityCheckReportId() == null) {
            // First submission → Initial QC
            initialQualityInformationUpdate(qualityCheckReport, inboundDetails);
        } else {
            // Second submission → Intermediate QC (acts as Final in 2-QC mode)
            intermediateQualityInformationUpdate(qualityCheckReport, inboundDetails);
        }
        LocalDateTime qcStartedAt = inboundDetails.getQcStartedAt();
        inboundDetails.setQcStartedAt(null);
        inboundDetailsRepo.save(inboundDetails);

        log.info("Quality Status check isMoistureClaim: {}, isHectorLiterClaim: {}, isRefractionClaim: {}, isGluten: {}, isSedimentationValue: {}, hasDynamicClaim: {}", isMoistureClaim, isHectorLiterClaim, isRefractionClaim, isGluten, isSedimentationValue, hasDynamicClaim);

        // In 2-QC mode, claim is triggered directly at Intermediate QC (Intermediate = Final)
        if (qualityCheckReport.isClaim() && inboundDetails.getIntermediateQualityCheckReportId() != null) {
            long dynamicClaimCount = dynamicClaimFields.values().stream().filter(QCClaimDynamicInformation::isClaim).count();
            int count = (int) (Stream.of(isMoistureClaim, isHectorLiterClaim, isRefractionClaim, isGluten, isSedimentationValue).filter(Boolean::booleanValue).count() + dynamicClaimCount);
            log.info("Claim count (2-QC mode, intermediate-as-final): {}", count);
            inboundDetailsRepo.findByShipmentIdAndSaudaId(qualityCheckReport.getShipmentId(), qualityCheckReport.getSaudaId()).ifPresent(
                    e -> inboundDetailsRepo.updateClaimCount(e.getId(), count)
            );
            sendQCclaimRequiredNotification(inboundDetails);
        }

        qualityCheckReport.setStateAt(qcStartedAt);
        qualityCheckReport = qualityCheckReportRepo.save(qualityCheckReport);
        qcClaimRepo.save(QCClaim.builder()
                .qualityCheckReportId(qualityCheckReport.getId())
                .hectorLiterClaim(isHectorLiterClaim)
                .moistureClaim(isMoistureClaim)
                .refractionClaim(isRefractionClaim)
                .glutenClaim(isGluten)
                .sedimentationValueClaim(isSedimentationValue)
                .qcDynamicFields(dynamicClaimFields)
                .build());

        return formDataService.collectFormWithAnswer(qualityCheckReport.getElementId(), qualityCheckReport.getId());
    }

    /**
     * getQCForm - Retrieves the quality check form.
     * <p>
     * Logic:
     * This method fetches a dynamic form based on the element type for quality check.
     *
     * @return The quality check form as an ElementTemplateDTO.
     * @throws InvalidArgumentException If invalid arguments are provided.
     * @throws EntityNotFoundException  If the form is not found.
     */
    public ElementTemplateDTO getQCForm() throws InvalidArgumentException, EntityNotFoundException {
        return formDataService.getDynamicFormByElementType(ElementType.QUALITY_CHECK_PURCHASE);
    }

    /**
     * createQualityCheckMarginValues - Creates new quality check margin values.
     * <p>
     * Logic:
     * This method saves the provided quality check margin values to the repository.
     *
     * @param qualityCheckMarginValuesDTO The DTO containing margin values to be created.
     * @return The created quality check margin values as a DTO.
     */
    public QualityCheckMarginValuesDTO createQualityCheckMarginValues(QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) {
        return modelMapper.map(qualityCheckMarginValuesRepo.save(modelMapper.map(qualityCheckMarginValuesDTO, QualityCheckMarginValues.class)), QualityCheckMarginValuesDTO.class);
    }

    /**
     * editQualityCheckMarginValues - Edits existing quality check margin values.
     * <p>
     * Logic:
     * This method updates the margin values if they exist and saves the changes.
     *
     * @param qualityCheckMarginValuesDTO The DTO containing updated margin values.
     * @return The updated quality check margin values as a DTO.
     * @throws EntityNotFoundException If the margin values are not found.
     */
    public QualityCheckMarginValuesDTO editQualityCheckMarginValues(QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) throws EntityNotFoundException {
        QualityCheckMarginValues qualityCheckMarginValues = qualityCheckMarginValuesRepo.findById(qualityCheckMarginValuesDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("QualityCheckService.values.notFound", null)));
        PartialUpdateUtil.updateIfNotNull(qualityCheckMarginValuesDTO.getLowerMarginValue(), qualityCheckMarginValues::setLowerMarginValue);
        PartialUpdateUtil.updateIfNotNull(qualityCheckMarginValuesDTO.getUpperMarginValue(), qualityCheckMarginValues::setUpperMarginValue);
        return modelMapper.map(qualityCheckMarginValuesRepo.save(qualityCheckMarginValues), QualityCheckMarginValuesDTO.class);
    }

    /**
     * getAllQualityCheckMarginValues - Retrieves all quality check margin values.
     * <p>
     * Logic:
     * This method fetches all non-deleted quality check margin values and maps them to DTOs.
     *
     * @return A list of quality check margin values as DTOs.
     */
    public List<QualityCheckMarginValuesDTO> getAllQualityCheckMarginValues() {
        return qualityCheckMarginValuesRepo.findAllByDeletedFalse().stream().map(entity -> modelMapper.map(entity, QualityCheckMarginValuesDTO.class)).toList();
    }

    /**
     * qcStartAt - Marks the start time of a quality check.
     * <p>
     * Logic:
     * This method updates the QC start time for a specific shipment and sauda ID.
     *
     * @param shipmentId The ID of the shipment.
     * @param saudaId    The ID of the sauda.
     */
    @Transactional
    public void qcStartAt(Long shipmentId, Long saudaId) {
        inboundDetailsRepo.findByShipmentIdAndSaudaId(shipmentId, saudaId).ifPresent(
                entity -> {
                    entity.setQcStartedAt(LocalDateTime.now());
                    inboundDetailsRepo.save(entity);
                }
        );
    }

    /**
     * getClaimFieldValue - Retrieves the claim field value for a specific key.
     * <p>
     * Logic:
     * This method fetches the user answer for a given key and maps it to a DeclareFieldValue object.
     *
     * @param accessKey      The key to access the claim field value.
     * @param userAnswerList The list of user answers.
     * @return The claim field value as a DeclareFieldValue object.
     */
    private DeclareFieldValue getClaimFieldValue(String accessKey, List<UserAnswerDTO> userAnswerList) {
        for (UserAnswerDTO userAnswer : userAnswerList) {
            if (userAnswer.getAccessKey().equalsIgnoreCase(accessKey)) {
                try {
                    Questions question = questionsRepo.findById(userAnswer.getQuestionId()).orElse(Questions.builder().formSuffix(FormSuffix.NONE).build());
                    return new DeclareFieldValue(new BigDecimal(userAnswer.getAnswer()), question.getFormSuffix());
                } catch (NumberFormatException e) {
                    log.error("Error while parsing claim amount", e);
                }
            }
        }
        return new DeclareFieldValue(BigDecimal.ZERO, FormSuffix.NONE);
    }

    /**
     * buildDynamicClaimFields - Builds the dynamic claim map for QCClaim.
     * <p>
     * Only keys that are present in {@code allowedViewKeys} (i.e. configured in QualityCardView
     * and NOT in DEFAULT_CLAIM_FIELDS) are included. This ensures that fields not visible on the
     * quality card never appear in QCClaim.qcDynamicFields.
     *
     * @param userAnswerList  the complete list of user answers for this QC submission
     * @param allowedViewKeys the non-default keys from QualityCardView (already excludes DEFAULT_CLAIM_FIELDS)
     * @return a non-null map of accessKey → QCClaimDynamicInformation (claim flag set by margin check)
     */
    private Map<String, QCClaimDynamicInformation> buildDynamicClaimFields(List<UserAnswerDTO> userAnswerList, Set<String> allowedViewKeys) {
        Map<String, QCClaimDynamicInformation> result = new HashMap<>();
        if (userAnswerList == null || allowedViewKeys == null || allowedViewKeys.isEmpty()) return result;
        for (UserAnswerDTO answer : userAnswerList) {
            String key = answer.getAccessKey();
            if (key == null || key.trim().isEmpty()) continue;
            if (!allowedViewKeys.contains(key)) continue;          // only QualityCardView non-default keys
            if (result.containsKey(key)) continue;                 // deduplicate
            DeclareFieldValue fieldValue = getClaimFieldValue(key, userAnswerList);
            boolean claim = isExceedingLimit(key, Objects.requireNonNullElse(fieldValue.value(), BigDecimal.ZERO));
            result.put(key, QCClaimDynamicInformation.builder().claim(claim).build());
        }
        return result;
    }

    /**
     * buildAvgDynamicClaimFields - Averages dynamic field values across all saved QC reports
     * for the given sauda+shipment, includes the current (unsaved) submission's values, then
     * determines the claim flag for each key via {@link #isExceedingLimit}.
     * <p>
     * Used exclusively in 3-QC mode (Final QC stage) so that dynamic field claims are evaluated
     * on the same averaged basis as the static default fields (moisture, hectorLiter, etc.).
     *
     * @param viewKeys              non-default keys from QualityCardView (already excludes DEFAULT_CLAIM_FIELDS)
     * @param saudaId               sauda ID of the current QC submission
     * @param shipmentId            shipment ID of the current QC submission
     * @param currentQcDynamicFields dynamic field values from the current (not-yet-fully-saved) QC report
     * @return a non-null map of accessKey → QCClaimDynamicInformation with averaged claim flags
     */
    private Map<String, QCClaimDynamicInformation> buildAvgDynamicClaimFields(
            Set<String> viewKeys, Long saudaId, Long shipmentId,
            Map<String, QCDynamicField> currentQcDynamicFields) {
        Map<String, QCClaimDynamicInformation> result = new HashMap<>();
        if (viewKeys == null || viewKeys.isEmpty()) return result;

        // Collect previously saved QC reports for this shipment+sauda (excludes current unsaved values).
        List<QualityCheckReport> savedReports = qualityCheckReportRepo.findByShipmentIdAndDeletedFalse(shipmentId)
                .stream()
                .filter(qc -> qc.getSaudaId().equals(saudaId))
                .toList();

        for (String key : viewKeys) {
            if (key == null || key.trim().isEmpty()) continue;

            BigDecimal total = BigDecimal.ZERO;
            int count = 0;

            // Sum values from previously saved reports.
            for (QualityCheckReport qc : savedReports) {
                Map<String, QCDynamicField> dynFields = qc.getQcDynamicFields();
                if (dynFields != null && dynFields.containsKey(key)) {
                    BigDecimal val = dynFields.get(key).getValue();
                    if (val != null && val.compareTo(BigDecimal.ZERO) > 0) {
                        total = total.add(val);
                        count++;
                    }
                }
            }

            // Include the current submission's value (not yet persisted to qcDynamicFields in DB).
            if (currentQcDynamicFields != null && currentQcDynamicFields.containsKey(key)) {
                BigDecimal val = currentQcDynamicFields.get(key).getValue();
                if (val != null && val.compareTo(BigDecimal.ZERO) > 0) {
                    total = total.add(val);
                    count++;
                }
            }

            BigDecimal avg = count > 0
                    ? total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            boolean claim = isExceedingLimit(key, avg);
            result.put(key, QCClaimDynamicInformation.builder().claim(claim).build());
        }
        return result;
    }

    /**
     * getClaimFieldValueInObject - Retrieves the claim field value as an object.
     * <p>
     * Logic:
     * This method fetches the user answer for a given key and converts it to the specified type.
     *
     * @param accessKey      The key to access the claim field value.
     * @param userAnswerList The list of user answers.
     * @param clazz          The class type to which the value should be converted.
     * @return The claim field value as an object of the specified type.
     */
    private Object getClaimFieldValueInObject(String accessKey, List<UserAnswerDTO> userAnswerList, Class<?> clazz) {
        for (UserAnswerDTO userAnswer : userAnswerList) {
            if (userAnswer.getAccessKey().equalsIgnoreCase(accessKey)) {
                String answer = userAnswer.getAnswer();
                try {
                    if (clazz == Long.class) {
                        return Long.valueOf(answer);
                    } else if (clazz == BigDecimal.class) {
                        return new BigDecimal(answer);
                    } else if (clazz == Boolean.class) {
                        return Boolean.valueOf(answer);
                    } else if (clazz == String.class) {
                        return answer;
                    }
                } catch (NumberFormatException e) {
                    log.error("Error while parsing value for type: {}", clazz.getSimpleName(), e);
                }
            }
        }
        return null;
    }

    /**
     * isExceedingLimit - Checks if a value strictly exceeds the defined margin limits (i.e., a claim should be triggered).
     * <p>
     * Claim trigger rules (boundary value = limit value → NO claim):
     * <ul>
     *   <li>Both upper and lower set: claim if value &lt; lower OR value &gt; upper (boundary inclusive = no claim)</li>
     *   <li>Only upper set:           claim if value &gt; upper</li>
     *   <li>Only lower set:           claim if value &lt; lower</li>
     *   <li>Neither set:              no claim (no limit configured)</li>
     * </ul>
     * A value exactly equal to the boundary (value == upper OR value == lower) is treated as within limit → no claim.
     *
     * @param accessKey The key to access the margin values.
     * @param value     The value to be checked.
     * @return {@code true} if the value strictly exceeds the limits (claim required), {@code false} otherwise.
     */
    @Lazy(value = false)
    public boolean isExceedingLimit(String accessKey, BigDecimal value) {
        return qualityCheckMarginValuesRepo.findByAccessKey(accessKey)
                .map(entity -> {
                    BigDecimal upperMargin = entity.getUpperMarginValue();
                    BigDecimal lowerMargin = entity.getLowerMarginValue();

                    if (upperMargin != null && lowerMargin != null) {
                        // Claim if value strictly below lower OR strictly above upper.
                        // value == lower or value == upper → within acceptable range → no claim.
                        return value.compareTo(lowerMargin) < 0 || value.compareTo(upperMargin) > 0;
                    } else if (upperMargin != null) {
                        // Claim only if value strictly exceeds upper limit.
                        return value.compareTo(upperMargin) > 0;
                    } else if (lowerMargin != null) {
                        // Claim only if value strictly falls below lower limit.
                        return value.compareTo(lowerMargin) < 0;
                    } else {
                        return false; // No limit configured → no claim
                    }
                })
                .orElse(false); // No margin entry found → no claim
    }

    /**
     * isWithinLimit - Kept for backward compatibility. Delegates to {@link #isExceedingLimit}.
     *
     * @deprecated Use {@link #isExceedingLimit} instead.
     */
    @Deprecated
    @Lazy(value = false)
    public boolean isWithinLimit(String accessKey, BigDecimal value) {
        return isExceedingLimit(accessKey, value);
    }

    /**
     * sendInitialQCComplete - Sends a notification for the completion of the initial quality check.
     * <p>
     * Logic:
     * This method sends a notification to relevant roles about the completion of the initial QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendInitialQCComplete(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 1 test completed",
                        String.format("%s has completed QC 1 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", inboundingDTO.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification for initial QC completion", e);
        }
    }

    /**
     * sendInitialQCCompleteToUnloadSupervisor - Sends a notification to the unload supervisor for initial QC completion.
     * <p>
     * Logic:
     * This method sends a notification to the unload supervisor about the completion of the initial QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendInitialQCCompleteToUnloadSupervisor(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 1 test completed",
                        String.format("%s has completed QC 1 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", inboundingDTO.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification for initial QC completion", e);
        }
    }

    /**
     * sendInitialQCCompleteToPurchaseHead - Sends a notification to the purchase head for initial QC completion.
     * <p>
     * Logic:
     * This method sends a notification to the purchase head about the completion of the initial QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param mills          The list of mills associated with the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendInitialQCCompleteToPurchaseHead(InboundDetails inboundDetails, List<Long> mills, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 1 test completed",
                        String.format("%s has completed QC 1 test of %s from %s in %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--",
                                Objects.requireNonNullElse(mills.isEmpty() ? "--" : millRepo.findById(mills.get(0)).orElse(Mill.builder().build()).getMillName(), "--")
                        ),
                        "claimApproval",
                        Roles.PURCHASE_HEAD,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification for initial QC completion", e);
        }
    }

    /**
     * sendIntermediateQCComplete - Sends a notification for the completion of the intermediate quality check.
     * <p>
     * Logic:
     * This method sends a notification to relevant roles about the completion of the intermediate QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendIntermediateQCComplete(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 2 test completed",
                        String.format("%s has completed QC 2 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", inboundingDTO.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending intermediate QC completion", e);
        }
    }

    /**
     * sendIntermediateQCCompleteUnloadSupervisor - Sends a notification to the unload supervisor for intermediate QC completion.
     * <p>
     * Logic:
     * This method sends a notification to the unload supervisor about the completion of the intermediate QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendIntermediateQCCompleteUnloadSupervisor(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 2 test completed",
                        String.format("%s has completed QC 2 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", inboundingDTO.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending intermediate QC completion", e);
        }
    }

    /**
     * sendIntermediateQCCompleteToPurchaseHead - Sends a notification to the purchase head for intermediate QC completion.
     * <p>
     * Logic:
     * This method sends a notification to the purchase head about the completion of the intermediate QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendIntermediateQCCompleteToPurchaseHead(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 2 test completed",
                        String.format("%s has completed QC 2 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.PURCHASE_HEAD,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification for intermediate QC completion", e);
        }
    }

    /**
     * sendFinalQCComplete - Sends a notification for the completion of the final quality check.
     * <p>
     * Logic:
     * This method sends a notification to relevant roles about the completion of the final QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendFinalQCComplete(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 3 test completed",
                        String.format("%s has completed QC 3 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", inboundingDTO.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending final QC completion", e);
        }
    }

    /**
     * sendFinalQCCompleteUnloadSupervisor - Sends a notification to the unload supervisor for final QC completion.
     * <p>
     * Logic:
     * This method sends a notification to the unload supervisor about the completion of the final QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendFinalQCCompleteUnloadSupervisor(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 3 test completed",
                        String.format("%s has completed QC 3 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.UNLOAD_SUPERVISOR,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckImage", inboundingDTO.getShipment().getTruckImage(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending final QC completion", e);
        }
    }

    /**
     * sendFinalQCCompleteToPurchaseHead - Sends a notification to the purchase head for final QC completion.
     * <p>
     * Logic:
     * This method sends a notification to the purchase head about the completion of the final QC.
     *
     * @param inboundDetails The inbound details related to the QC.
     * @param labTechName    The name of the lab technician who completed the QC.
     */
    @Async
    protected void sendFinalQCCompleteToPurchaseHead(InboundDetails inboundDetails, String labTechName) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC 3 test completed",
                        String.format("%s has completed QC 3 test of %s from %s",
                                labTechName,
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "inwardReport",
                        Roles.PURCHASE_HEAD,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "truckImage", inboundingDTO.getShipment().getTruckImage(),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--"))
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending final QC completion", e);
        }
    }

    /**
     * sendQCclaimRequiredNotification - Sends a notification for a QC claim requirement.
     * <p>
     * Logic:
     * This method sends a notification to relevant roles about a failed quality test requiring claims.
     *
     * @param inboundDetails The inbound details related to the QC.
     */
    @Async
    protected void sendQCclaimRequiredNotification(InboundDetails inboundDetails) {
        try {
            InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
            if (inboundDetails.getShipmentId() != null) {
                shipmentRepo.findById(inboundDetails.getShipmentId()).ifPresent(e -> inboundingDTO.setShipment(modelMapper.map(e, ShipmentDTO.class)));
            }
            if (inboundDetails.getSaudaId() != null) {
                saudaBookRepo.findById(inboundDetails.getSaudaId()).map(saudaService::mapToSaudaBookEntity).ifPresent(inboundingDTO::setSauda);
            }
            if (Objects.nonNull(inboundingDTO.getShipment()))
                firebaseService.sendNotification(
                        "QC claim required",
                        String.format(
                                "%s from %s has failed quality test. Enter claims.",
                                Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), "--"),
                                StringUtils.hasLength(inboundingDTO.getShipment().getSupplier().strip()) ?
                                        inboundingDTO.getShipment().getSupplier() :
                                        Objects.nonNull(inboundingDTO.getShipment().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getShipment().getBrokerId()).orElse(Broker.builder().build()).getName(), "--") :
                                                Objects.nonNull(inboundingDTO.getShipment().getPartyId()) ?
                                                        Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getShipment().getPartyId()).orElse(Party.builder().build()).getName(), "--") : "--"
                        ),
                        "claimApproval",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "inboundId", inboundDetails.getId(),
                                        "truckNo", Objects.requireNonNullElse(inboundingDTO.getShipment().getTruckNumber(), ""),
                                        "saudaId", StringUtils.hasLength(inboundingDTO.getSauda().getSaudaId()) ? inboundingDTO.getSauda().getSaudaId() : "--",
                                        "saudaPrice", String.valueOf(Objects.requireNonNullElse(inboundingDTO.getSauda().getPrice(), "--")),
                                        "netWeight", String.valueOf(Objects.requireNonNullElse(Objects.requireNonNullElse(inboundingDTO.getInwardWeight(), InwardWeightDTO.builder().build()).getNetWeight(), 0.0)),
                                        "brokerOrPartyPic", Objects.nonNull(inboundingDTO.getSauda().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getSauda().getBrokerId()).orElse(Broker.builder().build()).getProfileImage(), "") :
                                                Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getSauda().getPartyId()).orElse(Party.builder().build()).getProfileImage(), ""),
                                        "brokerOrPartyName", Objects.nonNull(inboundingDTO.getSauda().getBrokerId()) ?
                                                Objects.requireNonNullElse(brokerRepo.findById(inboundingDTO.getSauda().getBrokerId()).orElse(Broker.builder().build()).getName(), "") :
                                                Objects.requireNonNullElse(partyRepo.findById(inboundingDTO.getSauda().getPartyId()).orElse(Party.builder().build()).getName(), "")
                                ))
                        )
                );
        } catch (Exception e) {
            log.error("Error while sending notification for QC claim required", e);
        }
    }

    /**
     * collectAllQCData - Collects and aggregates quality check data for a given sauda and shipment.
     * <p>
     * Logic:
     * This method retrieves all quality check reports for a specific shipment and sauda,
     * then aggregates the values (moisture, hectorLiter, refraction, gluten, sedimentationValue)
     * from these reports into a single QualityCheckReport object.
     *
     * @param saudaId    The ID of the sauda.
     * @param shipmentId The ID of the shipment.
     * @return A QualityCheckReport object containing the aggregated values from all relevant QC reports.
     */
    private QCDataRecord collectAllQCData(Long saudaId, Long shipmentId) {
        Map<QualityCheckType, QualityCheckReport> qcReports = qualityCheckReportRepo.findByShipmentIdAndDeletedFalse(shipmentId).stream()
                .filter(qc -> qc.getSaudaId().equals(saudaId))
                .collect(Collectors.toMap(QualityCheckReport::getQualityCheckType, qc -> qc, (existing, replacement) -> existing));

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

        for (QualityCheckReport qc : qcReports.values()) {
            if (qc.getMoisture() != null && qc.getMoisture().compareTo(BigDecimal.ZERO) > 0) {
                totalMoisture = totalMoisture.add(qc.getMoisture());
                moistureCount++;
            }
            if (qc.getHectorLiter() != null && qc.getHectorLiter().compareTo(BigDecimal.ZERO) > 0) {
                totalHectorLiter = totalHectorLiter.add(qc.getHectorLiter());
                hectorLiterCount++;
            }
            if (qc.getRefraction() != null && qc.getRefraction().compareTo(BigDecimal.ZERO) > 0) {
                totalRefraction = totalRefraction.add(qc.getRefraction());
                refractionCount++;
            }
            if (qc.getGluten() != null && qc.getGluten().compareTo(BigDecimal.ZERO) > 0) {
                totalGluten = totalGluten.add(qc.getGluten());
                glutenCount++;
            }
            if (qc.getSedimentationValue() != null && qc.getSedimentationValue().compareTo(BigDecimal.ZERO) > 0) {
                totalSedimentationValue = totalSedimentationValue.add(qc.getSedimentationValue());
                sedimentationValueCount++;
            }
        }

        return new QCDataRecord(
                totalMoisture, moistureCount,
                totalHectorLiter, hectorLiterCount,
                totalRefraction, refractionCount,
                totalGluten, glutenCount,
                totalSedimentationValue, sedimentationValueCount
        );
    }

    private record QCDataRecord(
            BigDecimal moisture,
            int moistureCount,
            BigDecimal hectorLiter,
            int hectorLiterCount,
            BigDecimal refraction,
            int refractionCount,
            BigDecimal gluten,
            int glutenCount,
            BigDecimal sedimentationValue,
            int sedimentationValueCount
    ) {
    }
}


