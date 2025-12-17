package com.upheadmanagment.millmitra.entity.features.contactmanagement;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "retailer")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class Retailer extends BaseEntity {

    @Id
    private Long id;

    @MapsId
    @OneToOne
    @JoinColumn(name = "id")
    private Party party;
}
