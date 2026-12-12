package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "sale_detail")
public class SaleDetail extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sale_detail_id")
    @Comment("Identificador del detalle de la venta")
    private Long saleDetailId;

    @Column(name = "quantity", nullable = false)
    @Comment("Cantidad vendida")
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    @Comment("Precio unitario sin IVA")
    private BigDecimal unitPrice;

    @Column(name = "discount", nullable = false, precision = 12, scale = 2)
    @Comment("Descuento de la linea")
    private BigDecimal discount;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    @Comment("Cantidad x precio - descuento, sin IVA")
    private BigDecimal subtotal;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    @Comment("Tarifa de IVA aplicada a la linea en porcentaje")
    private BigDecimal taxRate;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    @Comment("Valor de IVA de la linea")
    private BigDecimal taxAmount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
}
