/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.repository.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.repository.SmallPackingRepo;
import com.upheadmanagment.millmitra.repository.TotalSmallPackingRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SmallPackingService {

    @Autowired
    private SmallPackingRepo smallPackingRepo;
    @Autowired
    private TotalSmallPackingRepo totalSmallPackingRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ProductsRepo productsRepo;


}
