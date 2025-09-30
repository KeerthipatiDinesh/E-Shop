package com.productservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.productservice.entity.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
	 Page<Product> findByCategory_NameIgnoreCase(String categoryName, Pageable pageable);
	    Page<Product> findByNameContainingIgnoreCase(String query, Pageable pageable);

	    // Filtering by price range
	    Page<Product> findByPriceBetween(double minPrice, double maxPrice, Pageable pageable);

	    // Filtering by stock availability
	    Page<Product> findByStockGreaterThan(int stock, Pageable pageable);
}
