package com.aytekaksu.ticketflow.mapper;

import com.aytekaksu.ticketflow.dto.request.ProductRequest;
import com.aytekaksu.ticketflow.dto.response.ProductResponse;
import com.aytekaksu.ticketflow.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProductMapper {
    @Mapping(target = "owner", ignore = true)
    Product toEntity(ProductRequest request);
    @Mapping(target = "ownerId", source = "owner.id")
    ProductResponse toResponse(Product product);
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "owner", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateProductFromRequest(ProductRequest request, @MappingTarget Product existingProduct);
}
