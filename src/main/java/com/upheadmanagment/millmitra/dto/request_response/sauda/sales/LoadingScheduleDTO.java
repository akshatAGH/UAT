package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoadingScheduleDTO extends BaseDTO {
    private Long id;
    private Long saudaId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledDate;
    private BigDecimal quantity;
    private String remarks;
    private String status;
}
