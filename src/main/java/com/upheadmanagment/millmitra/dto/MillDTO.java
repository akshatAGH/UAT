package com.upheadmanagment.millmitra.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MillDTO extends  BaseDTO{

    private String millName;
    private String millAddress;
    private String millCity;
    private String millState;
}
