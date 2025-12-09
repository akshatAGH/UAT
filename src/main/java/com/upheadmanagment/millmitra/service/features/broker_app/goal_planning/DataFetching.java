/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductsRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * DataFetching
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DataFetching extends BaseService {

    private final UserRepo userRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final ProductsRepo productsRepo;


}
