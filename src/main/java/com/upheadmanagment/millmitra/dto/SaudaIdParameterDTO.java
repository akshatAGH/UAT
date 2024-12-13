package com.upheadmanagment.millmitra.dto;

import com.upheadmanagment.millmitra.enums.Separator;
import com.upheadmanagment.millmitra.enums.SuffixFiledType;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class SaudaIdParameterDTO extends BaseDTO{

    private String prefix;
    private SuffixFiledType randomValue;
    private SuffixFiledType suffix;
    private Separator separator;
    private Long suffixLength;
    private Long valueLength;
}
