/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO representing a single price-change event on a committed SaudaBook.
 *
 * @author SUNIT MAL
 * @since 08-05-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SaudaPriceHistoryDTO extends BaseDTO {

    private Long saudaBookId;

    private String saudaId;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal oldPrice;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal newPrice;

    /** User who made the price change (resolved from changedBy ID). */
    private UserDTO changedByUser;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime changedAt;

    /** Optional free-text reason/note supplied by the editor. */
    private String remarks;
}

