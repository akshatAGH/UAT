package com.upheadmanagment.millmitra.dto;

import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class StateDTO extends BaseDTO{

    private  String stateName;
    private String stateNameHindi;
}
