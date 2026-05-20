package com.upheadmanagment.millmitra.entity.challan;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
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
@Table(name = "delivery_challan")
@DynamicUpdate
@Audited
public class DeliveryChallan extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "challan_number", unique = true, nullable = false)
    private String challanNumber;

    @Column(name = "sauda_id", nullable = false)
    private Long saudaId;

    @Column(name = "sauda_number")
    private String saudaNumber;

    @Column(name = "mill_id")
    private Long millId;

    @Column(name = "challan_date")
    private LocalDateTime challanDate;

    @Column(name = "total_quantity")
    private BigDecimal totalQuantity;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "global_quantity")
    private BigDecimal globalQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, columnDefinition = "varchar(20)")
    private DispatchStatus status;

    @Column(name = "notified_to_dispatcher")
    private Boolean notifiedToDispatcher;

    @Column(name = "dispatcher_notified_at")
    private LocalDateTime dispatcherNotifiedAt;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "loading_schedule_id")
    private Long loadingScheduleId;
}
