package com.urlshortener.url;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UrlRepository extends JpaRepository<UrlEntity, Long> {

    /** Next number from the database sequence. Safe with many app instances. */
    @Query(value = "select nextval('url_code_seq')", nativeQuery = true)
    long nextSequenceValue();

    Optional<UrlEntity> findByCode(String code);
}
