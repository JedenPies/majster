package net.patrykdobrowolski.igor.adapter.discord;

import lombok.RequiredArgsConstructor;
import net.patrykdobrowolski.igor.model.ExternalUserMapping;
import net.patrykdobrowolski.igor.model.ExternalUserSource;
import net.patrykdobrowolski.igor.port.DiscordRecipientResolver;
import net.patrykdobrowolski.igor.port.UserRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DiscordRecipientResolverImpl implements DiscordRecipientResolver {

    private final UserRepository userRepository;

    @Override
    public List<String> listRecipientNames() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (ExternalUserMapping mapping : discordMappings()) {
            names.add(mapping.appUser().name().trim());
        }
        return List.copyOf(names);
    }

    @Override
    public RecipientResolution resolve(String recipientName) {
        if (recipientName == null || recipientName.isBlank()) {
            return RecipientResolution.notFound();
        }
        String target = recipientName.trim();

        Set<String> discordIds = discordMappings().stream()
                .filter(mapping -> mapping.appUser().name().trim().equalsIgnoreCase(target))
                .map(mapping -> mapping.externalId().trim())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (discordIds.isEmpty()) {
            return RecipientResolution.notFound();
        }
        if (discordIds.size() > 1) {
            return RecipientResolution.ambiguous();
        }
        return RecipientResolution.found(discordIds.iterator().next());
    }

    private List<ExternalUserMapping> discordMappings() {
        return userRepository.findAllByUserSource(ExternalUserSource.DISCORD).stream()
                .filter(mapping -> mapping.appUser() != null
                        && mapping.appUser().name() != null
                        && !mapping.appUser().name().isBlank()
                        && mapping.externalId() != null
                        && !mapping.externalId().isBlank())
                .toList();
    }
}
