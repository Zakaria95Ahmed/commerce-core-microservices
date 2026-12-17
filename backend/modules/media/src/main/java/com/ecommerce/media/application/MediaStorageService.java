package com.ecommerce.media.application;

import com.ecommerce.media.api.MediaCleanupFacade;
import com.ecommerce.media.domain.entity.MediaAsset;
import com.ecommerce.media.infrastructure.persistence.MediaAssetRepository;
import com.ecommerce.media.web.dto.MediaAssetResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaStorageService implements MediaCleanupFacade {

    public static final long MAX_IMAGE_BYTES = 15L * 1024L * 1024L;  // 15MB
    public static final long MAX_AUDIO_BYTES = 25L * 1024L * 1024L;  // 25MB
    public static final long MAX_VIDEO_BYTES = 100L * 1024L * 1024L; // 100MB

    private static final Set<String> ALLOWED_IMAGE_MIMES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif",
            "image/avif",
            "image/bmp",
            "image/tiff"
    );

    private static final Set<String> ALLOWED_AUDIO_MIMES = Set.of(
            "audio/mpeg",
            "audio/wav",
            "audio/ogg",
            "audio/mp4",
            "audio/aac"
    );

    private static final Set<String> ALLOWED_VIDEO_MIMES = Set.of(
            "video/mp4",
            "video/webm",
            "video/quicktime"
    );

    private final MediaAssetRepository mediaAssetRepository;
    private final Path storageRoot;

    public MediaStorageService(
            MediaAssetRepository mediaAssetRepository,
            @Value("${app.media.storage-dir:./storage/media}") String storageDir
    ) {
        this.mediaAssetRepository = mediaAssetRepository;
        this.storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    @Transactional
    public MediaAssetResponse store(MultipartFile file, String altTextAr, String altTextEn) {
        if (file == null || file.isEmpty()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Uploaded file must not be empty");
        }

        String originalName = sanitizeFilename(file.getOriginalFilename());
        String lowerName = originalName.toLowerCase(Locale.ROOT);
        String declaredMime = normalizeMimeAlias(file.getContentType());

        // Strict SVG and executable prohibition per security policy
        if ("image/svg+xml".equals(declaredMime)
                || lowerName.endsWith(".svg")
                || lowerName.endsWith(".svgz")
                || lowerName.endsWith(".exe")
                || lowerName.endsWith(".sh")
                || lowerName.endsWith(".bat")
                || lowerName.endsWith(".ps1")
                || lowerName.endsWith(".js")
                || lowerName.endsWith(".html")) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "File type is prohibited by security policy"
            );
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Unable to read uploaded file");
        }

        // Mandatory Magic-Bytes signature verification (never trust spoofed Content-Type or filename)
        String detectedMime = detectMimeFromMagicBytes(content, declaredMime, lowerName);
        if (detectedMime == null || !isAllowedAny(detectedMime)) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "Unsupported or unrecognized file signature"
            );
        }

        if (!declaredMime.isBlank() && !isDeclaredCompatible(declaredMime, detectedMime)) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "File content signature does not match declared MIME type"
            );
        }

        String mediaKind;
        String extension;
        if (ALLOWED_IMAGE_MIMES.contains(detectedMime)) {
            if (content.length > MAX_IMAGE_BYTES) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Image exceeds 15MB limit");
            }
            mediaKind = "IMAGE";
            extension = extensionForImage(detectedMime, lowerName);
        } else if (ALLOWED_AUDIO_MIMES.contains(detectedMime)) {
            if (content.length > MAX_AUDIO_BYTES) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Audio file exceeds 25MB limit");
            }
            mediaKind = "AUDIO";
            extension = extensionForAudio(detectedMime, lowerName);
        } else if (ALLOWED_VIDEO_MIMES.contains(detectedMime)) {
            if (content.length > MAX_VIDEO_BYTES) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Video exceeds 100MB limit");
            }
            mediaKind = "VIDEO";
            extension = extensionForVideo(detectedMime, lowerName);
        } else {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Unsupported media type");
        }

        UUID assetId = UUID.randomUUID();
        String storedFilename = assetId + extension;
        Path targetPath = storageRoot.resolve(storedFilename).normalize();
        if (!targetPath.startsWith(storageRoot)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Invalid storage path");
        }

        try {
            Files.createDirectories(storageRoot);
            Files.write(targetPath, content, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write media asset to storage", e);
        }

        UUID uploaderId = AuthenticatedUser.current().map(AuthenticatedUser::userId).orElse(null);
        String publicUrl = "/media/" + storedFilename;

        MediaAsset asset = MediaAsset.create(
                assetId,
                originalName,
                storedFilename,
                publicUrl,
                detectedMime,
                mediaKind,
                content.length,
                trimOrNull(altTextAr),
                trimOrNull(altTextEn),
                uploaderId,
                Instant.now()
        );

        MediaAsset saved = mediaAssetRepository.save(asset);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<MediaAssetResponse> listRecent(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<MediaAsset> result = mediaAssetRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(safePage, safeSize));
        return result.getContent().stream().map(this::toResponse).toList();
    }

    @Transactional
    public void attachReferenceByUrl(String publicUrl) {
        if (publicUrl == null || publicUrl.isBlank()) {
            return;
        }
        mediaAssetRepository.findByPublicUrl(publicUrl.trim()).ifPresent(asset -> {
            asset.incrementReference();
            mediaAssetRepository.save(asset);
        });
    }

    @Transactional
    public void releaseReferenceByUrl(String publicUrl) {
        if (publicUrl == null || publicUrl.isBlank()) {
            return;
        }
        mediaAssetRepository.findByPublicUrl(publicUrl.trim()).ifPresent(asset -> {
            asset.decrementReference();
            mediaAssetRepository.save(asset);
        });
    }

    @Override
    @Transactional
    public void releaseAndDeleteIfUnusedByUrl(String publicUrl) {
        if (publicUrl == null || publicUrl.isBlank()) {
            return;
        }
        mediaAssetRepository.findByPublicUrl(publicUrl.trim()).ifPresent(asset -> {
            asset.decrementReference();
            if (!asset.isInUse()) {
                Path filePath = storageRoot.resolve(asset.getStoredFilename()).normalize();
                if (filePath.startsWith(storageRoot)) {
                    try {
                        Files.deleteIfExists(filePath);
                    } catch (IOException ignored) {
                        // Best-effort cleanup of unreferenced local file
                    }
                }
                mediaAssetRepository.delete(asset);
            } else {
                mediaAssetRepository.save(asset);
            }
        });
    }

    @Transactional
    public void deleteAsset(UUID assetId) {
        MediaAsset asset = mediaAssetRepository.findById(assetId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "Media asset not found"));

        if (asset.isInUse()) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "MEDIA_IN_USE",
                    "Media asset cannot be deleted while referenced by active content",
                    Map.of("assetId", assetId, "referenceCount", asset.getReferenceCount())
            );
        }

        Path filePath = storageRoot.resolve(asset.getStoredFilename()).normalize();
        if (filePath.startsWith(storageRoot)) {
            try {
                Files.deleteIfExists(filePath);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to delete media file from storage", e);
            }
        }
        mediaAssetRepository.delete(asset);
    }

    private MediaAssetResponse toResponse(MediaAsset asset) {
        return new MediaAssetResponse(
                asset.getId(),
                asset.getOriginalFilename(),
                asset.getStoredFilename(),
                asset.getPublicUrl(),
                asset.getMimeType(),
                asset.getMediaKind(),
                asset.getSizeBytes(),
                asset.getAltTextAr(),
                asset.getAltTextEn(),
                asset.getReferenceCount(),
                asset.getCreatedAt()
        );
    }

    private static boolean isAllowedAny(String mime) {
        if (mime == null || mime.isBlank()) return false;
        return ALLOWED_IMAGE_MIMES.contains(mime)
                || ALLOWED_AUDIO_MIMES.contains(mime)
                || ALLOWED_VIDEO_MIMES.contains(mime);
    }

    private static boolean isDeclaredCompatible(String declaredMime, String detectedMime) {
        if (declaredMime.equals(detectedMime) || "application/octet-stream".equals(declaredMime)) {
            return true;
        }
        if (ALLOWED_IMAGE_MIMES.contains(declaredMime) && ALLOWED_IMAGE_MIMES.contains(detectedMime)) {
            return true;
        }
        if (ALLOWED_AUDIO_MIMES.contains(declaredMime) && ALLOWED_AUDIO_MIMES.contains(detectedMime)) {
            return true;
        }
        if (ALLOWED_VIDEO_MIMES.contains(declaredMime) && ALLOWED_VIDEO_MIMES.contains(detectedMime)) {
            return true;
        }
        // Container overlap: MP4/M4A/MOV and OGG/WEBM
        return ("audio/mp4".equals(declaredMime) && "video/mp4".equals(detectedMime))
                || ("video/mp4".equals(declaredMime) && "audio/mp4".equals(detectedMime))
                || ("audio/webm".equals(declaredMime) && "video/webm".equals(detectedMime));
    }

    private static String detectMimeFromMagicBytes(byte[] bytes, String declaredMime, String lowerName) {
        // JPEG
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        // PNG
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return "image/png";
        }
        // GIF
        if (bytes.length >= 6
                && bytes[0] == 'G'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == '8'
                && (bytes[4] == '7' || bytes[4] == '9')
                && bytes[5] == 'a') {
            return "image/gif";
        }
        // RIFF: WEBP or WAV
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F') {
            if (bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
                return "image/webp";
            }
            if (bytes[8] == 'W' && bytes[9] == 'A' && bytes[10] == 'V' && bytes[11] == 'E') {
                return "audio/wav";
            }
        }
        // BMP (verify 'BM' + valid DIB header size)
        if (bytes.length >= 18 && bytes[0] == 'B' && bytes[1] == 'M'
                && bytes[15] == 0 && bytes[16] == 0 && bytes[17] == 0) {
            int dibSize = bytes[14] & 0xFF;
            if (dibSize == 12 || dibSize == 40 || dibSize == 52 || dibSize == 56 || dibSize == 108 || dibSize == 124) {
                return "image/bmp";
            }
        }
        // TIFF
        if (bytes.length >= 4 && ((bytes[0] == 'I' && bytes[1] == 'I' && bytes[2] == 42 && bytes[3] == 0)
                || (bytes[0] == 'M' && bytes[1] == 'M' && bytes[2] == 0 && bytes[3] == 42))) {
            return "image/tiff";
        }
        // OGG Audio
        if (bytes.length >= 4 && bytes[0] == 'O' && bytes[1] == 'g' && bytes[2] == 'g' && bytes[3] == 'S') {
            return "audio/ogg";
        }
        // MP3 (ID3 tag)
        if (bytes.length >= 3 && bytes[0] == 'I' && bytes[1] == 'D' && bytes[2] == '3') {
            return "audio/mpeg";
        }
        // AAC (ADTS syncword 0xFFF, layer 00)
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && ((bytes[1] & 0xF6) == 0xF0)) {
            return "audio/aac";
        }
        // MP3 (raw MPEG audio frame sync, non-zero layer)
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && ((bytes[1] & 0xE0) == 0xE0) && ((bytes[1] & 0x06) != 0x00)) {
            return "audio/mpeg";
        }
        // WebM (EBML header)
        if (bytes.length >= 4
                && (bytes[0] & 0xFF) == 0x1A
                && (bytes[1] & 0xFF) == 0x45
                && (bytes[2] & 0xFF) == 0xDF
                && (bytes[3] & 0xFF) == 0xA3) {
            return "video/webm";
        }
        // ISO Base Media (AVIF, M4A, MOV, MP4)
        if (bytes.length >= 12 && bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p') {
            String brand = new String(bytes, 8, 4, StandardCharsets.US_ASCII);
            if ("avif".equals(brand) || "avis".equals(brand) || ("mif1".equals(brand) && lowerName.endsWith(".avif"))) {
                return "image/avif";
            }
            if ("M4A ".equals(brand) || "M4B ".equals(brand) || lowerName.endsWith(".m4a") || "audio/mp4".equals(declaredMime)) {
                return "audio/mp4";
            }
            if ("qt  ".equals(brand) || lowerName.endsWith(".mov") || "video/quicktime".equals(declaredMime)) {
                return "video/quicktime";
            }
            return "video/mp4";
        }
        return null;
    }

    private static String normalizeMimeAlias(String mime) {
        if (mime == null) return "";
        String clean = mime.trim().toLowerCase(Locale.ROOT);
        return switch (clean) {
            case "image/jpg", "image/pjpeg" -> "image/jpeg";
            case "audio/mp3" -> "audio/mpeg";
            case "audio/x-wav", "audio/wave" -> "audio/wav";
            case "audio/x-m4a", "audio/m4a" -> "audio/mp4";
            default -> clean;
        };
    }

    private static String extensionForImage(String mime, String lowerName) {
        return switch (mime) {
            case "image/jpeg" -> lowerName.endsWith(".jpeg") ? ".jpeg" : ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            case "image/avif" -> ".avif";
            case "image/bmp" -> ".bmp";
            case "image/tiff" -> lowerName.endsWith(".tif") ? ".tif" : ".tiff";
            default -> ".png";
        };
    }

    private static String extensionForAudio(String mime, String lowerName) {
        return switch (mime) {
            case "audio/mpeg" -> ".mp3";
            case "audio/wav" -> ".wav";
            case "audio/ogg" -> lowerName.endsWith(".oga") ? ".oga" : ".ogg";
            case "audio/mp4" -> ".m4a";
            case "audio/aac" -> ".aac";
            default -> ".mp3";
        };
    }

    private static String extensionForVideo(String mime, String lowerName) {
        return switch (mime) {
            case "video/webm" -> ".webm";
            case "video/quicktime" -> ".mov";
            default -> ".mp4";
        };
    }

    private static String sanitizeFilename(String raw) {
        if (raw == null || raw.isBlank()) {
            return "upload.bin";
        }
        String base = Paths.get(raw).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}