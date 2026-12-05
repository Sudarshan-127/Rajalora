package com.clothshop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

/** Asks Claude to read the product photos and suggest the details. Called once, at upload time. */
@Service
public class AiService {
    private static final Logger log = LoggerFactory.getLogger(AiService.class);
    private static final String PROMPT =
        "These photos show ONE clothing item from an Indian cloth shop, from different angles. " +
        "Reply with ONLY a JSON object with these keys: " +
        "name (short product name, max 6 words), " +
        "category (exactly one of: Sarees, Kids Wear, Towels, Men, Women), " +
        "color (main colour), fabric (best guess, such as Cotton, Silk, Polyester), " +
        "description (2 short sentences in simple English; describe only what you can see; no price). " +
        "No markdown and no extra text.";

    public record Result(String name, String category, String color, String fabric,
                         String description, String message) {}

    private final ImageStorageService storage;
    private final ObjectMapper mapper = new ObjectMapper();
    private final RestClient http;

    @Value("${anthropic.api.key:}") private String apiKey;
    @Value("${anthropic.model}") private String model;

    public AiService(ImageStorageService storage) {
        this.storage = storage;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(10_000);
        f.setReadTimeout(60_000);
        this.http = RestClient.builder().requestFactory(f).build();
    }

    public boolean isEnabled() { return apiKey != null && !apiKey.isBlank(); }

    private Result empty(String msg) { return new Result("", "", "", "", "", msg); }

    public Result analyze(List<String> imageUrls) {
        if (!isEnabled()) return empty("AI is not switched on, so please fill in the details yourself.");
        try {
            List<Map<String, Object>> content = new ArrayList<>();
            for (String url : imageUrls) {
                content.add(Map.of("type", "image", "source", Map.of(
                        "type", "base64", "media_type", "image/jpeg",
                        "data", Base64.getEncoder().encodeToString(storage.read(url)))));
            }
            content.add(Map.of("type", "text", "text", PROMPT));
            Map<String, Object> body = Map.of("model", model, "max_tokens", 600,
                    "messages", List.of(Map.of("role", "user", "content", content)));

            String resp = http.post().uri("https://api.anthropic.com/v1/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .body(body).retrieve().body(String.class);

            String text = mapper.readTree(resp).path("content").path(0).path("text").asText();
            JsonNode j = mapper.readTree(text.substring(text.indexOf('{'), text.lastIndexOf('}') + 1));
            String category = j.path("category").asText("");
            if (!PublicController.CATEGORIES.contains(category)) category = "";
            return new Result(j.path("name").asText(""), category, j.path("color").asText(""),
                    j.path("fabric").asText(""), j.path("description").asText(""),
                    "AI suggested these details from your photos. Please check them before saving.");
        } catch (Exception e) {
            log.warn("AI analysis failed: {}", e.toString());
            return empty("AI could not read the photos this time. Please fill in the details yourself.");
        }
    }
}
