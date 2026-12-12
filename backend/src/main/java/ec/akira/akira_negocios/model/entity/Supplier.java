package ec.akira.akira_negocios.model.entity;



import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "supplier")
public class Supplier extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "supplier_id")
    @Comment("Identificador del proveedor")
    private Long supplierId;

    @Column(name = "company_name", nullable = false, length = 150)
    @Comment("Nombre de la empresa del proveedor")
    private String companyName;

    @Column(name = "payment_terms", length = 150)
    @Comment("Terminos de pago del proveedor")
    private String paymentTerms;

    @Column(name = "credit_days", nullable = false)
    @Comment("Dias de credito del proveedor")
    private int creditDays;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    @Comment("Persona de contacto del proveedor")
    private Person person;
}
