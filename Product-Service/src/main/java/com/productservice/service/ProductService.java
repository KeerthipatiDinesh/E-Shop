package com.productservice.service;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.productservice.dto.ProductDto;
import com.productservice.dto.Response;
import com.productservice.dto.ResponseStatus;
import com.productservice.entity.Product;
import com.productservice.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository repo;
    private final RedisTemplate<String, String> redis;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String PRODUCT_KEY = "product:";
    private static final String CATEGORY_KEY = "category:";
    private static final String TRENDING_KEY = "trendingProducts";
    private static final String FILTER_KEY = "filter:";


    // Generic pagination + sorting
    private PageRequest pageRequest(int page, int size, String sortBy, String order) {
        Sort.Direction direction = "desc".equalsIgnoreCase(order) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(page, size, Sort.by(direction, sortBy));
    }

 // Get all products (paginated + sorted)
    public Response<List<ProductDto>> getAllProducts(int page, int size, String sortBy, String order) {
        Page<Product> result = repo.findAll(pageRequest(page, size, sortBy, order));

        List<ProductDto> list = result.getContent().stream()
                .map(p -> new ProductDto(
                        p.getId(),
                        p.getName(),
                        p.getDescription(),
                        p.getPrice(),
                        p.getStock(),
                        p.getImageUrl(),
                        p.getCategory() != null ? p.getCategory().getName() : null
                ))
                .toList();

        return new Response<>(ResponseStatus.SUCCESS, "All products fetched", list);
    }


    // Get by ID (cache + track trending)
    public Response<ProductDto> getProductById(Long id) {
        String key = PRODUCT_KEY + id;

        try {
            String cached = redis.opsForValue().get(key);
            ProductDto product;

            if (cached != null) {
                product = objectMapper.readValue(cached, ProductDto.class);
            } else {
                product = repo.findById(id)
                        .map(p -> new ProductDto(
                                p.getId(),
                                p.getName(),
                                p.getDescription(),
                                p.getPrice(),
                                p.getStock(),
                                p.getImageUrl(),
                                (p.getCategory() != null ? p.getCategory().getName() : "Uncategorized")
                        ))
                        .orElse(null);

                if (product == null) {
                    return new Response<>(ResponseStatus.NOT_FOUND, "Product not found");
                }

                redis.opsForValue().set(key, objectMapper.writeValueAsString(product), Duration.ofMinutes(10));
            }

            // 🔥 Increment trending score
            redis.opsForZSet().incrementScore(TRENDING_KEY, String.valueOf(id), 1);

            return new Response<>(ResponseStatus.SUCCESS, "Product fetched", product);

        } catch (Exception e) {
            return new Response<>(ResponseStatus.SERVER_ERROR, "Error fetching product: " + e.getMessage());
        }
    }

    // Trending products
    public Response<List<ProductDto>> getTrendingProducts(int limit) {
        try {
            Set<String> topIds = redis.opsForZSet().reverseRange(TRENDING_KEY, 0, limit - 1);

            if (topIds == null || topIds.isEmpty()) {
                return new Response<>(ResponseStatus.SUCCESS, "No trending products yet", List.of());
            }

            List<Long> ids = topIds.stream().map(Long::valueOf).collect(Collectors.toList());

            List<ProductDto> products = repo.findAllById(ids).stream()
                    .map(p -> new ProductDto(
                            p.getId(),
                            p.getName(),
                            p.getDescription(),
                            p.getPrice(),
                            p.getStock(),
                            p.getImageUrl(),
                            (p.getCategory() != null ? p.getCategory().getName() : "Uncategorized")
                    ))
                    .toList();

            // Clean up Redis ZSET for deleted products
            Set<Long> existingIds = products.stream().map(ProductDto::getId).collect(Collectors.toSet());
            ids.forEach(id -> {
                if (!existingIds.contains(id)) {
                    redis.opsForZSet().remove(TRENDING_KEY, String.valueOf(id));
                }
            });

            return new Response<>(ResponseStatus.SUCCESS, "Trending products", products);
        } catch (Exception e) {
            return new Response<>(ResponseStatus.SERVER_ERROR, "Error fetching trending: " + e.getMessage());
        }
    }


    // Search with pagination + sorting
    public Response<List<Product>> searchProducts(String query, int page, int size, String sortBy, String order) {
        Page<Product> result = repo.findByNameContainingIgnoreCase(query, pageRequest(page, size, sortBy, order));
        return new Response<>(ResponseStatus.SUCCESS, "Search results", result.getContent());
    }

 // Category filter with cache + pagination + sorting
    public Response<List<ProductDto>> getProductsByCategory(
            String category, int page, int size, String sortBy, String order) {

        String key = CATEGORY_KEY + category.toLowerCase() + ":" + page + ":" + size + ":" + sortBy + ":" + order;

        try {
            // 1. Check cache
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                List<ProductDto> products = objectMapper.readValue(
                        cached, objectMapper.getTypeFactory().constructCollectionType(List.class, ProductDto.class));
                return new Response<>(ResponseStatus.SUCCESS, "Category products (cache)", products);
            }

            // 2. Query DB with pagination + sorting
            Page<Product> result = repo.findByCategory_NameIgnoreCase(category, pageRequest(page, size, sortBy, order));

            List<ProductDto> products = result.getContent().stream()
                    .map(p -> new ProductDto(
                            p.getId(),
                            p.getName(),
                            p.getDescription(),
                            p.getPrice(),
                            p.getStock(),
                            p.getImageUrl(),
                            (p.getCategory() != null ? p.getCategory().getName() : "Uncategorized")
                    ))
                    .toList();

            // 3. Save to Redis cache
            redis.opsForValue().set(key, objectMapper.writeValueAsString(products), Duration.ofMinutes(10));

            return new Response<>(ResponseStatus.SUCCESS, "Category products (db)", products);

        } catch (Exception e) {
            return new Response<>(ResponseStatus.SERVER_ERROR, "Error fetching category: " + e.getMessage());
        }
    }


 // Clear filter cache for specific category
    private void clearFilterCacheForCategory(String category) {
        if (category != null) {
            String prefix = "filter:" + category.toLowerCase() + ":*";
            Set<String> keys = redis.keys(prefix);
            if (keys != null && !keys.isEmpty()) {
                redis.delete(keys);
            }
        }
    }

    public Response<Product> addProduct(Product product) {
        Product saved = repo.save(product);

        // ❌ Clear cache only for this category
        if (saved.getCategory() != null) {
            clearFilterCacheForCategory(saved.getCategory().getName());
        }

        return new Response<>(ResponseStatus.CREATED, "Product added", saved);
    }

    public Response<Product> updateProduct(Long id, Product updated) {
        return repo.findById(id).map(existing -> {
            String oldCategory = existing.getCategory() != null ? existing.getCategory().getName() : null;

            existing.setName(updated.getName());
            existing.setDescription(updated.getDescription());
            existing.setPrice(updated.getPrice());
            existing.setStock(updated.getStock());
            existing.setImageUrl(updated.getImageUrl());
            existing.setCategory(updated.getCategory());
            Product saved = repo.save(existing);

            // ❌ Invalidate single product cache
            redis.delete(PRODUCT_KEY + id);

            // ❌ Invalidate category caches
            if (oldCategory != null) clearFilterCacheForCategory(oldCategory);
            if (saved.getCategory() != null) clearFilterCacheForCategory(saved.getCategory().getName());

            // 🔥 Refresh trending (keep entry but reset score if needed)
            redis.opsForZSet().add(TRENDING_KEY, String.valueOf(id), 0);

            return new Response<>(ResponseStatus.SUCCESS, "Product updated", saved);
        }).orElse(new Response<>(ResponseStatus.NOT_FOUND, "Product not found"));
    }

    public Response<Void> deleteProduct(Long id) {
        return repo.findById(id).map(p -> {
            String category = p.getCategory() != null ? p.getCategory().getName() : null;
            repo.deleteById(id);

            // ❌ Remove from caches
            redis.delete(PRODUCT_KEY + id);
            redis.opsForZSet().remove(TRENDING_KEY, String.valueOf(id));

            // ❌ Invalidate category filters
            if (category != null) clearFilterCacheForCategory(category);

            return new Response<Void>(ResponseStatus.SUCCESS, "Product deleted", null);
        }).orElseGet(() -> new Response<Void>(ResponseStatus.NOT_FOUND, "Product not found", null));
    }


    
    // Multi-filter search with Redis cache
    public Response<List<Product>> filterProducts(String category,
                                                  Double minPrice,
                                                  Double maxPrice,
                                                  Boolean onlyAvailable,
                                                  String keyword,
                                                  int page,
                                                  int size,
                                                  String sortBy,
                                                  String order) {
        try {
            // build cache key
            String cacheKey = FILTER_KEY + (category != null ? category : "all")
                    + ":" + (minPrice != null ? minPrice : "null")
                    + ":" + (maxPrice != null ? maxPrice : "null")
                    + ":" + (onlyAvailable != null ? onlyAvailable : "null")
                    + ":" + (keyword != null ? keyword : "null")
                    + ":" + page + ":" + size + ":" + sortBy + ":" + order;

            // check cache
            String cached = redis.opsForValue().get(cacheKey);
            if (cached != null) {
                List<Product> cachedProducts = objectMapper.readValue(
                        cached, objectMapper.getTypeFactory().constructCollectionType(List.class, Product.class));
                return new Response<>(ResponseStatus.SUCCESS, "Filtered products (cache)", cachedProducts);
            }

            // build pageable + spec
            Sort.Direction direction = "desc".equalsIgnoreCase(order) ? Sort.Direction.DESC : Sort.Direction.ASC;
            Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

            Specification<Product> spec = Specification
                    .where(ProductSpecification.hasCategory(category))
                    .and(ProductSpecification.priceBetween(minPrice, maxPrice))
                    .and(ProductSpecification.inStock(onlyAvailable))
                    .and(ProductSpecification.nameContains(keyword));

            Page<Product> result = repo.findAll(spec, pageable);
            List<Product> products = result.getContent();

            // store in Redis cache (10 min TTL)
            redis.opsForValue().set(cacheKey, objectMapper.writeValueAsString(products), Duration.ofMinutes(10));

            return new Response<>(ResponseStatus.SUCCESS, "Filtered products (db)", products);

        } catch (Exception e) {
            return new Response<>(ResponseStatus.SERVER_ERROR, "Error filtering products: " + e.getMessage());
        }
    }
}
