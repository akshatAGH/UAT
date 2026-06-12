package com.upheadmanagment.millmitra.dto.features.broker_app.response.expense;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.enums.features.ExpenseStatus;
import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import com.upheadmanagment.millmitra.enums.features.ModeOfTravel;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExpenseResponse extends BaseDTO {
    private Long id;
    private Long userId;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate expenseDate;
    private ExpenseType expenseType;
    private ExpenseStatus expenseStatus;
    private BigDecimal amount;
    private String remarks;
    private String imageUrl;
    private ModeOfTravel modeOfTravel;
    private Integer kms;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UserDTO user;
    private RoutesResponse route;
}
