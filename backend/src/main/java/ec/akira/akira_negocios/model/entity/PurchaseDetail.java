package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Linea de una compra. */
@Getter
@Setter
@Entity
@Table(name = "purchase_detail")
public class PurchaseDetail extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "purchase_detail_id")
    @Comment("Identificador de la linea")
    private Long purchaseDetailId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    @Comment("Compra a la que pertenece")
    private Purchase purchase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @Comment("Producto comprado")
    private Product product;

    @Column(name = "quantity", nullable = false)
    @Comment("Unidades que ingresan")
    private int quantity;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    @Comment("Costo unitario sin IVA")
    private BigDecimal unitCost;

    @Column(name = "previous_cost", precision = 12, scale = 2)
    @Comment("Precio de compra que tenia el producto antes de esta compra")
    private BigDecimal previousCost;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    @Comment("Tarifa de IVA de la linea en porcentaje")
    private BigDecimal taxRate;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    @Comment("Cantidad por costo, sin IVA")
    private BigDecimal subtotal;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    @Comment("IVA de la linea")
    private BigDecimal taxAmount;
}
