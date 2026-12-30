package net.patrykdobrowolski.igor.port;

import net.patrykdobrowolski.igor.model.AppUser;

public interface OrchestratorService {

    String processMessage(String conversationId, String message, AppUser caller);

    String processAutonomousTask(AppUser user, String taskId, String instruction);
}
