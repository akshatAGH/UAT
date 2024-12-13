package com.upheadmanagment.millmitra.dto;


import com.upheadmanagment.millmitra.enums.SaudaStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class SaudaBookDTO extends BaseDTO{


    private String saudaId;

    private Long bhaavId;
    private Long merchantId;
    private Long validateBy;
    private Long truck;
    private BigDecimal price;
    private LocalDateTime expectedDeliveryDate;
    private String state;
    private SaudaStatus status;
}
