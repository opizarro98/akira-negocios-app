package ec.akira.akira_negocios.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.category.CategoryRequest;
import ec.akira.akira_negocios.model.dto.category.CategoryResponse;
import ec.akira.akira_negocios.model.entity.Category;
import ec.akira.akira_negocios.repository.CategoryRepo;
import ec.akira.akira_negocios.service.CategoryService;
import ec.akira.akira_negocios.service.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepo categoryRepo;
    private final CategoryMapper categoryMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll(boolean includeInactive) {
        List<Category> categories = includeInactive
                ? categoryRepo.findAllByOrderByNameAsc()
                : categoryRepo.findByActiveTrueOrderByNameAsc();
        return categories.stream().map(categoryMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return categoryMapper.toResponse(getCategory(id));
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepo.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Ya existe una categoria con el nombre '" + name + "'");
        }
        Category category = categoryMapper.toEntity(request);
        category.setName(name);
        return categoryMapper.toResponse(categoryRepo.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getCategory(id);
        String name = request.name().trim();
        if (categoryRepo.existsByNameIgnoreCaseAndCategoryIdNot(name, id)) {
            throw new DuplicateResourceException("Ya existe una categoria con el nombre '" + name + "'");
        }
        categoryMapper.update(request, category);
        category.setName(name);
        return categoryMapper.toResponse(categoryRepo.save(category));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category category = getCategory(id);
        category.setActive(false);
        categoryRepo.save(category);
    }

    private Category getCategory(Long id) {
        return categoryRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Categoria", id));
    }
}
