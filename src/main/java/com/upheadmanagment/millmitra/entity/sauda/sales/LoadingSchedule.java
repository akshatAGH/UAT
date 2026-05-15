package com.upheadmanagment.millmitra.entity.sauda.sales;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "loading_schedule")
@DynamicUpdate
@Audited
public class LoadingSchedule extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sauda_id", nullable = false)
    private Long saudaId;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDateTime scheduledDate;

    @Column(name = "quantity", nullable = false)
    private BigDecimal quantity;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Builder.Default
    @Column(name = "status")
    private String status = "PENDING"; // PENDING, CHALLANED, CANCELLED
}
