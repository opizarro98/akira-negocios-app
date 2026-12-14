package ec.akira.akira_negocios.model.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "inventory_movement")
public class InventoryMovement extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "inventory_movement_id")
    @Comment("Identificador del movimiento de inventario")
    private Long inventoryMovementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    @Comment("Tipo de movimiento (ENTRADA, SALIDA)")
    private TypeInventoryMovementEnum type;

    @Column(name = "quantity", nullable = false)
    @Comment("Cantidad movida")
    private int quantity;

    @Column(name = "date", nullable = false)
    @Comment("Fecha y hora del movimiento")
    private LocalDateTime date;

    @Column(name = "reason", nullable = false, length = 255)
    @Comment("Motivo del movimiento")
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "stock_after", nullable = false)
    @Comment("Stock de la sucursal despues del movimiento")
    private int stockAfter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @Comment("Usuario que registro el movimiento")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;
}
