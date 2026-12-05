package com.clothshop;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.util.List;

/** Optional demo products. Set shop.load-samples=true to try the site with sample items. */
@Component
public class DataLoader implements CommandLineRunner {
    private final ProductRepository repo;
    @Value("${shop.load-samples:false}") private boolean load;

    public DataLoader(ProductRepository repo) { this.repo = repo; }

    private static String img(String color, String text) {
        return "https://placehold.co/800x1000/" + color + "/ffffff?text=" + text.replace(" ", "+");
    }

    @Override
    public void run(String... args) {
        if (!load || repo.count() > 0) return;
        repo.save(new Product("Red Silk Saree", "Sarees", "Red", "Silk",
                "Soft silk saree with golden border. Good for weddings and festivals.", 2499, 5,
                List.of(img("a61c2b", "Saree 1"), img("8c1523", "Saree 2"), img("c0392b", "Saree 3"))));
        repo.save(new Product("Kids Party Frock", "Kids Wear", "Pink", "Cotton blend",
                "Pretty frock for girls aged 3 to 6.", 599, 2,
                List.of(img("d81b60", "Frock 1"), img("ad1457", "Frock 2"), img("e91e63", "Frock 3"))));
        repo.save(new Product("Soft Bath Towel", "Towels", "Yellow", "Cotton",
                "Thick, soft and quick drying. Size 30x60 inch.", 349, 20,
                List.of(img("f9a825", "Towel 1"), img("f57f17", "Towel 2"), img("fbc02d", "Towel 3"))));
    }
}
