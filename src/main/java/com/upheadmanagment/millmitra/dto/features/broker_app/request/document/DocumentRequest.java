package com.upheadmanagment.millmitra.dto.features.broker_app.request.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DocumentRequest {

    Long id;
    String name;
    String url;
}
