/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.repository.ProductBhaavBookRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProductBhaavBookService {
    @Autowired
    private ProductBhaavBookRepo productBhaavBookRepo;

    public ProductBhaavBookDTO createProductBhaavBook(ProductBhaavBookDTO productBhaavBookDTO) {
        return null;
    }
}
