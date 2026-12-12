package ec.akira.akira_negocios.model.entity;



import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "branch_product", uniqueConstraints = @UniqueConstraint(columnNames = { "product_id", "branch_id" }))
public class BranchProduct extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "branch_product_id")
    @Comment("Identificador del producto en la sucursal")
    private Long branchProductId;

    @Column(name = "stock", nullable = false)
    @Comment("Stock del producto en la sucursal")
    private int stock;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;
}
