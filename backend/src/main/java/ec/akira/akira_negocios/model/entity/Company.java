package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "company")
public class Company extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "company_id")
    @Comment("Identificador de la empresa")
    private Long companyId;

    @Column(name = "name", nullable = false, length = 150)
    @Comment("Nombre de la empresa")
    private String name;

    @Column(name = "ruc", nullable = false, length = 13)
    @Comment("RUC, RIMPE o identificacion del representante del negocio")
    private String ruc;

    @Column(name = "address", nullable = false, length = 150)
    @Comment("Direccion de la empresa")
    private String address;

    @Column(name = "conventional_phone", length = 10)
    @Comment("Numero convencional de la empresa")
    private String conventionalPhone;

    @Column(name = "mobile_phone", length = 10)
    @Comment("Numero celular de la empresa")
    private String mobilePhone;

    @Column(name = "logo", length = 255)
    @Comment("Ruta o URL del logotipo de la empresa")
    private String logo;

    @Column(name = "iva_rate", nullable = false, precision = 5, scale = 2)
    @Comment("Tarifa de IVA por defecto en porcentaje (ej. 15.00)")
    private BigDecimal ivaRate;

    @Column(name = "track_expiration", nullable = false)
    @Comment("Si la tienda controla fechas de vencimiento de los productos")
    private boolean trackExpiration = true;
}
