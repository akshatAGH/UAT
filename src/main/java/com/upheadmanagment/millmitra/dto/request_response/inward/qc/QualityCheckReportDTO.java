/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward.qc;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QualityCheckReportDTO extends BaseDTO {
    private Long saudaId;
    private Long shipmentId;
    private Long processBy;
    private Long batchNumber;
    private Long elementId;
    private boolean claim;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal claimAmount;

    @JsonInclude(value = ALWAYS)
    private String moisture;
    private String moistureLimit;

    @JsonInclude(value = ALWAYS)
    private String hectorLiter;
    private String hectorLiterLimit;

    @JsonInclude(value = ALWAYS)
    private String refraction;
    private String refractionLimit;

    private String gluten;
    private String glutenLimit;
    private String glutenType;

    private Long purchaseOrderId;
    private Long referenceId;
    private Long productBagMappingId;
    private String shiftId;
    @JsonAlias("shiftType")
    private Shift shift;

    private String sedimentationValue;
    private String sedimentationValueLimit;

    @JsonInclude(value = JsonInclude.Include.NON_NULL)
    private String status;

    /**
     * Dynamic QC field values keyed by {@code QualityCardView.viewElement}.
     * Populated when {@code feature.purchase_qc.dynamic_value.enabled} is true.
     * Serialised as flat top-level JSON properties (same level as moisture, gluten …).
     */
    @JsonIgnore
    private Map<String, String> dynamicValues;

    /**
     * @return dynamic QC values as flat top-level JSON properties.
     */
    @JsonAnyGetter
    @JsonInclude(value = JsonInclude.Include.NON_EMPTY)
    public Map<String, String> getDynamicValuesFlat() {
        return dynamicValues;
    }
}
