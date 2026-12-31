package net.patrykdobrowolski.igor.adapter.scheduler;

import com.github.kagkarlsson.scheduler.task.CompletionHandler;
import com.github.kagkarlsson.scheduler.task.FailureHandler;
import com.github.kagkarlsson.scheduler.task.helper.CustomTask;
import com.github.kagkarlsson.scheduler.task.helper.RecurringTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import com.github.kagkarlsson.scheduler.task.schedule.Schedules;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.config.MemoryExtractionProperties;
import net.patrykdobrowolski.igor.memory.MemoryExtractorService;
import net.patrykdobrowolski.igor.port.MemoryBufferRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

@Slf4j
@Configuration
public class MemoryExtractionTaskConfig {

    public static final String MEMORY_EXTRACT_TASK = "memory-extract";
    public static final String MEMORY_BUFFER_CLEANUP_TASK = "memory-buffer-cleanup";

    @Bean
    CustomTask<Void> memoryExtractTask(
            MemoryExtractorService extractorService,
            MemoryExtractionProperties props
    ) {
        return Tasks.custom(ScheduledTaskDescriptors.MEMORY_EXTRACT)
                .onFailure(FailureHandler.<Void>maxRetries(3)
                        .retryEvery(Duration.ofMinutes(1))
                        .thenRemove())
                .execute((taskInstance, executionContext) -> {
                    boolean hasMorePending = extractorService.extractForConversation(taskInstance.getId());
                    if (hasMorePending) {
                        return new CompletionHandler.OnCompleteReschedule<>(
                                Schedules.fixedDelay(props.debounceDelay())
                        );
                    }
                    return new CompletionHandler.OnCompleteRemove<>();
                });
    }

    @Bean
    RecurringTask<Void> memoryBufferCleanupTask(
            MemoryBufferRepository bufferRepository,
            MemoryExtractionProperties props
    ) {
        return Tasks.recurring(MEMORY_BUFFER_CLEANUP_TASK, Schedules.daily(LocalTime.of(3, 30)))
                .execute((taskInstance, executionContext) -> {
                    Instant cutoff = Instant.now().minus(props.bufferRetentionDays(), ChronoUnit.DAYS);
                    int deleted = bufferRepository.deleteProcessedOlderThan(cutoff);
                    if (deleted > 0) {
                        log.info("Wyczyszczono {} przetworzonych wierszy bufora pamięci starszych niż {} dni",
                                deleted, props.bufferRetentionDays());
                    }
                });
    }
}