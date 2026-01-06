package com.upheadmanagment.millmitra.dto.features.broker_app.response.document;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DocumentResponse {

    Long id;
    String name;
    String url;
}
