package com.upheadmanagment.millmitra.dto;

import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MillDTO extends  BaseDTO{

    private String millName;
    private String millAddress;
    private String millCity;
    private String millState;
}
