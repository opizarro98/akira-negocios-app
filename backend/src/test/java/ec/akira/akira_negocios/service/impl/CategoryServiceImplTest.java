package ec.akira.akira_negocios.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.category.CategoryRequest;
import ec.akira.akira_negocios.model.entity.Category;
import ec.akira.akira_negocios.repository.CategoryRepo;
import ec.akira.akira_negocios.service.mapper.CategoryMapper;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepo categoryRepo;

    private CategoryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CategoryServiceImpl(categoryRepo, Mappers.getMapper(CategoryMapper.class));
    }

    @Test
    void createTrimsNameAndSaves() {
        when(categoryRepo.existsByNameIgnoreCase("Bebidas")).thenReturn(false);
        when(categoryRepo.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create(new CategoryRequest("  Bebidas  "));

        assertThat(response.name()).isEqualTo("Bebidas");
        assertThat(response.active()).isTrue();
    }

    @Test
    void createRejectsDuplicateName() {
        when(categoryRepo.existsByNameIgnoreCase("Bebidas")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CategoryRequest("Bebidas")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(categoryRepo, never()).save(any());
    }

    @Test
    void deleteIsLogical() {
        Category category = new Category();
        category.setCategoryId(1L);
        category.setName("Bebidas");
        when(categoryRepo.findById(1L)).thenReturn(Optional.of(category));

        service.delete(1L);

        assertThat(category.getActive()).isFalse();
        verify(categoryRepo).save(category);
    }

    @Test
    void findByIdFailsWhenMissing() {
        when(categoryRepo.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
