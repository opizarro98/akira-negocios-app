package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "client_debt")
public class ClientDebt extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "client_debt_id")
    @Comment("Identificador de la deuda del cliente")
    private Long clientDebtId;

    @Column(name = "original_amount", nullable = false, precision = 12, scale = 2)
    @Comment("Monto de la deuda al crearse")
    private BigDecimal originalAmount;

    @Column(name = "pending_amount", nullable = false, precision = 12, scale = 2)
    @Comment("Valor pendiente de pago")
    private BigDecimal pendingAmount;

    @Column(name = "due_date", nullable = false)
    @Comment("Fecha de vencimiento de la deuda")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Comment("Estado de la deuda (PENDIENTE, PAGADO, ANULADA)")
    private StatusClientDebEnum status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_id")
    @Comment("Venta a credito que origino la deuda")
    private Sale sale;
}
