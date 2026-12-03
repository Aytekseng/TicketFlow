package com.aytekaksu.ticketflow.controller;

import com.aytekaksu.ticketflow.dto.request.ProductRequest;
import com.aytekaksu.ticketflow.dto.response.ApiResponse;
import com.aytekaksu.ticketflow.dto.response.ProductResponse;
import com.aytekaksu.ticketflow.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductService productService;

    // Standard users only see products assigned to them (filtered in the service)
    @PreAuthorize("hasAnyRole('ITSM_USER','ITSM_AGENT','ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getAll(){
        return ResponseEntity.ok(ApiResponse.success(productService.getAllProducts(),"Ürünler başarıyla listelendi!"));
    }

    @PreAuthorize("hasAnyRole('ITSM_USER','ITSM_AGENT','ITSM_MANAGER','ITSM_ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(@PathVariable Long id){
        return ResponseEntity.ok(ApiResponse.success(productService.getProductById(id),"Ürün başarıyla getirildi, ID: " + id));
    }

    @PreAuthorize("hasRole('ITSM_ADMIN')")
    @PostMapping("/create")
    public ResponseEntity<ApiResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest request){
        return new ResponseEntity<>(ApiResponse.success(productService.createProduct(request),"Ürün başarıyla oluşturuldu!"),HttpStatus.CREATED);
    }

    @PreAuthorize("hasRole('ITSM_ADMIN')")
    @PutMapping("/update/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> update(@PathVariable Long id, @Valid @RequestBody ProductRequest request){
        return new ResponseEntity<>(ApiResponse.success(productService.updateProduct(id,request),"Ürün başarıyla güncellendi!"),HttpStatus.OK);
    }

    @PreAuthorize("hasRole('ITSM_ADMIN')")
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
