package ec.akira.akira_negocios.model.entity;



import org.hibernate.annotations.Comment;

import ec.akira.akira_negocios.auditable.Auditable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "category")
public class Category extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id")
    @Comment("Identificador de la categoria")
    private Long categoryId;

    @Column(name = "name", nullable = false, length = 100, unique = true)
    @Comment("Nombre de la categoria")
    private String name;
}
