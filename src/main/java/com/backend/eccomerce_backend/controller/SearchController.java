package com.backend.eccomerce_backend.controller;

import com.backend.eccomerce_backend.document.ProductDocument;
import com.backend.eccomerce_backend.service.ProductSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SearchController {

    private final ProductSearchService productSearchService;

    // Fuzzy search (handles typos)
    @GetMapping("/products")
    public ResponseEntity<List<ProductDocument>> searchProducts(@RequestParam String keyword) {
        return ResponseEntity.ok(productSearchService.search(keyword));
    }

    // Advanced search with relevance scoring
    @GetMapping("/products/advanced")
    public ResponseEntity<List<ProductDocument>> advancedSearch(@RequestParam String keyword) {
        return ResponseEntity.ok(productSearchService.advancedSearch(keyword));
    }

    // Search by category
    @GetMapping("/products/category/{categoryName}")
    public ResponseEntity<List<ProductDocument>> searchByCategory(@PathVariable String categoryName) {
        return ResponseEntity.ok(productSearchService.searchByCategory(categoryName));
    }

    // Search by price range
    @GetMapping("/products/price")
    public ResponseEntity<List<ProductDocument>> searchByPriceRange(
            @RequestParam Double minPrice,
            @RequestParam Double maxPrice) {
        return ResponseEntity.ok(productSearchService.searchByPriceRange(minPrice, maxPrice));
    }

    // Get all products from Elasticsearch
    @GetMapping("/products/all")
    public ResponseEntity<List<ProductDocument>> getAllProducts() {
        return ResponseEntity.ok(productSearchService.getAllProducts());
    }

    // Index all products (admin endpoint)
    @PostMapping("/index")
    public ResponseEntity<String> indexAllProducts() {
        productSearchService.indexAllProducts();
        return ResponseEntity.ok("All products indexed successfully");
    }
}
