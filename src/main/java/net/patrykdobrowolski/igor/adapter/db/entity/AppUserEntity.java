package net.patrykdobrowolski.igor.adapter.db.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Role;

import java.util.UUID;

/**
 * Model danych (warstwa persystencji) dla {@link AppUser}.
 * Oddzielony od modelu domenowego - mapowanie realizują {@link #toDomain()} i {@link #fromDomain(AppUser)}.
 */
@Entity
@Table(name = "app_users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class AppUserEntity {

    public static final UUID GUETS_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 32)
    private Role role;

    public static AppUserEntity fromDomain(AppUser user) {
        return new AppUserEntity(user.uuid(), user.name(), user.role());
    }

    public AppUser toDomain() {
        return new AppUser(id, name, role);
    }
}
