/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.ElementTemplateDTO;
import com.upheadmanagment.millmitra.dto.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.dto.QualityCheckMarginValuesDTO;
import com.upheadmanagment.millmitra.dto.UserAnswerDTO;
import com.upheadmanagment.millmitra.entity.QualityCheckMarginValues;
import com.upheadmanagment.millmitra.entity.QualityCheckReport;
import com.upheadmanagment.millmitra.enums.ElementType;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.QualityCheckMarginValuesRepo;
import com.upheadmanagment.millmitra.repository.QualityCheckReportRepo;
import com.upheadmanagment.millmitra.repository.InwardWeightRepo;
import com.upheadmanagment.millmitra.repository.UserAnswersRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
public class QCService {
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private FormDataService formDataService;
    @Autowired
    private UserAnswersRepo userAnswersRepo;
    @Autowired
    private QualityCheckMarginValuesRepo qualityCheckMarginValuesRepo;
    @Autowired
    private InwardWeightRepo inwardWeightRepo;


    public ElementTemplateDTO saveQualityReportAnswer(QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException {
        BigDecimal moisture = getClaimFieldValue("moisture", qcFieldValuesDTO.getUserAnswers());
        BigDecimal hectorLiter = getClaimFieldValue("hectorLiter", qcFieldValuesDTO.getUserAnswers());
        BigDecimal refraction = getClaimFieldValue("refraction", qcFieldValuesDTO.getUserAnswers());
        boolean isMoistureClaim = qualityCheckMarginValuesRepo.findByAccessKey("moisture").map(entity -> entity.isUpperLimit()
                ? entity.getMergingValue().compareTo(moisture) < 0
                : entity.getMergingValue().compareTo(moisture) > 0).orElse(false);

        boolean isHectorLiterClaim = qualityCheckMarginValuesRepo.findByAccessKey("hectorLiter").map(entity -> entity.isUpperLimit()
                ? entity.getMergingValue().compareTo(hectorLiter) < 0
                : entity.getMergingValue().compareTo(hectorLiter) > 0).orElse(false);

        boolean isRefractionClaim = qualityCheckMarginValuesRepo.findByAccessKey("refraction").map(entity -> entity.isUpperLimit()
                ? entity.getMergingValue().compareTo(refraction) < 0
                : entity.getMergingValue().compareTo(refraction) > 0).orElse(false);

        QualityCheckReport qualityCheckReport = modelMapper.map(qcFieldValuesDTO.getQualityCheckReport(), QualityCheckReport.class);
        qualityCheckReport.setMoisture(moisture);
        qualityCheckReport.setHectorLiter(hectorLiter);
        qualityCheckReport.setRefraction(refraction);
        qualityCheckReport.setClaim(isMoistureClaim || isHectorLiterClaim || isRefractionClaim);
        qualityCheckReportRepo.save(qualityCheckReport);

        formDataService.saveUserAnswerForQC(qcFieldValuesDTO.getUserAnswers(), qualityCheckReport.getId(), qualityCheckReport.getElementId());
        return formDataService.collectFormWithAnswer(qualityCheckReport.getElementId(), qualityCheckReport.getId());
    }

    public ElementTemplateDTO getQCForm() throws InvalidArgumentException, EntityNotFoundException {
        return formDataService.getFromByElementType(ElementType.QUALITY_CHECK_PURCHASE);
    }

    public QualityCheckMarginValuesDTO createQualityCheckMarginValues(QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) {
        return modelMapper.map(qualityCheckMarginValuesRepo.save(modelMapper.map(qualityCheckMarginValuesDTO, QualityCheckMarginValues.class)), QualityCheckMarginValuesDTO.class);
    }

    public List<QualityCheckMarginValuesDTO> getAllQualityCheckMarginValues() {
        return qualityCheckMarginValuesRepo.findAll().stream().map(entity -> modelMapper.map(entity, QualityCheckMarginValuesDTO.class)).toList();
    }

    private BigDecimal getClaimFieldValue(String accessKey, List<UserAnswerDTO> userAnswerList) {
        BigDecimal claimAmount = BigDecimal.ZERO;
        for (UserAnswerDTO userAnswer : userAnswerList) {
            if (userAnswer.getAccessKey().equalsIgnoreCase(accessKey)) {
                try {
                    return BigDecimal.valueOf(Double.parseDouble(userAnswer.getAnswer()));
                } catch (NumberFormatException e) {
                    log.error("Error while parsing claim amount", e);
                }
            }
        }
        return claimAmount;
    }

    private BigDecimal claimCalculation(BigDecimal netWeightReceived, BigDecimal deductionPercentage, BigDecimal purchaseRatePerKg) {
        if (netWeightReceived == null || deductionPercentage == null || purchaseRatePerKg == null) {
            throw new IllegalArgumentException("Input values cannot be null");
        }
        BigDecimal moistureDeduction = netWeightReceived.multiply(deductionPercentage).divide(BigDecimal.valueOf(100));
        BigDecimal claimAmount = moistureDeduction.multiply(purchaseRatePerKg);
        return claimAmount.setScale(2, BigDecimal.ROUND_HALF_UP);
    }
}
