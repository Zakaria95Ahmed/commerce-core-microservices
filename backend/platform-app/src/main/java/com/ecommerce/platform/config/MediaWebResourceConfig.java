package com.ecommerce.platform.config;

import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.Set;

@Configuration
public class MediaWebResourceConfig implements WebMvcConfigurer {

    private final Path storageRoot;

    public MediaWebResourceConfig(@Value("${app.media.storage-dir:./storage/media}") String storageDir) {
        this.storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        Set<String> locations = new LinkedHashSet<>();
        locations.add(toDirUri(storageRoot));
        // Fallback locations in case dev runs launched from backend/ vs backend/platform-app/
        locations.add(toDirUri(Paths.get("./storage/media").toAbsolutePath().normalize()));
        locations.add(toDirUri(Paths.get("../storage/media").toAbsolutePath().normalize()));
        locations.add(toDirUri(Paths.get("./platform-app/storage/media").toAbsolutePath().normalize()));

        registry.addResourceHandler("/media/**")
                .addResourceLocations(locations.toArray(String[]::new));
    }

    private static String toDirUri(Path path) {
        String uri = path.toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }
}