package com.aytekaksu.ticketflow.service.impl;

import com.aytekaksu.ticketflow.dto.request.ProductRequest;
import com.aytekaksu.ticketflow.dto.response.ProductResponse;
import com.aytekaksu.ticketflow.entity.Product;
import com.aytekaksu.ticketflow.entity.User;
import com.aytekaksu.ticketflow.exception.*;
import com.aytekaksu.ticketflow.mapper.ProductMapper;
import com.aytekaksu.ticketflow.repository.ProductRepository;
import com.aytekaksu.ticketflow.repository.UserRepository;
import com.aytekaksu.ticketflow.service.ProductService;
import com.aytekaksu.ticketflow.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.util.List;

@Log4j2
@RequiredArgsConstructor
@Service
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final UserRepository userRepository;
    private final UserService userService;

    @Override
    public List<ProductResponse> getAllProducts() {
        User currentUser = userService.getCurrentUser();
        if(currentUser.getRole() == User.Role.ITSM_USER){
            return productRepository.findAllByOwnerId(currentUser.getId()).stream().map(productMapper::toResponse).toList();
        }
        return productRepository.findAll().stream().map(productMapper::toResponse).toList();
    }

    @Override
    public ProductResponse getProductById(Long id) {
        if(id == null || id == 0){
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));

        User currentUser = userService.getCurrentUser();

        if(currentUser.getRole() == User.Role.ITSM_USER){
            if(product.getOwner() == null){
                log.warn("Unauthorized action. User keycloak Id: {}",currentUser.getKeycloakId());
                throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());
            }
            else if(!product.getOwner().getId().equals(currentUser.getId())){
                log.warn("Unauthorized action. User keycloak Id: {}",currentUser.getKeycloakId());
                throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());
            }
        }

        return productMapper.toResponse(product);
    }

    @Override
    public ProductResponse createProduct(ProductRequest request) {
        if(request == null){
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        }

        User currentUser = userService.getCurrentUser();

        if(currentUser.getRole() == User.Role.ITSM_USER){
            log.warn("Unauthorized action. User keycloak Id: {}",currentUser.getKeycloakId());
            throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());
        }

        if(productRepository.findBySerialNumber(request.serialNumber()).isPresent())
            throw new ResourceAlreadyExistsException(ErrorCode.RESOURCE_ALREADY_EXISTS.getDefaultMessage());

        Product product = productMapper.toEntity(request);

        if (request.ownerId() != null) {
            User owner = userRepository.findById(request.ownerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Owner not found"));
            product.setOwner(owner);
        }

        Product savedProduct = productRepository.save(product);
        log.info("Product has been saved. Id: {}", savedProduct.getId());

        return productMapper.toResponse(savedProduct);
    }

    @Override
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        if(id == null || id == 0 || request == null)
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        User currentUser = userService.getCurrentUser();
        if(currentUser.getRole() == User.Role.ITSM_USER){
            log.warn("Unauthorized action. User keycloak Id: {}",currentUser.getKeycloakId());
            throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());
        }

        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));

        if(!existingProduct.getSerialNumber().equals(request.serialNumber()) &&
        productRepository.existsBySerialNumber(request.serialNumber()))
            throw new ResourceAlreadyExistsException("This serial number is already in use!");

        productMapper.updateProductFromRequest(request,existingProduct);

        if (request.ownerId() != null) {
            User newOwner = userRepository.findById(request.ownerId())
                    .orElseThrow(() -> new ResourceNotFoundException("New owner not found"));
            existingProduct.setOwner(newOwner);
        }

        Product updatedProduct = productRepository.save(existingProduct);

        log.info("Product has been updated. Id: {}",id);

        return productMapper.toResponse(updatedProduct);
    }

    @Override
    public void deleteProduct(Long id) {
        if(id == null || id == 0)
            throw new ValidationException(ErrorCode.VALIDATION_ERROR.getDefaultMessage());
        User currentUser = userService.getCurrentUser();
        if(currentUser.getRole() == User.Role.ITSM_USER)
            throw new BusinessRuleViolationException(ErrorCode.BUSINESS_RULE_VIOLATION.getDefaultMessage());
        Product product = productRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage()));
        productRepository.delete(product);
        log.info("Product has been deleted. Id: {}",id);
    }
}
