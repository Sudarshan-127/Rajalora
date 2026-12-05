package com.clothshop;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String category;
    private String color;
    private String fabric;
    private String sizes;          // e.g. "S, M, L" or "5.5 m"

    @Column(length = 1000)
    private String description;

    private double price;
    private int stock;

    @ElementCollection(fetch = FetchType.EAGER)
    private List<String> imageUrls = new ArrayList<>();

    public Product() {}

    public Product(String name, String category, String color, String fabric,
                   String description, double price, int stock, List<String> imageUrls) {
        this.name = name; this.category = category; this.color = color;
        this.fabric = fabric; this.description = description;
        this.price = price; this.stock = stock; this.imageUrls = new ArrayList<>(imageUrls);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getFabric() { return fabric; }
    public void setFabric(String fabric) { this.fabric = fabric; }
    public String getSizes() { return sizes; }
    public void setSizes(String sizes) { this.sizes = sizes; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    /** Short line like "Red · Silk" for cards. */
    public String getMeta() {
        StringBuilder sb = new StringBuilder();
        if (color != null && !color.isBlank()) sb.append(color.trim());
        if (fabric != null && !fabric.isBlank()) {
            if (sb.length() > 0) sb.append(" \u00b7 ");
            sb.append(fabric.trim());
        }
        return sb.toString();
    }

    public String getFirstImage() {
        return imageUrls == null || imageUrls.isEmpty() ? "" : imageUrls.get(0);
    }
}
