package net.patrykdobrowolski.igor.adapter.db.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.patrykdobrowolski.igor.model.ApiToken;

import java.time.Instant;
import java.util.UUID;

/**
 * Model danych (warstwa persystencji) dla tokenów API (tabela {@code api_tokens}).
 * Pełny token nigdy nie jest przechowywany - zapisywany jest wyłącznie jego skrót ({@link #tokenHash})
 * oraz jawny prefiks ({@link #tokenPrefix}) ułatwiający identyfikację w logach/panelu.
 */
@Entity
@Table(
        name = "api_tokens",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_api_tokens_token_hash",
                columnNames = "token_hash"
        ),
        indexes = {
                @Index(name = "idx_api_tokens_user_id", columnList = "user_id"),
                @Index(name = "idx_api_tokens_token_prefix", columnList = "token_prefix")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE, staticName = "of")
public class ApiTokenEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Czytelna nazwa integracji lub klienta, np. home-assistant. */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Lokalny użytkownik aplikacji, w imieniu którego działa token. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUserEntity user;

    /** Jawny prefiks tokena. */
    @Column(name = "token_prefix", nullable = false, length = 20)
    private String tokenPrefix;

    /** Skrót SHA-256 lub HMAC-SHA256 pełnego tokena (hex). */
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Opcjonalna data wygaśnięcia (null = bezterminowy). */
    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    /** Ustawienie daty unieważnia token bez usuwania historii audytowej. */
    @Column(name = "revoked_at")
    private Instant revokedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public static ApiTokenEntity create(String name, AppUserEntity user, String tokenPrefix, String tokenHash, Instant expiresAt) {
        return new ApiTokenEntity(UUID.randomUUID(), name, user, tokenPrefix, tokenHash, Instant.now(), expiresAt, null, null);
    }

    public ApiToken toDomain() {
        return new ApiToken(id, name, user.toDomain(), tokenPrefix, tokenHash, createdAt, expiresAt, lastUsedAt, revokedAt);
    }

    public void markUsed(Instant now) {
        this.lastUsedAt = now;
    }

    public void revoke(Instant now) {
        if (revokedAt == null) {
            this.revokedAt = now;
        }
    }
}
