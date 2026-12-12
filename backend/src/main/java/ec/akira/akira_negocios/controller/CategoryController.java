package ec.akira.akira_negocios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.category.CategoryRequest;
import ec.akira.akira_negocios.model.dto.category.CategoryResponse;
import ec.akira.akira_negocios.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * CRUD de referencia: los demas modulos siguen este mismo patron
 * (DTO + validacion + servicio + mapper + permisos por rol + prueba).
 */
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private static final String CAN_EDIT = "hasAnyRole('ADMINISTRADOR', 'BODEGUERO')";

    private final CategoryService categoryService;

    @GetMapping
    public List<CategoryResponse> findAll(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return categoryService.findAll(includeInactive);
    }

    @GetMapping("/{id}")
    public CategoryResponse findById(@PathVariable Long id) {
        return categoryService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_EDIT)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        return categoryService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categoryService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_EDIT)
    public void delete(@PathVariable Long id) {
        categoryService.delete(id);
    }
}
