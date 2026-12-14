package ec.akira.akira_negocios.model.dto.common;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/** Pagina de resultados con el mismo formato en toda la API. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
