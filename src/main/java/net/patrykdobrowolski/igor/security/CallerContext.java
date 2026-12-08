package net.patrykdobrowolski.igor.security;

import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Role;
import org.springframework.ai.chat.model.ToolContext;

import java.util.Map;
import java.util.UUID;

public final class CallerContext {

    public static final String USER_KEY = "appUser";

    private static final AppUser ANONYMOUS_GUEST = new AppUser(
            UUID.fromString("00000000-0000-0000-0000-000000000000"),
            "Gość",
            Role.GUEST
    );

    private CallerContext() {
    }

    public static Map<String, Object> asToolContextMap(AppUser user) {
        return Map.of(USER_KEY, user != null ? user : ANONYMOUS_GUEST);
    }

    public static AppUser resolve(ToolContext toolContext) {
        if (toolContext != null && toolContext.getContext().get(USER_KEY) instanceof AppUser user) {
            return user;
        }
        return ANONYMOUS_GUEST;
    }
}