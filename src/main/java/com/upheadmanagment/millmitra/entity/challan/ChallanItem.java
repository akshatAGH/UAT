package com.upheadmanagment.millmitra.entity.challan;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "challan_item")
@DynamicUpdate
@Audited
public class ChallanItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_challan_id", nullable = false)
    private DeliveryChallan deliveryChallan;

    @Column(name = "sauda_item_id", nullable = false)
    private Long saudaItemId;

    @Column(name = "product_name")
    private String productName;

    @Column(name = "unit_price")
    private BigDecimal unitPrice;

    @Column(name = "quantity_to_dispatch", nullable = false)
    private BigDecimal quantityToDispatch;

    /** Auto-calculated from {@code quantityToDispatch} (Quintal) via SalesSaudaHelper. */
    @Column(name = "quantity_to_dispatch_in_bags")
    private BigDecimal quantityToDispatchInBags;

    @Column(name = "actual_delivered_quantity")
    private BigDecimal actualDeliveredQuantity;
}
