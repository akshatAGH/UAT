/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production.qc;

import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.qc.ProductionQCRecord;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.ElementTemplateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.UserAnswerDTO;
import com.upheadmanagment.millmitra.entity.production.qc.ProductionQualityCheckReport;
import com.upheadmanagment.millmitra.entity.settings.dynamic_form.Questions;
import com.upheadmanagment.millmitra.enums.purchase.form.ElementType;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.production.ProductionQualityCheckReportRepo;
import com.upheadmanagment.millmitra.repository.setting.QuestionsRepo;
import com.upheadmanagment.millmitra.service.inward.qc.FormDataService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ProductionQualityCheckService {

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
    public ElementTemplateDTO saveQualityReportAnswer(QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException {
        ProductionQualityCheckReport report = modelMapper.map(qcFieldValuesDTO.getQualityCheckReport(), ProductionQualityCheckReport.class);

        report = productionQualityCheckReportRepo.save(report);

        List<UserAnswerDTO> userAnswer = formDataService.saveUserAnswerForQC(qcFieldValuesDTO.getUserAnswers(), report.getId(), report.getElementId());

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
        List<ProductionQualityCheckReport> reports = productionQualityCheckReportRepo.findAllByReferenceIdAndDeletedFalse(referenceId);
        return reports.stream()
                .map(report -> {
                    try {
                        return formDataService.collectFormWithAnswer(report.getElementId(), report.getId());
                    } catch (EntityNotFoundException e) {
                        log.error("Error fetching form for report id: {}", report.getId(), e);
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private DeclareFieldValue getClaimFieldValue(String accessKey, List<UserAnswerDTO> userAnswerList) {
        for (UserAnswerDTO userAnswer : userAnswerList) {
            if (userAnswer.getAccessKey().equalsIgnoreCase(accessKey)) {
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

    private record DeclareFieldValue(BigDecimal value, FormSuffix suffix) {
    }
}
