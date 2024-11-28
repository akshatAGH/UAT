package com.upheadmanagment.millmitra.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class TransactionDataDTO extends BaseDTO{

    private Long merchantId;
}
