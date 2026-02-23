package com.backend.eccomerce_backend.config;

import com.backend.eccomerce_backend.model.Category;
import com.backend.eccomerce_backend.model.Product;
import com.backend.eccomerce_backend.repository.CategoryRepository;
import com.backend.eccomerce_backend.repository.ProductRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataLoader implements CommandLineRunner {

    private final CategoryRepository categoryRepo;
    private final ProductRepository productRepo;

    public DataLoader(CategoryRepository categoryRepo, ProductRepository productRepo) {
        this.categoryRepo = categoryRepo;
        this.productRepo = productRepo;
    }

    @Override
    public void run(String... args) throws Exception {

        ObjectMapper mapper = new ObjectMapper();

        // -------------------------
        // Load Categories JSON
        // -------------------------
        if (categoryRepo.count() == 0) {
            InputStream categoryStream = new ClassPathResource("data/category-data.json").getInputStream();
            List<Category> categories = mapper.readValue(categoryStream, new TypeReference<List<Category>>() {});

            categories.forEach(c -> c.setInsertDate(LocalDateTime.now()));
            categoryRepo.saveAll(categories);

            System.out.println("✔ Categories inserted from JSON");
        }

        // -------------------------
        // Load Products JSON
        // -------------------------
        if (productRepo.count() == 0) {
            InputStream productStream = new ClassPathResource("data/product-data.json").getInputStream();
            List<Product> products = mapper.readValue(productStream, new TypeReference<List<Product>>() {});

            for (Product p : products) {
                // set created date
                p.setInsertDate(LocalDateTime.now());

                // map categoryId → real Category
                Category category = categoryRepo.findById(p.getCategory().getId())
                        .orElse(null);

                p.setCategory(category);
            }

            productRepo.saveAll(products);

            System.out.println("✔ Products inserted from JSON");
        }
    }
}
