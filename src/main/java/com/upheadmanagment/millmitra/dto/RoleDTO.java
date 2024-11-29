package com.upheadmanagment.millmitra.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class RoleDTO extends BaseDTO {

    private String roleName;
}