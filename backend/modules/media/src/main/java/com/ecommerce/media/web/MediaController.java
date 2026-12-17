package com.ecommerce.media.web;

import com.ecommerce.media.application.MediaStorageService;
import com.ecommerce.media.web.dto.MediaAssetResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/media")
public class MediaController {

    private final MediaStorageService mediaStorageService;

    public MediaController(MediaStorageService mediaStorageService) {
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('media:upload')")
    public ResponseEntity<MediaAssetResponse> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "altTextAr", required = false) String altTextAr,
            @RequestParam(value = "altTextEn", required = false) String altTextEn
    ) {
        MediaAssetResponse created = mediaStorageService.store(file, altTextAr, altTextEn);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('product:read')")
    public List<MediaAssetResponse> list(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "30") int size
    ) {
        return mediaStorageService.listRecent(page, size);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('media:delete')")
    public ResponseEntity<Void> delete(@PathVariable("id") UUID id) {
        mediaStorageService.deleteAsset(id);
        return ResponseEntity.noContent().build();
    }
}