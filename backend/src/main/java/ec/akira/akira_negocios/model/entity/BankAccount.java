package ec.akira.akira_negocios.model.entity;



import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;
import ec.akira.akira_negocios.model.enumEntity.BankAccountEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "bank_account")
public class BankAccount extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bank_account_id")
    @Comment("Identificador de la cuenta bancaria")
    private Long bankAccountId;

    @Column(name = "account_number", nullable = false, length = 25)
    @Comment("Numero de cuenta")
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    @Comment("Tipo de cuenta (AHORROS, CORRIENTE)")
    private BankAccountEnum type;

    @Column(name = "holder_name", length = 100)
    @Comment("Titular de la cuenta")
    private String holderName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bank_id", nullable = false)
    private Bank bank;
}
