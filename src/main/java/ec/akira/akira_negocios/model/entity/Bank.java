package ec.akira.akira_negocios.model.entity;



import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "bank")
public class Bank extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bank_id")
    @Comment("Identificador del banco")
    private Long bankId;

    @Column(name = "name", nullable = false, length = 100, unique = true)
    @Comment("Nombre del banco")
    private String name;
}
