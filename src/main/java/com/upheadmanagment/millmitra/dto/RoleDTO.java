package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class RoleDTO extends BaseDTO {

    private String roleName;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> permissionId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<PermissionDTO> permissionDTOList;
}