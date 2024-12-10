package com.upheadmanagment.millmitra.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StateDTO extends BaseDTO{

    private  String stateName;
    private String stateNameHindi;
}
