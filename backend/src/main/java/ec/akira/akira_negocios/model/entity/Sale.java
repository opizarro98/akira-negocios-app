package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.StatusSaleEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "sale")
public class Sale extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sale_id")
    @Comment("Identificador de la venta")
    private Long saleId;

    @Column(name = "date", nullable = false)
    @Comment("Fecha y hora de la venta")
    private LocalDateTime date;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    @Comment("Suma de los subtotales sin IVA, ya con descuentos")
    private BigDecimal subtotal;

    @Column(name = "discount_total", nullable = false, precision = 12, scale = 2)
    @Comment("Total de descuentos aplicados")
    private BigDecimal discountTotal;

    @Column(name = "tax_total", nullable = false, precision = 12, scale = 2)
    @Comment("Total de IVA")
    private BigDecimal taxTotal;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    @Comment("Total a pagar (subtotal + IVA)")
    private BigDecimal total;

    @Column(name = "remarks", length = 500)
    @Comment("Observaciones de la venta")
    private String remarks;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Comment("Forma de la venta (PAID = contado, CREDIT = credito)")
    private StatusSaleEnum status;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleDetail> saleDetails = new ArrayList<>();

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SalePayment> salePayments = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    @Comment("Cliente; nulo = consumidor final")
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @Comment("Usuario que registro la venta")
    private User user;

    @Column(name = "cash_received", precision = 12, scale = 2)
    @Comment("Efectivo entregado por el cliente")
    private BigDecimal cashReceived;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cash_session_id")
    @Comment("Turno de caja con el que se cobro la venta")
    private CashSession cashSession;

    @Column(name = "voided_at")
    @Comment("Fecha y hora de anulacion")
    private LocalDateTime voidedAt;

    @Column(name = "voided_by", length = 50)
    @Comment("Usuario que anulo la venta")
    private String voidedBy;

    @Column(name = "void_reason", length = 255)
    @Comment("Motivo de la anulacion")
    private String voidReason;
}
