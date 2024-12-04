package com.upheadmanagment.millmitra.dto;

import com.upheadmanagment.millmitra.enums.WeightType;
import lombok.*;


import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class ShipmentWeightDTO extends BaseDTO{

    private Long shipmentId;
    private WeightType shipmentWeightType;
    private LocalDateTime weightTime;
}
