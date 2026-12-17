package com.ecommerce.media.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "media_asset", schema = "media")
public class MediaAsset {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "stored_filename", nullable = false, unique = true, length = 255)
    private String storedFilename;

    @Column(name = "public_url", nullable = false, length = 500)
    private String publicUrl;

    @Column(name = "mime_type", nullable = false, length = 100)
    private String mimeType;

    @Column(name = "media_kind", nullable = false, length = 20)
    private String mediaKind;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "alt_text_ar", length = 255)
    private String altTextAr;

    @Column(name = "alt_text_en", length = 255)
    private String altTextEn;

    @Column(name = "reference_count", nullable = false)
    private int referenceCount;

    @Column(name = "uploaded_by")
    private UUID uploadedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected MediaAsset() {
        // Required by JPA
    }

    private MediaAsset(
            UUID id,
            String originalFilename,
            String storedFilename,
            String publicUrl,
            String mimeType,
            String mediaKind,
            long sizeBytes,
            String altTextAr,
            String altTextEn,
            UUID uploadedBy,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.originalFilename = Objects.requireNonNull(originalFilename, "originalFilename is required");
        this.storedFilename = Objects.requireNonNull(storedFilename, "storedFilename is required");
        this.publicUrl = Objects.requireNonNull(publicUrl, "publicUrl is required");
        this.mimeType = Objects.requireNonNull(mimeType, "mimeType is required");
        this.mediaKind = Objects.requireNonNull(mediaKind, "mediaKind is required");
        this.sizeBytes = sizeBytes;
        this.altTextAr = altTextAr;
        this.altTextEn = altTextEn;
        this.referenceCount = 0;
        this.uploadedBy = uploadedBy;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static MediaAsset create(
            UUID id,
            String originalFilename,
            String storedFilename,
            String publicUrl,
            String mimeType,
            String mediaKind,
            long sizeBytes,
            String altTextAr,
            String altTextEn,
            UUID uploadedBy,
            Instant createdAt
    ) {
        return new MediaAsset(
                id,
                originalFilename,
                storedFilename,
                publicUrl,
                mimeType,
                mediaKind,
                sizeBytes,
                altTextAr,
                altTextEn,
                uploadedBy,
                createdAt
        );
    }

    public void incrementReference() {
        this.referenceCount++;
    }

    public void decrementReference() {
        if (this.referenceCount > 0) {
            this.referenceCount--;
        }
    }

    public boolean isInUse() {
        return this.referenceCount > 0;
    }

    public UUID getId() { return id; }
    public String getOriginalFilename() { return originalFilename; }
    public String getStoredFilename() { return storedFilename; }
    public String getPublicUrl() { return publicUrl; }
    public String getMimeType() { return mimeType; }
    public String getMediaKind() { return mediaKind; }
    public long getSizeBytes() { return sizeBytes; }
    public String getAltTextAr() { return altTextAr; }
    public String getAltTextEn() { return altTextEn; }
    public int getReferenceCount() { return referenceCount; }
    public UUID getUploadedBy() { return uploadedBy; }
    public Instant getCreatedAt() { return createdAt; }
}