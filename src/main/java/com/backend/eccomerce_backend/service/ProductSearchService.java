package com.backend.eccomerce_backend.service;

import com.backend.eccomerce_backend.document.ProductDocument;
import com.backend.eccomerce_backend.model.Product;
import com.backend.eccomerce_backend.repository.ProductRepository;
import com.backend.eccomerce_backend.repository.ProductSearchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductSearchService {

    private final ProductSearchRepository productSearchRepository;
    private final ProductRepository productRepository;

    // Index all products from MySQL to Elasticsearch
    public void indexAllProducts() {
        log.info("Indexing all products to Elasticsearch...");
        
        List<Product> products = productRepository.findAll();
        List<ProductDocument> documents = products.stream()
                .map(this::convertToDocument)
                .collect(Collectors.toList());
        
        productSearchRepository.saveAll(documents);
        log.info("Indexed {} products to Elasticsearch", documents.size());
    }

    // Search with fuzzy matching (handles typos)
    public List<ProductDocument> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts();
        }
        
        // Parse price range from query (e.g., "mobile under 500", "phone under 10000")
        PriceRange priceRange = extractPriceRange(keyword);
        String cleanKeyword = priceRange.cleanKeyword;
        
        log.info("Searching for: '{}', minPrice: {}, maxPrice: {}", cleanKeyword, priceRange.minPrice, priceRange.maxPrice);
        
        List<ProductDocument> results;
        if (cleanKeyword.isEmpty()) {
            // Only price filter, no keyword
            results = getAllProducts();
        } else {
            results = productSearchRepository.fuzzySearch(cleanKeyword);
        }
        
        // Apply price filter if specified
        if (priceRange.minPrice != null || priceRange.maxPrice != null) {
            final Double minPrice = priceRange.minPrice;
            final Double maxPrice = priceRange.maxPrice;
            results = results.stream()
                    .filter(p -> {
                        if (p.getPrice() == null) return false;
                        boolean matches = true;
                        if (minPrice != null) matches = matches && p.getPrice() >= minPrice;
                        if (maxPrice != null) matches = matches && p.getPrice() <= maxPrice;
                        return matches;
                    })
                    .collect(Collectors.toList());
        }
        
        return results;
    }
    
    // Extract price range from search query
    private PriceRange extractPriceRange(String keyword) {
        String lowerKeyword = keyword.toLowerCase();
        Double minPrice = null;
        Double maxPrice = null;
        String cleanKeyword = keyword;
        
        // Pattern: "under X", "below X", "less than X", "within X", "max X", "maximum X"
        // Matches: "mobile under 500", "phone below 10000", "toys less than 1000"
        Pattern underPattern = Pattern.compile("(under|below|less than|within|max|maximum)\\s+(\\d+)");
        Matcher underMatcher = underPattern.matcher(lowerKeyword);
        if (underMatcher.find()) {
            maxPrice = Double.parseDouble(underMatcher.group(2));
            cleanKeyword = keyword.replaceAll("(?i)(under|below|less than|within|max|maximum)\\s+\\d+", "").trim();
            log.info("Detected max price: {}", maxPrice);
        }
        
        // Pattern: "above X", "over X", "more than X", "min X", "minimum X"
        // Matches: "mobile above 500", "phone over 10000", "laptops more than 5000"
        Pattern abovePattern = Pattern.compile("(above|over|more than|min|minimum)\\s+(\\d+)");
        Matcher aboveMatcher = abovePattern.matcher(lowerKeyword);
        if (aboveMatcher.find()) {
            minPrice = Double.parseDouble(aboveMatcher.group(2));
            cleanKeyword = cleanKeyword.replaceAll("(?i)(above|over|more than|min|minimum)\\s+\\d+", "").trim();
            log.info("Detected min price: {}", minPrice);
        }
        
        // Pattern: "between X and Y", "X to Y", "X-Y"
        // Matches: "mobile between 5000 and 10000", "laptop 50000 to 100000"
        Pattern betweenPattern = Pattern.compile("(\\d+)\\s*(to|and|-)\\s*(\\d+)");
        Matcher betweenMatcher = betweenPattern.matcher(lowerKeyword);
        if (betweenMatcher.find()) {
            minPrice = Double.parseDouble(betweenMatcher.group(1));
            maxPrice = Double.parseDouble(betweenMatcher.group(3));
            cleanKeyword = cleanKeyword.replaceAll("(?i)\\d+\\s*(to|and|-)\\s*\\d+", "").trim();
            log.info("Detected price range: {} to {}", minPrice, maxPrice);
        }
        
        return new PriceRange(minPrice, maxPrice, cleanKeyword);
    }
    
    private static class PriceRange {
        Double minPrice;
        Double maxPrice;
        String cleanKeyword;
        
        PriceRange(Double minPrice, Double maxPrice, String cleanKeyword) {
            this.minPrice = minPrice;
            this.maxPrice = maxPrice;
            this.cleanKeyword = cleanKeyword;
        }
    }

    // Advanced search with relevance scoring
    public List<ProductDocument> advancedSearch(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts();
        }
        return productSearchRepository.advancedSearch(keyword.trim());
    }

    // Get all products from Elasticsearch
    public List<ProductDocument> getAllProducts() {
        return StreamSupport.stream(productSearchRepository.findAll().spliterator(), false)
                .collect(Collectors.toList());
    }

    // Search by category
    public List<ProductDocument> searchByCategory(String categoryName) {
        return productSearchRepository.findByCategoryName(categoryName);
    }

    // Search by price range
    public List<ProductDocument> searchByPriceRange(Double minPrice, Double maxPrice) {
        return productSearchRepository.findByPriceBetween(minPrice, maxPrice);
    }

    // Index a single product
    public void indexProduct(Product product) {
        ProductDocument document = convertToDocument(product);
        productSearchRepository.save(document);
        log.info("Indexed product: {}", product.getName());
    }

    // Delete product from index
    public void deleteProduct(Long productId) {
        productSearchRepository.deleteById(productId);
        log.info("Deleted product from index: {}", productId);
    }

    private ProductDocument convertToDocument(Product product) {
        return ProductDocument.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .categoryName(product.getCategoryName())
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .imageUrl(product.getImageUrl())
                .price(product.getPrice())
                .insertDate(product.getInsertDate() != null ? product.getInsertDate().toString() : null)
                .build();
    }
}
