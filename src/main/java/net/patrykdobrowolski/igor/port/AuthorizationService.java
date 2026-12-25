package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.UnauthorizedException;
import net.patrykdobrowolski.igor.model.AppUser;

public interface AuthorizationService {

    AppUser validateToken(String rawToken) throws UnauthorizedException;
}
