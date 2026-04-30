/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production.qc;

import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.qc.ProductionQCRecord;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.ElementTemplateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.UserAnswerDTO;
import com.upheadmanagment.millmitra.entity.production.qc.ProductionQualityCheckReport;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftIdLog;
import com.upheadmanagment.millmitra.entity.settings.dynamic_form.Questions;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftProperties;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.enums.purchase.form.ElementType;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.production.ProductionQualityCheckReportRepo;
import com.upheadmanagment.millmitra.repository.production.ShiftIdLogRepo;
import com.upheadmanagment.millmitra.repository.setting.ShiftPropertiesRepo;
import com.upheadmanagment.millmitra.repository.setting.QuestionsRepo;
import com.upheadmanagment.millmitra.service.inward.qc.FormDataService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class ProductionQualityCheckService {

    private static final String FEATURE_SHIFT_PRODUCT_WISE_QC = "feature.production_qc.shift_product_wise.enabled";

    @Autowired
    private ProductionQualityCheckReportRepo productionQualityCheckReportRepo;
    @Autowired
    private FormDataService formDataService;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private QuestionsRepo questionsRepo;
    @Autowired
    private FeatureSource featureSource;
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;

    public List<ProductionQCRecord> getAllQCReports(LocalDateTime fromDate, LocalDateTime toDate, int count) {
        List<ProductionQualityCheckReport> reports;
        if (count > 0) {
            reports = productionQualityCheckReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(fromDate, toDate, Pageable.ofSize(count));
        } else {
            reports = productionQualityCheckReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(fromDate, toDate);
        }

        return reports.stream().map(r -> new ProductionQCRecord(
                r.getId(),
                r.getReferenceId(),
                r.getShiftId(),
                r.getShift(),
                r.getProductBagMappingId(),
                r.getCreatedAt(),
                new ProductionQCRecord.QCValues(
                        formatValue(r.getMoisture(), r.getMoistureSuffix()),
                        formatValue(r.getHectorLiter(), r.getHectorLiterSuffix()),
                        formatValue(r.getRefraction(), r.getRefractionSuffix()),
                        formatValue(r.getGluten(), r.getGlutenSuffix()),
                        r.getGlutenType() != null ? r.getGlutenType() : "--",
                        formatValue(r.getSedimentationValue(), r.getSedimentationValueSuffix())
                )
        )).toList();
    }

    private String formatValue(BigDecimal value, FormSuffix suffix) {
        if (value == null) return "--";
        String s = suffix != null && suffix != FormSuffix.NONE ? " " + suffix.getValue() : "";
        return value + s;
    }

    @Transactional
    public ElementTemplateDTO saveQualityReportAnswer(QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, InvalidArgumentException {
        ProductionQualityCheckReport incoming = modelMapper.map(qcFieldValuesDTO.getQualityCheckReport(), ProductionQualityCheckReport.class);
        boolean featureEnabled = featureSource.isEnabled(FEATURE_SHIFT_PRODUCT_WISE_QC);

        if (featureEnabled) {
            applyShiftScope(incoming);
        }

        Optional<ProductionQualityCheckReport> existing = findExistingShiftProductScopedReport(incoming, featureEnabled);
        ProductionQualityCheckReport report = existing
                .map(existingReport -> mergeReport(existingReport, incoming))
                .orElse(incoming);

        report = productionQualityCheckReportRepo.save(report);

        List<UserAnswerDTO> userAnswer = existing.isPresent()
                ? formDataService.replaceUserAnswerForQC(qcFieldValuesDTO.getUserAnswers(), report.getId(), report.getElementId())
                : formDataService.saveUserAnswerForQC(qcFieldValuesDTO.getUserAnswers(), report.getId(), report.getElementId());

        DeclareFieldValue moisture = getClaimFieldValue("moisture", userAnswer);
        DeclareFieldValue hectorLiter = getClaimFieldValue("hectorLiter", userAnswer);
        DeclareFieldValue refraction = getClaimFieldValue("refraction", userAnswer);
        DeclareFieldValue gluten = getClaimFieldValue("gluten", userAnswer);
        String glutenType = (String) getClaimFieldValueInObject("glutenType", userAnswer, String.class);
        DeclareFieldValue sedimentationValue = getClaimFieldValue("sedimentationValue", userAnswer);

        report.setMoisture(moisture.value());
        report.setMoistureSuffix(moisture.suffix());
        report.setHectorLiter(hectorLiter.value());
        report.setHectorLiterSuffix(hectorLiter.suffix());
        report.setRefraction(refraction.value());
        report.setRefractionSuffix(refraction.suffix());
        report.setGluten(gluten.value());
        report.setGlutenSuffix(gluten.suffix());
        report.setGlutenType(glutenType);
        report.setSedimentationValue(sedimentationValue.value());
        report.setSedimentationValueSuffix(sedimentationValue.suffix());

        report = productionQualityCheckReportRepo.save(report);

        return formDataService.collectFormWithAnswer(report.getElementId(), report.getId());
    }

    public Map<String, Object> getQCResult(Long id) throws EntityNotFoundException {
        ProductionQualityCheckReport report = productionQualityCheckReportRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("QualityCheckService.report.notFound", null)));
        return Map.of(
                "result", formDataService.collectQCAnswer(report.getElementId(), report.getId())
        );
    }

    public ElementTemplateDTO getQCForm() throws InvalidArgumentException, EntityNotFoundException {
        return formDataService.getDynamicFormByElementType(ElementType.QUALITY_CHECK_SALES);
    }

    public List<ElementTemplateDTO> getQCReportByReferenceId(Long referenceId) {
        return getQCReportByReferenceId(referenceId, null, List.of());
    }

    public List<ElementTemplateDTO> getQCReportByReferenceId(Long referenceId, String shiftId, List<Long> productBagMappingIds) {
        List<ProductionQualityCheckReport> reports = fetchReportByReference(referenceId, shiftId, productBagMappingIds);
        return reports.stream()
                .map(report -> {
                    try {
                        ElementTemplateDTO elementTemplateDTO = formDataService.collectFormWithAnswer(report.getElementId(), report.getId());
                        elementTemplateDTO.setShiftId(shiftId);
                        elementTemplateDTO.setShift(report.getShift());
                        return elementTemplateDTO;
                    } catch (EntityNotFoundException e) {
                        log.error("Error fetching form for report id: {}", report.getId(), e);
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private List<ProductionQualityCheckReport> fetchReportByReference(Long referenceId, String shiftId, List<Long> productBagMappingIds) {
        if (!featureSource.isEnabled(FEATURE_SHIFT_PRODUCT_WISE_QC) || !StringUtils.hasLength(shiftId)) {
            return productionQualityCheckReportRepo.findAllByReferenceIdAndDeletedFalse(referenceId);
        }
        if (productBagMappingIds != null && !productBagMappingIds.isEmpty()) {
            String trimmedShiftId = shiftId.trim();
            List<ProductionQualityCheckReport> productScopedReports =
                    productionQualityCheckReportRepo.findAllByReferenceIdAndShiftIdAndProductBagMappingIdInAndDeletedFalse(
                            referenceId, trimmedShiftId, productBagMappingIds);
            List<ProductionQualityCheckReport> legacyReports =
                    productionQualityCheckReportRepo.findAllByReferenceIdAndShiftIdAndProductBagMappingIdIsNullAndDeletedFalse(
                            referenceId, trimmedShiftId);
            if (legacyReports.isEmpty()) {
                return productScopedReports;
            }
            if (productScopedReports.isEmpty()) {
                return legacyReports;
            }
            java.util.ArrayList<ProductionQualityCheckReport> mergedReports = new java.util.ArrayList<>(productScopedReports.size() + legacyReports.size());
            mergedReports.addAll(productScopedReports);
            mergedReports.addAll(legacyReports);
            return mergedReports;
        }
        return productionQualityCheckReportRepo.findAllByReferenceIdAndShiftIdAndDeletedFalse(referenceId, shiftId.trim());
    }

    private Optional<ProductionQualityCheckReport> findExistingShiftProductScopedReport(ProductionQualityCheckReport incoming, boolean featureEnabled) {
        if (!featureEnabled
                || incoming.getReferenceId() == null
                || !StringUtils.hasLength(incoming.getShiftId())
                || incoming.getProductBagMappingId() == null) {
            return Optional.empty();
        }
        return productionQualityCheckReportRepo.findByReferenceIdAndShiftIdAndProductBagMappingIdAndDeletedFalse(
                incoming.getReferenceId(),
                incoming.getShiftId().trim(),
                incoming.getProductBagMappingId()
        );
    }

    private ProductionQualityCheckReport mergeReport(ProductionQualityCheckReport existing, ProductionQualityCheckReport incoming) {
        existing.setReferenceId(incoming.getReferenceId());
        existing.setProcessBy(incoming.getProcessBy());
        existing.setElementId(incoming.getElementId());
        existing.setQualityCheckType(incoming.getQualityCheckType());
        existing.setStateAt(incoming.getStateAt());
        existing.setShiftId(incoming.getShiftId());
        existing.setShift(incoming.getShift());
        existing.setProductBagMappingId(incoming.getProductBagMappingId());
        return existing;
    }

    private void applyShiftScope(ProductionQualityCheckReport report) throws InvalidArgumentException {
        String resolvedShiftId = StringUtils.hasLength(report.getShiftId())
                ? report.getShiftId().trim()
                : resolveShiftIdFromCurrentTime();

        if (!StringUtils.hasLength(resolvedShiftId)) {
            return;
        }

        ShiftIdLog shiftLog = shiftIdLogRepo.findByShiftIdAndDeletedFalse(resolvedShiftId)
                .orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("global.shift.not.found", null)));

        report.setShiftId(resolvedShiftId);
        if (report.getShift() == null) {
            report.setShift(resolveShiftFromLog(shiftLog));
        }
    }

    private String resolveShiftIdFromCurrentTime() {
        ShiftProperties startShift = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(null);
        if (startShift == null || startShift.getFromHour() == null) {
            return null;
        }
        LocalDateTime normalizedTime = LocalDateTime.now().toLocalDate().atTime(startShift.getFromHour()).minusSeconds(1);
        return shiftIdLogRepo.findShiftLogByTime(normalizedTime).map(ShiftIdLog::getShiftId).orElse(null);
    }

    private Shift resolveShiftFromLog(ShiftIdLog shiftIdLog) {
        List<ShiftProperties> configuredShifts = shiftPropertiesRepo.findAllByDeletedFalse();
        if (configuredShifts.isEmpty() || shiftIdLog.getStartTime() == null) {
            return null;
        }
        LocalTime reportTime = shiftIdLog.getStartTime().toLocalTime();
        return configuredShifts.stream()
                .filter(shiftProperties -> isInShiftWindow(reportTime, shiftProperties.getFromHour(), shiftProperties.getToHour()))
                .map(ShiftProperties::getShift)
                .findFirst()
                .orElse(null);
    }

    private boolean isInShiftWindow(LocalTime reportTime, LocalTime fromHour, LocalTime toHour) {
        if (reportTime == null || fromHour == null || toHour == null) {
            return false;
        }
        if (fromHour.equals(toHour)) {
            return true;
        }
        if (fromHour.isBefore(toHour)) {
            return !reportTime.isBefore(fromHour) && reportTime.isBefore(toHour);
        }
        return !reportTime.isBefore(fromHour) || reportTime.isBefore(toHour);
    }

    private DeclareFieldValue getClaimFieldValue(String accessKey, List<UserAnswerDTO> userAnswerList) {
        for (UserAnswerDTO userAnswer : userAnswerList) {
            if (StringUtils.hasLength(userAnswer.getAccessKey()) && userAnswer.getAccessKey().equalsIgnoreCase(accessKey)) {
                try {
                    Questions question = questionsRepo.findById(userAnswer.getQuestionId()).orElse(Questions.builder().formSuffix(FormSuffix.NONE).build());
                    return new DeclareFieldValue(new BigDecimal(userAnswer.getAnswer()), question.getFormSuffix());
                } catch (NumberFormatException e) {
                    log.error("Error while parsing value", e);
                }
            }
        }
        return new DeclareFieldValue(BigDecimal.ZERO, FormSuffix.NONE);
    }

    private Object getClaimFieldValueInObject(String accessKey, List<UserAnswerDTO> userAnswerList, Class<?> clazz) {
        for (UserAnswerDTO userAnswer : userAnswerList) {
            if (StringUtils.hasLength(userAnswer.getAccessKey()) && userAnswer.getAccessKey().equalsIgnoreCase(accessKey)) {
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

    private record DeclareFieldValue(BigDecimal value, FormSuffix suffix) {
    }
}
