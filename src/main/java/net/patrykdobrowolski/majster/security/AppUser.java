package net.patrykdobrowolski.majster.security;

import java.util.UUID;

public record AppUser(UUID uuid, String name, Role role) {
}
