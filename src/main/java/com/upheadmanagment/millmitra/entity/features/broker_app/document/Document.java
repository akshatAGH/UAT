package com.upheadmanagment.millmitra.entity.features.broker_app.document;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Document - Entity for storing broker app documents.
 *
 * @author AKSHAT GARG
 * @since 06-01-26
 */
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class Document extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    String name;
    String url;
}
