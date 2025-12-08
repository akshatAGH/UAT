/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward.receipt;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.purchase.ReceiptType;
import lombok.*;

/**
 * ReceiptInformationDTO
 *
 * @author SUNIT MAL
 * @since 24-10-25
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReceiptInformationDTO extends BaseDTO {
    private ReceiptType receiptType;
    private String companyName;
    private String dispatchFrom;
    private String corpOffice;
    private String fssaiNumber;
    private String gstinUin;
    private String stateName;
    private String stateCode;
    private String email;
    private String paymentSequence;
}
