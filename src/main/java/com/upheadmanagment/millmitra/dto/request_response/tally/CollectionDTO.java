/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.tally;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CollectionDTO extends BaseDTO {
    private Long id;
    private String partyName;
    private Double amount;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate collectionDate;
    private String paymentMode; // CASH, BANK, UPI
    private String reference; // txn id, cheque no etc.
    private String remarks;
}
