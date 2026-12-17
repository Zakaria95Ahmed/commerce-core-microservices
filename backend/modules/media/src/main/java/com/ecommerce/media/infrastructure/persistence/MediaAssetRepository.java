package com.ecommerce.media.infrastructure.persistence;

import com.ecommerce.media.domain.entity.MediaAsset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

    Page<MediaAsset> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Optional<MediaAsset> findByPublicUrl(String publicUrl);
}