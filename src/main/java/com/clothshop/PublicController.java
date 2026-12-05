package com.clothshop;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PublicController {

    public static final List<String> CATEGORIES =
            List.of("Sarees", "Kids Wear", "Towels", "Men", "Women");

    private final ProductRepository repo;

    @Value("${shop.name}") private String shopName;
    @Value("${shop.whatsapp}") private String whatsapp;
    @Value("${shop.address}") private String address;

    public PublicController(ProductRepository repo) { this.repo = repo; }

    @ModelAttribute
    public void common(Model model) {
        model.addAttribute("shopName", shopName);
        model.addAttribute("shopAddress", address);
        model.addAttribute("whatsapp", whatsapp);
        model.addAttribute("categories", CATEGORIES);
    }

    @GetMapping("/")
    public String home(Model model) {
        Map<String, Long> counts = new LinkedHashMap<>();
        Map<String, String> catImages = new HashMap<>();
        for (String c : CATEGORIES) {
            counts.put(c, repo.countByCategory(c));
            repo.findFirstByCategoryOrderByIdDesc(c).ifPresent(p -> catImages.put(c, p.getFirstImage()));
        }
        model.addAttribute("counts", counts);
        model.addAttribute("catImages", catImages);
        model.addAttribute("latest", repo.findTop8ByOrderByIdDesc());
        return "index";
    }

    @GetMapping("/category/{name}")
    public String category(@PathVariable String name, Model model) {
        model.addAttribute("current", name);
        model.addAttribute("products", repo.findByCategoryOrderByIdDesc(name));
        return "category";
    }

    @GetMapping("/search")
    public String search(@RequestParam(defaultValue = "") String q, Model model) {
        String term = q.trim();
        model.addAttribute("current", term.isEmpty() ? "Search" : "Results for \"" + term + "\"");
        model.addAttribute("products", term.isEmpty() ? List.of() : repo.search(term));
        return "category";
    }

    @GetMapping("/product/{id}")
    public String product(@PathVariable Long id, Model model) {
        Product p = repo.findById(id).orElse(null);
        if (p == null) return "redirect:/";
        String text = "Hello, I want to order: " + p.getName() + " (Rs. " + (int) p.getPrice() + ")";
        model.addAttribute("p", p);
        model.addAttribute("related", repo.findTop4ByCategoryAndIdNotOrderByIdDesc(p.getCategory(), p.getId()));
        model.addAttribute("waLink", "https://wa.me/" + whatsapp + "?text="
                + UriUtils.encodeQueryParam(text, StandardCharsets.UTF_8));
        return "product";
    }

    @GetMapping("/login")
    public String login() { return "login"; }
}
