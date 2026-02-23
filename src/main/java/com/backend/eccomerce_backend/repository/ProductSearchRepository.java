package com.backend.eccomerce_backend.repository;

import com.backend.eccomerce_backend.document.ProductDocument;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, Long> {

    // Simple multi-match search across name and description
    List<ProductDocument> findByNameContainingOrDescriptionContaining(String name, String description);

    // Fuzzy search (handles typos like "iphnoe" -> "iphone")
    @Query("{" +
            "  \"multi_match\": {" +
            "    \"query\": \"?0\"," +
            "    \"fields\": [\"name^3\", \"description\", \"categoryName\"]," +
            "    \"fuzziness\": \"AUTO\"," +
            "    \"prefix_length\": 2" +
            "  }" +
            "}")
    List<ProductDocument> fuzzySearch(String keyword);

    // Advanced search with boosting (name matches rank higher)
    @Query("{" +
            "  \"bool\": {" +
            "    \"should\": [" +
            "      { \"match\": { \"name\": { \"query\": \"?0\", \"boost\": 3.0 } } }," +
            "      { \"match\": { \"description\": { \"query\": \"?0\", \"boost\": 1.0 } } }," +
            "      { \"match\": { \"categoryName\": { \"query\": \"?0\", \"boost\": 2.0 } } }" +
            "    ]" +
            "  }" +
            "}")
    List<ProductDocument> advancedSearch(String keyword);

    // Search with category filter
    List<ProductDocument> findByCategoryName(String categoryName);

    // Price range search
    List<ProductDocument> findByPriceBetween(Double minPrice, Double maxPrice);
}
