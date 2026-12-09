package net.patrykdobrowolski.igor.model;

public record ExternalUserMapping(ExternalUserSource userSource, String externalId, AppUser appUser) {
}
