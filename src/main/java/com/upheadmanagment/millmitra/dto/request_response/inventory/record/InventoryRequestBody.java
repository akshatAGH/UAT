/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory.record;

import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryRequestDTO;

import java.util.List;

public record InventoryRequestBody(
        List<InventoryRequestDTO> inventoryRequestDTO,
        List<Long> mills,
        boolean urgent,
        String purpose,
        String requisitionID,
        String department,
        String employeeName,
        Long millId
) {
}
