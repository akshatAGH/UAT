/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

<<<<<<<< HEAD:src/main/java/com/upheadmanagment/millmitra/dto/request_response/dispatch/MinimalDispatchDeliveryDTO.java
package com.upheadmanagment.millmitra.dto.request_response.dispatch;
========
package com.upheadmanagment.millmitra.dto.request_response.tally;
>>>>>>>> cb03de97fa46e751b87d24bf85fbf36e1b0c14aa:src/main/java/com/upheadmanagment/millmitra/dto/request_response/tally/TallySalesRequest.java

import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MinimalDispatchDeliveryDTO {
    private LocalDateTime dispatchDate;
    private DispatchStatus status;
    private String customerName;
    private String brokerName;
}
