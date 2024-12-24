/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.service.InwardWeightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mill-mitra/inbounding-weights")
public class InwardWeightController {
    @Autowired
    private InwardWeightService inwardWeightService;

    // Create InwardWeight ---------------------------------------

    // Get All InwardWeights ---------------------------------------
    // Update InwardWeight ---------------------------------------
    // Delete InwardWeight ---------------------------------------
}
