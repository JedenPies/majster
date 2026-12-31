package net.patrykdobrowolski.igor.memory;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.TaskInstanceId;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.adapter.scheduler.DbSchedulerConfig;
import net.patrykdobrowolski.igor.adapter.scheduler.ScheduledTaskDescriptors;
import net.patrykdobrowolski.igor.config.MemoryAsyncConfig;
import net.patrykdobrowolski.igor.config.MemoryExtractionProperties;
import net.patrykdobrowolski.igor.model.ConversationTurn;
import net.patrykdobrowolski.igor.model.ConversationTurnCompletedEvent;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.port.MemoryBufferRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
public class MemoryBufferEventListener {

    private final MemoryBufferRepository bufferRepository;
    private final SchedulerClient schedulerClient;
    private final MemoryExtractionProperties props;

    public MemoryBufferEventListener(
            MemoryBufferRepository bufferRepository,
            @Qualifier(DbSchedulerConfig.TASK_WRITER_SCHEDULER_CLIENT) SchedulerClient schedulerClient,
            MemoryExtractionProperties props
    ) {
        this.bufferRepository = bufferRepository;
        this.schedulerClient = schedulerClient;
        this.props = props;
    }

    @Async(MemoryAsyncConfig.MEMORY_BUFFER_EXECUTOR)
    @EventListener
    public void onConversationTurnCompleted(ConversationTurnCompletedEvent event) {
        if (!props.enabled() || event.caller().role() == Role.GUEST) {
            return;
        }

        ConversationTurn turn = new ConversationTurn(
                UUID.randomUUID(),
                event.conversationId(),
                event.caller().uuid(),
                event.caller().name(),
                event.userMessage(),
                event.assistantMessage(),
                event.occurredAt(),
                false
        );

        bufferRepository.save(turn);
        scheduleOrDebounce(event.conversationId());
    }

    private void scheduleOrDebounce(String conversationId) {
        Instant runAt = Instant.now().plus(props.debounceDelay());
        TaskInstanceId instanceId = TaskInstanceId.of(
                ScheduledTaskDescriptors.MEMORY_EXTRACT.getTaskName(),
                conversationId
        );

        try {
            var existing = schedulerClient.getScheduledExecution(instanceId);
            if (existing.isEmpty()) {
                schedulerClient.scheduleIfNotExists(ScheduledTaskDescriptors.MEMORY_EXTRACT.instance(conversationId).build(), runAt);
                log.debug("Zaplanowano ekstrakcję pamięci dla sesji '{}' na {}", conversationId, runAt);
            } else if (!existing.get().isPicked()) {
                schedulerClient.reschedule(instanceId, runAt);
                log.debug("Przesunięto ekstrakcję pamięci dla sesji '{}' na {}", conversationId, runAt);
            } else {
                log.debug("Ekstrakcja pamięci dla sesji '{}' już trwa — nowa tura zostanie podjęta w kolejnym cyklu",
                        conversationId);
            }
        } catch (Exception e) {
            log.debug("Pominięto przesunięcie zadania ekstrakcji dla sesji '{}': {}", conversationId, e.getMessage());
        }
    }
}