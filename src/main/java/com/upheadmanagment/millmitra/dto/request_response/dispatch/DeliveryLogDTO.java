/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.dispatch;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class DeliveryLogDTO extends BaseDTO {
    private Long dispatchDeliveryId;
    private List<DispatchProductsRecordDTO> dispatchProducts;
    private String truckName;
    private String transporterName;
    //    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss", timezone = "Asia/Kolkata")
    private String inTime;
    //    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss", timezone = "Asia/Kolkata")
    private String outTime;

    /**
     * POD (Proof of Delivery) image URL - can be uploaded after delivery
     */
    private String podImageUrl;
}
