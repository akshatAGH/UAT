package com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import lombok.*;

import java.util.List;

/**
 * DTO for User Visit Response
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserVisitResponse extends BaseDTO {

    UserDTO user;
    List<VisitResponse> visits;
}
