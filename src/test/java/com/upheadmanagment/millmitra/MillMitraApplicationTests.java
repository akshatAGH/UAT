/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra;

import com.upheadmanagment.millmitra.entity.helper.QCDynamicField;
import com.upheadmanagment.millmitra.entity.inward.qc.QualityCheckReport;
import com.upheadmanagment.millmitra.repository.inward.QualityCheckReportRepo;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.Map;

@SpringBootTest
@Slf4j
class MillMitraApplicationTests {

//    @Autowired
//    private QualityCheckReportRepo qualityCheckReportRepo;

    @Test
    void contextLoads() {

//        QualityCheckReport qualityCheckReport = QualityCheckReport.builder()
//                .qcDynamicFields(
//                        Map.of(
//                                "test", new QCDynamicField(
//                                        "%", BigDecimal.TEN
//                                )
//                        )
//                )
//                .build();
//
//        qualityCheckReportRepo.save(qualityCheckReport);

    }

}
