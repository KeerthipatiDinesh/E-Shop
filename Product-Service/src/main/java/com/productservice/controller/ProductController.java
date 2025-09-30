package com.productservice.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.productservice.dto.ProductDto;
import com.productservice.dto.Response;
import com.productservice.dto.ResponseStatus;
import com.productservice.entity.Product;
import com.productservice.service.ProductService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService service;

    // Public
    @GetMapping
    public Response<List<ProductDto>> getAll(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size,
                                          @RequestParam(defaultValue = "id") String sortBy,
                                          @RequestParam(defaultValue = "asc") String order) {
        return service.getAllProducts(page, size, sortBy, order);
    }

    @GetMapping("/{id}")
    public Response<ProductDto> getById(@PathVariable Long id) {
        return service.getProductById(id);
    }

    @GetMapping("/search")
    public Response<List<Product>> search(@RequestParam String query,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size,
                                          @RequestParam(defaultValue = "id") String sortBy,
                                          @RequestParam(defaultValue = "asc") String order) {
        return service.searchProducts(query, page, size, sortBy, order);
    }

    @GetMapping("/category/{name}")
    public Response<List<ProductDto>> getByCategory(@PathVariable String name,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(defaultValue = "id") String sortBy,
                                                 @RequestParam(defaultValue = "asc") String order) {
        return service.getProductsByCategory(name, page, size, sortBy, order);
    }
    
    @GetMapping("/filter")
    public Response<List<Product>> filter(@RequestParam(required = false) String category,
                                          @RequestParam(required = false) Double minPrice,
                                          @RequestParam(required = false) Double maxPrice,
                                          @RequestParam(required = false) Boolean onlyAvailable,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size,
                                          @RequestParam(defaultValue = "id") String sortBy,
                                          @RequestParam(defaultValue = "asc") String order) {
        return service.filterProducts(category, minPrice, maxPrice, onlyAvailable, keyword, page, size, sortBy, order);
    }


    @GetMapping("/trending")
    public Response<List<ProductDto>> getTrending(@RequestParam(defaultValue = "10") int limit) {
        return service.getTrendingProducts(limit);
    }

    // Admin
    @PostMapping
    public Response<Product> add(@RequestBody Product product,
                                 @RequestHeader("X-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return new Response<>(ResponseStatus.FORBIDDEN, "Access denied");
        }
        return service.addProduct(product);
    }

    @PutMapping("/{id}")
    public Response<Product> update(@PathVariable Long id,
                                    @RequestBody Product product,
                                    @RequestHeader("X-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return new Response<>(ResponseStatus.FORBIDDEN, "Access denied");
        }
        return service.updateProduct(id, product);
    }

    @DeleteMapping("/{id}")
    public Response<Void> delete(@PathVariable Long id,
                                 @RequestHeader("X-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return new Response<>(ResponseStatus.FORBIDDEN, "Access denied");
        }
        return service.deleteProduct(id);
    }
}
