package net.patrykdobrowolski.igor.adapter.db;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.patrykdobrowolski.igor.model.ExternalUserMapping;
import net.patrykdobrowolski.igor.model.ExternalUserSource;

/**
 * Model danych (warstwa persystencji) dla {@link ExternalUserMapping}.
 * Odwzorowuje powiązanie zewnętrznego identyfikatora (np. Discord ID) z użytkownikiem aplikacji.
 */
@Entity
@Table(
        name = "external_user_mappings",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_external_user_mappings_source_id",
                columnNames = {"user_source", "external_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ExternalUserMappingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_source", nullable = false, length = 32)
    private ExternalUserSource userSource;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "app_user_id", nullable = false)
    private AppUserEntity appUser;

    public static ExternalUserMappingEntity of(ExternalUserSource userSource, String externalId, AppUserEntity appUser) {
        return new ExternalUserMappingEntity(null, userSource, externalId, appUser);
    }

    public ExternalUserMapping toDomain() {
        return new ExternalUserMapping(userSource, externalId, appUser.toDomain());
    }
}
