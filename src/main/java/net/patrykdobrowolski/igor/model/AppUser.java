package net.patrykdobrowolski.igor.model;

import java.util.UUID;

public record AppUser(UUID uuid, String name, Role role) {
}
