package ec.akira.akira_negocios.model.entity;

import java.time.LocalDate;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "person")
public class Person extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "person_id")
    @Comment("Identificador de la persona")
    private Long personId;

    @Column(name = "identification", nullable = false, length = 15, unique = true)
    @Comment("Cedula, RUC o pasaporte de la persona")
    private String identification;

    @Column(name = "first_name", nullable = false, length = 50)
    @Comment("Primer nombre de la persona")
    private String firstName;

    @Column(name = "middle_name", length = 50)
    @Comment("Segundo nombre de la persona")
    private String middleName;

    @Column(name = "last_name", nullable = false, length = 50)
    @Comment("Primer apellido de la persona")
    private String lastName;

    @Column(name = "second_last_name", length = 50)
    @Comment("Segundo apellido de la persona")
    private String secondLastName;

    @Column(name = "landline_phone", length = 10)
    @Comment("Telefono convencional de la persona")
    private String landlinePhone;

    @Column(name = "mobile_phone", length = 10)
    @Comment("Telefono celular de la persona")
    private String mobilePhone;

    @Column(name = "email", length = 100)
    @Comment("Email de la persona")
    private String email;

    @Column(name = "address", length = 150)
    @Comment("Direccion del domicilio de la persona")
    private String address;

    @Column(name = "birth_date")
    @Comment("Fecha de nacimiento de la persona")
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    @Comment("Tipo de persona (CLIENTE, PROVEEDOR, EMPLEADO)")
    private TypePersonEnum type;
}
