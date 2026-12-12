package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.TypeProductEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "product")
public class Product extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    @Comment("Identificador del producto")
    private Long productId;

    @Column(name = "name", nullable = false, length = 150)
    @Comment("Nombre del producto")
    private String name;

    @Column(name = "description", length = 500)
    @Comment("Descripcion del producto")
    private String description;

    @Column(name = "purchase_price", precision = 12, scale = 2)
    @Comment("Precio de compra")
    private BigDecimal purchasePrice;

    @Column(name = "retail_price", nullable = false, precision = 12, scale = 2)
    @Comment("Precio de venta al por menor (sin IVA)")
    private BigDecimal retailPrice;

    @Column(name = "wholesale_price", precision = 12, scale = 2)
    @Comment("Precio de venta al por mayor (sin IVA)")
    private BigDecimal wholesalePrice;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    @Comment("Tarifa de IVA del producto en porcentaje (0.00 o 15.00)")
    private BigDecimal taxRate;

    @Column(name = "expiration_date")
    @Comment("Fecha de expiracion")
    private LocalDate expirationDate;

    @Column(name = "image", length = 255)
    @Comment("Ruta o URL de la imagen")
    private String image;

    @Column(name = "barcode", length = 100, unique = true)
    @Comment("Codigo de barras")
    private String barcode;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    @Comment("Tipo de producto (NORMAL, SUBPRODUCTO, COMBO)")
    private TypeProductEnum type;

    @Column(name = "minimum_stock", nullable = false)
    @Comment("Stock minimo para alertas")
    private Integer minimumStock;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    @Comment("Proveedor habitual")
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;
}
