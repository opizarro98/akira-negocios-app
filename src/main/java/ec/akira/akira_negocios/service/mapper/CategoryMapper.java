package ec.akira.akira_negocios.service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import ec.akira.akira_negocios.model.dto.category.CategoryRequest;
import ec.akira.akira_negocios.model.dto.category.CategoryResponse;
import ec.akira.akira_negocios.model.entity.Category;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CategoryMapper {

    Category toEntity(CategoryRequest request);

    void update(CategoryRequest request, @MappingTarget Category category);

    CategoryResponse toResponse(Category category);
}
