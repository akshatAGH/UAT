package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class RequisitionIdParameterDTO extends BaseDTO {

    private String prefix;
    private SuffixFiledType randomValue;
    private SuffixFiledType suffix;
    private Separator fieldSeparator;
    private Long suffixLength;
    private Long valueLength;
    private String lastSuffixSequence;

}
