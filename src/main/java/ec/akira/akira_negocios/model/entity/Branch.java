package ec.akira.akira_negocios.model.entity;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "branch")
public class Branch extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "branch_id")
    @Comment("Identificador de la sucursal")
    private Long branchId;

    @Column(name = "name", nullable = false, length = 150)
    @Comment("Nombre de la sucursal")
    private String name;

    @Column(name = "address", nullable = false, length = 150)
    @Comment("Direccion de la sucursal")
    private String address;

    @Column(name = "conventional_phone", length = 10)
    @Comment("Numero convencional de la sucursal")
    private String conventionalPhone;

    @Column(name = "mobile_phone", length = 10)
    @Comment("Numero celular de la sucursal")
    private String mobilePhone;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;
}
