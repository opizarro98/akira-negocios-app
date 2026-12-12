package ec.akira.akira_negocios.service;

import java.util.List;

import ec.akira.akira_negocios.model.dto.category.CategoryRequest;
import ec.akira.akira_negocios.model.dto.category.CategoryResponse;

public interface CategoryService {

    List<CategoryResponse> findAll(boolean includeInactive);

    CategoryResponse findById(Long id);

    CategoryResponse create(CategoryRequest request);

    CategoryResponse update(Long id, CategoryRequest request);

    /** Borrado logico: marca la categoria como inactiva. */
    void delete(Long id);
}
