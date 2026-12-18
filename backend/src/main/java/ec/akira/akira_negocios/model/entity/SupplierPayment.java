package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Pago a un proveedor por una compra. Si fue en efectivo de la caja, guarda el turno. */
@Getter
@Setter
@Entity
@Table(name = "supplier_payment")
public class SupplierPayment extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "supplier_payment_id")
    @Comment("Identificador del pago al proveedor")
    private Long supplierPaymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    @Comment("Metodo de pago")
    private PaymentMethodEnum paymentMethod;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    @Comment("Monto pagado al proveedor")
    private BigDecimal amount;

    @Column(name = "date", nullable = false)
    @Comment("Fecha y hora del pago")
    private LocalDateTime date;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_account_id")
    @Comment("Cuenta de la empresa de donde sale el pago; nula en efectivo")
    private BankAccount bankAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    @Comment("Compra que se paga")
    private Purchase purchase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @Comment("Usuario que registro el pago")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cash_session_id")
    @Comment("Turno de caja del que salio el efectivo (si se pago desde la caja)")
    private CashSession cashSession;

    @Column(name = "notes", length = 255)
    @Comment("Observaciones")
    private String notes;
}
