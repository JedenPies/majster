package net.patrykdobrowolski.igor.adapter.security;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.model.ApiToken;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.UnauthorizedException;
import net.patrykdobrowolski.igor.port.ApiTokenRepository;
import net.patrykdobrowolski.igor.port.AuthorizationService;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class AuthorizationServiceImpl implements AuthorizationService {

    private final ApiTokenRepository apiTokenRepository;
    private final TokenHasher tokenHasher;

    @Override
    public AppUser validateToken(String rawToken) throws UnauthorizedException {
        if (rawToken.isEmpty()) {
            throw new UnauthorizedException("Invalid or missing Bearer token");
        }

        Instant now = Instant.now();
        ApiToken apiToken = apiTokenRepository.findByTokenHash(tokenHasher.hash(rawToken))
                .filter(token -> token.isActive(now))
                .orElseThrow(() -> new UnauthorizedException("Invalid or missing Bearer token"));

        apiTokenRepository.markUsed(apiToken.id(), now);
        return apiToken.user();
    }
}
