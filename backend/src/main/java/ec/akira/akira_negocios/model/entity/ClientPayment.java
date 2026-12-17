package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Abono de un cliente a una deuda, cobrado con la caja abierta de un usuario. */
@Getter
@Setter
@Entity
@Table(name = "client_payment")
public class ClientPayment extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "client_payment_id")
    @Comment("Identificador del abono")
    private Long clientPaymentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_debt_id", nullable = false)
    @Comment("Deuda a la que se abona")
    private ClientDebt clientDebt;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    @Comment("Monto abonado")
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    @Comment("Forma de pago (EFECTIVO, TARJETA, TRANSFERENCIA, QR)")
    private PaymentMethodEnum paymentMethod;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_account_id")
    @Comment("Cuenta de la empresa que recibe una transferencia")
    private BankAccount bankAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cash_session_id", nullable = false)
    @Comment("Turno de caja con el que se cobro el abono")
    private CashSession cashSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @Comment("Usuario que cobro el abono")
    private User user;

    @Column(name = "date", nullable = false)
    @Comment("Fecha y hora del abono")
    private LocalDateTime date;

    @Column(name = "notes", length = 255)
    @Comment("Observaciones")
    private String notes;
}
