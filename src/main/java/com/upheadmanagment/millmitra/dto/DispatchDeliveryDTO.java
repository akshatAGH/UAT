/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.upheadmanagment.millmitra.enums.DispatchStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class DispatchDeliveryDTO extends BaseDTO {
    private Long transporterId;
    private Long productSaudaResponseId;

    private String dispatchLocation;
    private LocalDateTime dispatchDate;

    private DispatchStatus status;

    private ProductSaudaResponseDTO productSaudaResponse;

    private TransportDTO transporter;
    private List<DeliveryLogDTO> deliveryLog;

    private String productName;
}
