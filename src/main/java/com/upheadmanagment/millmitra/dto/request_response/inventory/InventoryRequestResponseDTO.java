/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

//@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class InventoryRequestResponseDTO{
    private String purpose;
    private String forWhom;
    private boolean urgent;
    
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> millIds;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<MillDTO> mills;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime latestTimeStamp;
    private String requisitionID;
    private InventoryEnums.StockType type;
    private InventoryEnums.ApprovalStatus requestStatus;
    private List<InventoryRequestDTO> inventoryList;
    private String employeeName;
    private String department;
}
