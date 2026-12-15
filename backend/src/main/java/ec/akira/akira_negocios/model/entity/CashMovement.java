package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.TypeCashMovementEnum;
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

/** Ingreso o retiro de efectivo durante un turno de caja. */
@Getter
@Setter
@Entity
@Table(name = "cash_movement")
public class CashMovement extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cash_movement_id")
    @Comment("Identificador del movimiento de caja")
    private Long cashMovementId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cash_session_id", nullable = false)
    @Comment("Turno de caja al que pertenece")
    private CashSession cashSession;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 10)
    @Comment("Tipo de movimiento (INGRESO, RETIRO)")
    private TypeCashMovementEnum type;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    @Comment("Monto en efectivo")
    private BigDecimal amount;

    @Column(name = "reason", nullable = false, length = 255)
    @Comment("Motivo del movimiento")
    private String reason;

    @Column(name = "date", nullable = false)
    @Comment("Fecha y hora del movimiento")
    private LocalDateTime date;
}
