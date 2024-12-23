/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.entity.QualityCheckReport;
import com.upheadmanagment.millmitra.entity.UserAnswers;
import com.upheadmanagment.millmitra.repository.QualityCheckReportRepo;
import com.upheadmanagment.millmitra.repository.UserAnswersRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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

    public void saveQualityReportAnswer(QCFieldValuesDTO qcFieldValuesDTO) {
        QualityCheckReport qualityCheckReport = qualityCheckReportRepo.save(modelMapper.map(qcFieldValuesDTO.getQualityCheckReport(), QualityCheckReport.class));
        formDataService.saveUserAnswer(qcFieldValuesDTO.getUserAnswers(), qualityCheckReport.getId(), qualityCheckReport.getElementId());
        List<UserAnswers> allUserAnswers = userAnswersRepo.findAllByAnswerMappingId(qualityCheckReport.getId());
    }
}
