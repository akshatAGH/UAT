/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */


package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InventoryLogDTO extends BaseDTO {
    private InventoryDTO inventory;

    private String type;

    private String status;

    private String groupId;
}

