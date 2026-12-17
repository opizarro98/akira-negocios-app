package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.StatusCashSessionEnum;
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

/** Turno de caja de un usuario en una sucursal. */
@Getter
@Setter
@Entity
@Table(name = "cash_session")
public class CashSession extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cash_session_id")
    @Comment("Identificador del turno de caja")
    private Long cashSessionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    @Comment("Sucursal donde se abrio la caja")
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @Comment("Usuario duenio de la caja")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    @Comment("Estado de la caja (ABIERTA, CERRADA)")
    private StatusCashSessionEnum status;

    @Column(name = "opened_at", nullable = false)
    @Comment("Fecha y hora de apertura")
    private LocalDateTime openedAt;

    @Column(name = "opening_amount", nullable = false, precision = 12, scale = 2)
    @Comment("Fondo inicial en efectivo")
    private BigDecimal openingAmount;

    @Column(name = "closed_at")
    @Comment("Fecha y hora de cierre")
    private LocalDateTime closedAt;

    @Column(name = "closed_by", length = 50)
    @Comment("Usuario que cerro la caja (el duenio o un administrador)")
    private String closedBy;

    @Column(name = "expected_cash", precision = 12, scale = 2)
    @Comment("Efectivo esperado al cierre: fondo + ventas y abonos en efectivo + ingresos - retiros")
    private BigDecimal expectedCash;

    @Column(name = "counted_cash", precision = 12, scale = 2)
    @Comment("Efectivo contado al cierre")
    private BigDecimal countedCash;

    @Column(name = "difference", precision = 12, scale = 2)
    @Comment("Contado menos esperado: positivo sobrante, negativo faltante")
    private BigDecimal difference;

    @Column(name = "closing_notes", length = 255)
    @Comment("Observaciones del cierre")
    private String closingNotes;
}
