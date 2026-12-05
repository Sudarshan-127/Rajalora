package com.clothshop;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.*;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private static final int MAX_PHOTOS = 4;

    private final ProductRepository repo;
    private final ImageStorageService storage;
    private final AiService ai;

    @Value("${shop.name}") private String shopName;

    public AdminController(ProductRepository repo, ImageStorageService storage, AiService ai) {
        this.repo = repo; this.storage = storage; this.ai = ai;
    }

    @ModelAttribute
    public void common(Model m) {
        m.addAttribute("shopName", shopName);
        m.addAttribute("categories", PublicController.CATEGORIES);
    }

    // ---------- dashboard ----------
    @GetMapping
    public String dashboard(Model m) {
        List<Product> all = repo.findAll(Sort.by(Sort.Direction.DESC, "id"));
        m.addAttribute("products", all);
        m.addAttribute("total", all.size());
        m.addAttribute("low", all.stream().filter(p -> p.getStock() > 0 && p.getStock() <= 3).count());
        m.addAttribute("soldOut", all.stream().filter(p -> p.getStock() == 0).count());
        return "admin/dashboard";
    }

    // ---------- step 1: choose photos ----------
    @GetMapping("/products/new")
    public String newProduct(Model m) {
        m.addAttribute("aiEnabled", ai.isEnabled());
        return "admin/upload";
    }

    // ---------- step 2: save photos, ask AI, show pre-filled form ----------
    @PostMapping("/products/analyze")
    public String analyze(@RequestParam("photos") MultipartFile[] photos, Model m, RedirectAttributes ra) {
        List<MultipartFile> files = Arrays.stream(photos).filter(f -> !f.isEmpty()).toList();
        if (files.isEmpty() || files.size() > MAX_PHOTOS) {
            ra.addFlashAttribute("error", "Please choose 1 to 4 photos.");
            return "redirect:/admin/products/new";
        }
        List<String> urls;
        try {
            urls = storage.saveAll(files);
        } catch (IllegalArgumentException | IOException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/products/new";
        }
        AiService.Result r = ai.analyze(urls);
        Product p = new Product();
        p.setImageUrls(new ArrayList<>(urls));
        p.setName(r.name());
        p.setCategory(r.category());
        p.setColor(r.color());
        p.setFabric(r.fabric());
        p.setDescription(r.description());
        m.addAttribute("product", p);
        m.addAttribute("aiMessage", r.message());
        return "admin/product-form";
    }

    // ---------- edit ----------
    @GetMapping("/products/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        Product p = repo.findById(id).orElse(null);
        if (p == null) return "redirect:/admin";
        m.addAttribute("product", p);
        return "admin/product-form";
    }

    // ---------- save (new or edited) ----------
    @PostMapping("/products/save")
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String name,
                       @RequestParam(defaultValue = "") String category,
                       @RequestParam(defaultValue = "") String color,
                       @RequestParam(defaultValue = "") String fabric,
                       @RequestParam(defaultValue = "") String sizes,
                       @RequestParam(defaultValue = "") String description,
                       @RequestParam double price,
                       @RequestParam int stock,
                       @RequestParam(required = false) List<String> imageUrls,
                       @RequestParam(required = false) MultipartFile[] newPhotos,
                       Model m, RedirectAttributes ra) {

        List<String> kept = new ArrayList<>();
        if (imageUrls != null) {
            for (String u : imageUrls) {
                if (storage.isUploadUrl(u) || u.startsWith("https://placehold.co/")) kept.add(u);
            }
        }
        List<MultipartFile> added = newPhotos == null ? List.of()
                : Arrays.stream(newPhotos).filter(f -> !f.isEmpty()).toList();

        Product p = new Product();
        p.setId(id);
        p.setName(name.trim());
        p.setCategory(category);
        p.setColor(color.trim());
        p.setFabric(fabric.trim());
        p.setSizes(sizes.trim());
        p.setDescription(description.trim());
        p.setPrice(price);
        p.setStock(stock);
        p.setImageUrls(kept);

        String error = null;
        if (p.getName().isEmpty()) error = "Please enter the product name.";
        else if (!PublicController.CATEGORIES.contains(category)) error = "Please choose a section.";
        else if (price < 0 || stock < 0) error = "Price and stock cannot be negative.";
        else if (kept.size() + added.size() == 0) error = "Keep or add at least 1 photo.";
        else if (kept.size() + added.size() > MAX_PHOTOS) error = "A product can have at most 4 photos.";
        if (error != null) {
            m.addAttribute("product", p);
            m.addAttribute("error", error);
            return "admin/product-form";
        }

        Product existing = id == null ? null : repo.findById(id).orElse(null);
        if (id != null && existing == null) return "redirect:/admin";

        try {
            kept.addAll(storage.saveAll(added));
        } catch (IllegalArgumentException | IOException e) {
            m.addAttribute("product", p);
            m.addAttribute("error", e.getMessage());
            return "admin/product-form";
        }
        repo.save(p);
        if (existing != null) {
            existing.getImageUrls().stream().filter(u -> !kept.contains(u)).forEach(storage::delete);
        }
        ra.addFlashAttribute("msg", "\"" + p.getName() + "\" saved.");
        return "redirect:/admin";
    }

    // ---------- delete ----------
    @PostMapping("/products/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        repo.findById(id).ifPresent(p -> {
            p.getImageUrls().forEach(storage::delete);
            repo.delete(p);
            ra.addFlashAttribute("msg", "\"" + p.getName() + "\" deleted.");
        });
        return "redirect:/admin";
    }
}
