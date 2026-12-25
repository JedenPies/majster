package net.patrykdobrowolski.igor.model;

public record ExternalUserMapping(Long id, ExternalUserSource userSource, String externalId, AppUser appUser) {
}
