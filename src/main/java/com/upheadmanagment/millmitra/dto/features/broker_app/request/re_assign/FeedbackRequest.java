package com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.features.RevisitReason;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeedbackRequest extends BaseDTO {
    private Long id;
    private Long visitId;
    private Integer visitRating;
    private String feedbackNotes;
    private String imageUrl;
    private RevisitReason revisitReason;
}
