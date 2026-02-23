package com.backend.eccomerce_backend.service;

import com.backend.eccomerce_backend.dto.CategoryDto;
import com.backend.eccomerce_backend.dto.ProductDto;
import com.backend.eccomerce_backend.model.Category;
import com.backend.eccomerce_backend.model.Product;
import com.backend.eccomerce_backend.repository.CategoryRepository;
import com.backend.eccomerce_backend.repository.ProductRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DataLoaderService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @PostConstruct
    @Transactional
    public void loadData() {
        log.info("Starting data load from JSON files...");
        
        // Check if data already exists
        if (categoryRepository.count() > 0) {
            log.info("Data already exists in database. Skipping data load.");
            return;
        }

        try {
            // Load categories first
            loadCategories();
            
            // Then load products
            loadProducts();
            
            log.info("Data load completed successfully!");
        } catch (Exception e) {
            log.error("Error loading data from JSON files: {}", e.getMessage(), e);
        }
    }

    private void loadCategories() throws IOException {
        log.info("Loading categories from JSON...");
        
        ClassPathResource resource = new ClassPathResource("data/categories.json");
        
        try (InputStream inputStream = resource.getInputStream()) {
            List<CategoryDto> categoryDtos = objectMapper.readValue(inputStream, new TypeReference<List<CategoryDto>>() {});
            
            List<Category> categories = categoryDtos.stream()
                    .map(this::convertToCategoryEntity)
                    .collect(Collectors.toList());
            
            categoryRepository.saveAll(categories);
            log.info("Loaded {} categories", categories.size());
        }
    }

    private void loadProducts() throws IOException {
        log.info("Loading products from JSON files...");
        
        // Get all categories mapped by name for quick lookup
        Map<String, Category> categoryMap = categoryRepository.findAll()
                .stream()
                .collect(Collectors.toMap(Category::getName, c -> c));

        // Load from all product JSON files
        String[] productFiles = {
                "data/products.json",
                "data/products_part2.json",
                "data/products_part3.json",
                "data/products_remaining.json",
                "data/products_batch5.json",
                "data/products_batch6.json",
                "data/products_batch7.json",
                "data/products_batch8.json",
                "data/products_batch9.json",
                "data/products_batch10.json",
                "data/products_batch11.json",
                "data/products_final_batch.json"
        };

        int totalProducts = 0;
        
        for (String fileName : productFiles) {
            try {
                ClassPathResource resource = new ClassPathResource(fileName);
                if (!resource.exists()) {
                    log.warn("Product file not found: {}", fileName);
                    continue;
                }
                
                try (InputStream inputStream = resource.getInputStream()) {
                    List<ProductDto> productDtos = objectMapper.readValue(inputStream, new TypeReference<List<ProductDto>>() {});
                    
                    List<Product> products = productDtos.stream()
                            .map(dto -> convertToProductEntity(dto, categoryMap))
                            .filter(p -> p != null)
                            .collect(Collectors.toList());
                    
                    productRepository.saveAll(products);
                    totalProducts += products.size();
                    log.info("Loaded {} products from {}", products.size(), fileName);
                }
            } catch (IOException e) {
                log.warn("Could not load {}: {}", fileName, e.getMessage());
            }
        }
        
        log.info("Total products loaded: {}", totalProducts);
    }

    private Category convertToCategoryEntity(CategoryDto dto) {
        Category category = new Category();
        category.setName(dto.getName());
        category.setDescription(dto.getDescription());
        
        if (dto.getInsertDate() != null) {
            category.setInsertDate(LocalDateTime.parse(dto.getInsertDate(), DATE_FORMATTER));
        }
        
        return category;
    }

    private Product convertToProductEntity(ProductDto dto, Map<String, Category> categoryMap) {
        Product product = new Product();
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setImageUrl(dto.getImage());
        product.setPrice(dto.getPrice());
        
        if (dto.getInsertDate() != null) {
            product.setInsertDate(LocalDateTime.parse(dto.getInsertDate(), DATE_FORMATTER));
        }
        
        // Find category by name
        Category category = categoryMap.get(dto.getCategoryName());
        if (category == null) {
            log.warn("Category not found for product '{}': {}", dto.getName(), dto.getCategoryName());
            return null;
        }
        product.setCategory(category);
        
        return product;
    }
}
