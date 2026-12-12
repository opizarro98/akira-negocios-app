package ec.akira.akira_negocios.model.entity;



import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "combo_product")
public class ComboProduct extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "combo_product_id")
    @Comment("Identificador del item del combo")
    private Long comboProductId;

    @Column(name = "quantity", nullable = false)
    @Comment("Cantidad del producto dentro del combo")
    private int quantity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "combo_id", nullable = false)
    @Comment("Producto de tipo COMBO")
    private Product comboProduct;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @Comment("Producto incluido en el combo")
    private Product product;
}
