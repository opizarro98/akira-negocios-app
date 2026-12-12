package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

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
    @Comment("Fecha del pago")
    private LocalDate date;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_account_id")
    @Comment("Cuenta de origen; nula cuando el pago es en efectivo")
    private BankAccount bankAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;
}
