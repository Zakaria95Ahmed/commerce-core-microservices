package com.ecommerce.media.api;

public interface MediaCleanupFacade {

    void releaseAndDeleteIfUnusedByUrl(String publicUrl);
}