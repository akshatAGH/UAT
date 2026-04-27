package com.upheadmanagment.millmitra.entity.settings.purchase;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

/**
 * QualityCardView
 *
 * @author SUNIT MAL
 * @since 15-04-26
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "quality_card_view")
@DynamicUpdate
@Audited
public class QualityCardView extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String viewElement;
}
