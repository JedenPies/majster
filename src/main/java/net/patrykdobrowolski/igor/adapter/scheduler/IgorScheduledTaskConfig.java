package net.patrykdobrowolski.igor.adapter.scheduler;

import com.github.kagkarlsson.scheduler.task.FailureHandler;
import com.github.kagkarlsson.scheduler.task.helper.OneTimeTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.port.OrchestratorService;
import net.patrykdobrowolski.igor.port.UserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Slf4j
@Configuration
public class IgorScheduledTaskConfig {

    public static final String IGOR_WAKEUP_TASK = "igor-wakeup";

    @Bean
    OneTimeTask<IgorTaskPayload> igorWakeupTask(
            UserRepository userRepository,
            ObjectProvider<OrchestratorService> orchestratorProvider
    ) {

        return Tasks.oneTime(IGOR_WAKEUP_TASK, IgorTaskPayload.class)
                .onFailure(FailureHandler.<IgorTaskPayload>maxRetries(3).retryEvery(Duration.ofMinutes(2)).thenRemove())
                .execute((taskInstance, executionContext) -> {
                    String taskId = taskInstance.getId();
                    IgorTaskPayload payload = taskInstance.getData();

                    AppUser user = userRepository.findById(payload.appUserId())
                            .orElseThrow(() -> new IllegalStateException(
                                    "Nie znaleziono użytkownika dla zadania " + taskId + ": " + payload.appUserId()
                            ));

                    log.info("Wybudzam Igora dla zadania {} (zlecił: {}): {}",
                            taskId, payload.requestedByName(), payload.instruction());

                    String summary = orchestratorProvider.getObject()
                            .processAutonomousTask(user, taskId, payload.instruction());

                    log.info("Zadanie {} zakończone. Podsumowanie Igora: {}", taskId, summary);
                });
    }
}
