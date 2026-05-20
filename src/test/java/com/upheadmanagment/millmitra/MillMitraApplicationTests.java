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

    @Autowired
    private com.upheadmanagment.millmitra.repository.setting.MillRepo millRepo;
    @Autowired
    private com.upheadmanagment.millmitra.service.dashboard.PurchaseService purchaseService;
    @Autowired
    private com.upheadmanagment.millmitra.service.dashboard.SalesDashboardService salesDashboardService;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Test
    void testDashboards() {
        System.out.println("=== TABLE COUNTS ===");
        String[] tables = {
            "mill", "sauda_book", "inbound_details", "stock_statement", 
            "small_packing", "quality-check-report", "shipment", 
            "dispatch_delivery", "delivery_log", "dispatch_products_record"
        };
        for (String table : tables) {
            try {
                Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `" + table + "`", Integer.class);
                System.out.println("Table `" + table + "`: count = " + count);
            } catch (Exception e) {
                System.out.println("Table `" + table + "`: ERROR " + e.getMessage());
            }
        }
    }

    @Test
    void contextLoads() {
    }

}
