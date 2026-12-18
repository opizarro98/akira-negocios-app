package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.StatusPurchaseEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Compra a proveedor: la factura que ingresa mercaderia a una sucursal. */
@Getter
@Setter
@Entity
@Table(name = "purchase")
public class Purchase extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "purchase_id")
    @Comment("Identificador de la compra")
    private Long purchaseId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    @Comment("Proveedor que factura")
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    @Comment("Sucursal donde ingresa la mercaderia")
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @Comment("Usuario que registro la compra")
    private User user;

    @Column(name = "invoice_number", length = 50)
    @Comment("Numero de la factura del proveedor (001-001-000000123)")
    private String invoiceNumber;

    @Column(name = "invoice_date", nullable = false)
    @Comment("Fecha de la factura")
    private LocalDate invoiceDate;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    @Comment("Suma de las lineas sin IVA")
    private BigDecimal subtotal;

    @Column(name = "tax_total", nullable = false, precision = 12, scale = 2)
    @Comment("IVA de la compra")
    private BigDecimal taxTotal;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    @Comment("Total de la factura")
    private BigDecimal total;

    @Column(name = "pending_amount", nullable = false, precision = 12, scale = 2)
    @Comment("Saldo por pagar al proveedor")
    private BigDecimal pendingAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    @Comment("Estado del pago (PAGADA, PENDIENTE)")
    private StatusPurchaseEnum status;

    @Column(name = "due_date")
    @Comment("Fecha de vencimiento del pago (compras a credito)")
    private LocalDate dueDate;

    @Column(name = "remarks", length = 500)
    @Comment("Observaciones")
    private String remarks;

    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("purchaseDetailId asc")
    private List<PurchaseDetail> details = new ArrayList<>();
}
