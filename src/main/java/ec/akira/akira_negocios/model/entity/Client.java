package ec.akira.akira_negocios.model.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "client")
public class Client extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "client_id")
    @Comment("Identificador del cliente")
    private Long clientId;

    @Column(name = "credit_limit", precision = 12, scale = 2)
    @Comment("Limite de credito del cliente; nulo = sin credito")
    private BigDecimal creditLimit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    private Person person;
}
