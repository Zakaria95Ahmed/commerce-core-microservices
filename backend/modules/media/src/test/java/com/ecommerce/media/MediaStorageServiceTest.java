package com.ecommerce.media;

import com.ecommerce.media.application.MediaStorageService;
import com.ecommerce.media.domain.entity.MediaAsset;
import com.ecommerce.media.infrastructure.persistence.MediaAssetRepository;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MediaStorageServiceTest {

    @Mock
    private MediaAssetRepository repository;

    @TempDir
    Path tempDir;

    private MediaStorageService service;

    @BeforeEach
    void setUp() {
        service = new MediaStorageService(repository, tempDir.toString());
    }

    @Test
    void shouldRejectSvgUploadsImmediately() {
        MockMultipartFile svg = new MockMultipartFile(
                "file",
                "banner.svg",
                "image/svg+xml",
                "<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> service.store(svg, "شعار", "Logo"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void shouldRejectDisguisedExecutableWithSpoofedPngMime() {
        MockMultipartFile fakePng = new MockMultipartFile(
                "file",
                "payload.png",
                "image/png",
                "MZ-not-a-real-png-header".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> service.store(fakePng, null, null))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("signature");
    }

    @Test
    void shouldStoreValidPngAndBlockDeletionWhenInUse() {
        byte[] validPngHeader = new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
        MockMultipartFile png = new MockMultipartFile("file", "watch.png", "image/png", validPngHeader);
        when(repository.save(any(MediaAsset.class))).thenAnswer(inv -> inv.getArgument(0));

        var saved = service.store(png, "ساعة ذكية", "Smart Watch");
        assertThat(saved.publicUrl()).startsWith("/media/").endsWith(".png");
        assertThat(saved.mediaKind()).isEqualTo("IMAGE");

        UUID assetId = saved.id();
        MediaAsset inUseAsset = MediaAsset.create(
                assetId, "watch.png", saved.storedFilename(), saved.publicUrl(),
                "image/png", "IMAGE", validPngHeader.length, "ساعة", "Watch", null, Instant.now()
        );
        inUseAsset.incrementReference();
        when(repository.findById(assetId)).thenReturn(Optional.of(inUseAsset));

        assertThatThrownBy(() -> service.deleteAsset(assetId))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(de.getCode()).isEqualTo("MEDIA_IN_USE");
                });
        verify(repository, never()).delete(any());
    }
}