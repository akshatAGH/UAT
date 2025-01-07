/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ElementTemplateDTO;
import com.upheadmanagment.millmitra.enums.ElementType;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DispatchService {
    @Autowired
    private FormDataService formDataService;

    public ElementTemplateDTO getPurchaseForm() throws InvalidArgumentException, EntityNotFoundException {
        return formDataService.getDynamicFormByElementType(ElementType.PURCHASE_ORDER);
    }
}
