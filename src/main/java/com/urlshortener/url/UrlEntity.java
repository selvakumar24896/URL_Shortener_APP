package com.urlshortener.url;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import org.springframework.data.domain.Persistable;

/**
 * One row of the urls table. The id (sequence_value) comes from the database sequence,
 * not from JPA, so we implement Persistable to tell Spring Data this is a new row
 * (otherwise it would run an extra SELECT before every insert).
 */
@Entity
@Table(name = "urls")
public class UrlEntity implements Persistable<Long> {

    @Id
    @Column(name = "sequence_value")
    private Long sequenceValue;

    @Column(name = "code", nullable = false, length = 7)
    private String code;

    @Column(name = "original_url", nullable = false, length = 2048)
    private String originalUrl;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "secret_token_hash", nullable = false, length = 64)
    private String secretTokenHash;

    @Transient
    private boolean isNew = true;

    protected UrlEntity() {
        // required by JPA
    }

    public UrlEntity(long sequenceValue, String code, String originalUrl,
                     Instant createdAt, String secretTokenHash) {
        this.sequenceValue = sequenceValue;
        this.code = code;
        this.originalUrl = originalUrl;
        this.createdAt = createdAt;
        this.secretTokenHash = secretTokenHash;
    }

    @Override
    public Long getId() {
        return sequenceValue;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    public String getCode() {
        return code;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getSecretTokenHash() {
        return secretTokenHash;
    }
}
