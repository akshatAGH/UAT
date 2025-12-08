package com.upheadmanagment.millmitra.dto.helper;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.dto.request_response.setting.ReportDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GroupedReportDTO {
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "Asia/Kolkata")
    private LocalDate date;
    private List<ReportDTO> information;
}
