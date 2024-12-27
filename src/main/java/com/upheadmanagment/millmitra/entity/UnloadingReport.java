package com.upheadmanagment.millmitra.entity;


import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class UnloadingReport extends BaseEntity{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Primary key auto-generate hoti hai
    private Long id;

    private String juteQuality1;
    private String juteQuality2;
    private String juteQuality3;
    private String dankiDamage;
    private String reza;
    private String mixedBags;
    private String totalBags;

}
