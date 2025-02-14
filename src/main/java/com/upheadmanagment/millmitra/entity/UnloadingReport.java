package com.upheadmanagment.millmitra.entity;


import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class UnloadingReport extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long shipmentId;

    private Long juteQuality1;
    private Long juteQuality2;
    private Long juteQuality3;
    private Long dankiDamage;
    private Long reza;
    private Long mixedBags;
    private Long plasticBags;
    private Long totalBags;

    private BigDecimal dankiDamageAcceptedAmount;
    private BigDecimal rezaAcceptedAmount;
    private BigDecimal mixedBagsAcceptedAmount;
    private BigDecimal plasticBagsAcceptedAmount;
    private BigDecimal acceptedAmount;
}
