package net.patrykdobrowolski.igor.tools;

import com.github.kagkarlsson.scheduler.ScheduledExecution;
import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.TaskInstanceId;
import com.github.kagkarlsson.scheduler.task.helper.OneTimeTask;
import lombok.extern.slf4j.Slf4j;
import net.patrykdobrowolski.igor.adapter.scheduler.DbSchedulerConfig;
import net.patrykdobrowolski.igor.adapter.scheduler.IgorScheduledTaskConfig;
import net.patrykdobrowolski.igor.adapter.scheduler.IgorTaskPayload;
import net.patrykdobrowolski.igor.adapter.scheduler.ScheduledTaskDescriptors;
import net.patrykdobrowolski.igor.model.AppUser;
import net.patrykdobrowolski.igor.model.Role;
import net.patrykdobrowolski.igor.security.CallerContext;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class SchedulerTool implements HouseholdAITool {

    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Europe/Warsaw");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");
    private static final int MAX_ACTIVE_TASKS_PER_USER = 20;

    private final SchedulerClient schedulerClient;

    public SchedulerTool(@Qualifier(DbSchedulerConfig.TASK_WRITER_SCHEDULER_CLIENT) SchedulerClient schedulerClient) {
        this.schedulerClient = schedulerClient;
    }

    @Tool(description = "Planuje jednorazowe zadanie, które wybudzi Igora o wskazanej godzinie. " +
            "Przed wywołaniem sprawdź aktualną datę i godzinę narzędziem zegara. " +
            "W instrukcji zawrzyj wszystkie potrzebne szczegóły (np. komu i gdzie wysłać przypomnienie albo co sprawdzić w domu).")
    public String scheduleTask(
            @ToolParam(description = "Dokładna data i godzina uruchomienia w ISO-8601 z offsetem strefy czasowej, np. 2026-12-30T17:00:00+01:00") String runAtIso,
            @ToolParam(description = "Samodzielna instrukcja dla Ciebie na moment wybudzenia") String instruction,
            ToolContext toolContext
    ) {
        if (instruction == null || instruction.isBlank()) {
            return "ERROR: Instrukcja zadania nie może być pusta.";
        }

        Instant runAt;
        try {
            runAt = OffsetDateTime.parse(runAtIso).toInstant();
        } catch (DateTimeParseException e) {
            return "ERROR: Niepoprawny format daty '" + runAtIso + "'. Użyj ISO-8601 z offsetem, np. 2026-12-30T17:00:00+01:00.";
        }

        if (!runAt.isAfter(Instant.now())) {
            return "ERROR: Podany czas (" + runAtIso + ") już minął. Sprawdź aktualną godzinę i podaj termin w przyszłości.";
        }

        AppUser user = CallerContext.resolve(toolContext);
        long activeCount = schedulerClient
                .getScheduledExecutionsForTask(IgorScheduledTaskConfig.IGOR_WAKEUP_TASK, IgorTaskPayload.class)
                .stream()
                .filter(exec -> user.uuid().equals(exec.getData().appUserId()))
                .count();

        if (activeCount >= MAX_ACTIVE_TASKS_PER_USER) {
            return "ERROR: Osiągnięto limit " + MAX_ACTIVE_TASKS_PER_USER + " aktywnych zaplanowanych zadań dla użytkownika " + user.name() + ".";
        }

        String taskId = UUID.randomUUID().toString().substring(0, 8);
        IgorTaskPayload payload = new IgorTaskPayload(user.uuid(), user.name(), instruction.trim());

        schedulerClient.scheduleIfNotExists(ScheduledTaskDescriptors.IGOR_WAKEUP.instance(taskId).data(payload).build(), runAt);
        log.info("Zaplanowano zadanie {} dla {} na {}: {}", taskId, user.name(), runAt, instruction);

        return "Zaplanowano zadanie ID: %s na %s (%s)".formatted(
                taskId,
                DISPLAY_FMT.format(runAt.atZone(DISPLAY_ZONE)),
                instruction.trim()
        );
    }

    @Tool(description = "Planuje jednorazowe zadanie, które wybudzi Igora o wskazanej godzinie. " +
            "Używaj WYŁĄCZNIE wtedy, gdy użytkownik wprost prosi o ustawienie przypomnienia lub wykonanie akcji o konkretnej godzinie — " +
            "NIGDY nie wywołuj przy luźnej wzmiance o planach (np. 'w niedzielę idziemy do teatru'). " +
            "Przed wywołaniem upewnij się co do dokładnej daty i godziny z kalendarza/zegara.")
    public String listScheduledTasks(ToolContext toolContext) {
        AppUser user = CallerContext.resolve(toolContext);

        List<String> lines = schedulerClient
                .getScheduledExecutionsForTask(ScheduledTaskDescriptors.IGOR_WAKEUP.getTaskName(), IgorTaskPayload.class)
                .stream()
                .filter(exec -> user.role() == Role.ADMIN || user.uuid().equals(exec.getData().appUserId()))
                .sorted(Comparator.comparing(ScheduledExecution::getExecutionTime))
                .map(exec -> "- ID: %s | czas: %s | zlecił: %s | treść: %s".formatted(
                        exec.getTaskInstance().getId(),
                        DISPLAY_FMT.format(exec.getExecutionTime().atZone(DISPLAY_ZONE)),
                        exec.getData().requestedByName(),
                        exec.getData().instruction()
                ))
                .toList();

        return lines.isEmpty() ? "Brak zaplanowanych zadań." : String.join("\n", lines);
    }

    @Tool(description = "Zmienia termin (i opcjonalnie treść) istniejącego zaplanowanego zadania.")
    public String rescheduleTask(
            @ToolParam(description = "ID zadania z listy zaplanowanych zadań") String taskId,
            @ToolParam(description = "Nowa data i godzina w ISO-8601 z offsetem, np. 2026-12-30T18:30:00+01:00") String newRunAtIso,
            @ToolParam(description = "Nowa treść instrukcji lub puste/null, jeśli treść ma zostać bez zmian", required = false) String newInstruction,
            ToolContext toolContext
    ) {
        Instant newRunAt;
        try {
            newRunAt = OffsetDateTime.parse(newRunAtIso).toInstant();
        } catch (DateTimeParseException e) {
            return "ERROR: Niepoprawny format daty '" + newRunAtIso + "'.";
        }

        if (!newRunAt.isAfter(Instant.now())) {
            return "ERROR: Nowy termin już minął.";
        }

        AppUser user = CallerContext.resolve(toolContext);
        TaskInstanceId id = TaskInstanceId.of(IgorScheduledTaskConfig.IGOR_WAKEUP_TASK, taskId.trim());

        var existing = schedulerClient.getScheduledExecution(id);
        if (existing.isEmpty()) {
            return "Nie znaleziono zadania o ID: " + taskId;
        }

        IgorTaskPayload oldData = (IgorTaskPayload) existing.get().getData();
        if (user.role() != Role.ADMIN && !user.uuid().equals(oldData.appUserId())) {
            return "ACCESS DENIED: Możesz modyfikować tylko własne zadania.";
        }

        if (newInstruction != null && !newInstruction.isBlank()) {
            IgorTaskPayload updated = new IgorTaskPayload(
                    oldData.appUserId(),
                    oldData.requestedByName(),
                    newInstruction.trim()
            );
            schedulerClient.reschedule(id, newRunAt, updated);
        } else {
            schedulerClient.reschedule(id, newRunAt);
        }

        log.info("Zmieniono termin zadania {} na {} (przez {})", taskId, newRunAt, user.name());
        return "Zmieniono termin zadania %s na %s".formatted(taskId, DISPLAY_FMT.format(newRunAt.atZone(DISPLAY_ZONE)));
    }

    @Tool(description = "Anuluje zaplanowane zadanie po jego ID.")
    public String cancelScheduledTask(
            @ToolParam(description = "ID zadania z listy zaplanowanych zadań") String taskId,
            ToolContext toolContext
    ) {
        AppUser user = CallerContext.resolve(toolContext);
        TaskInstanceId id = TaskInstanceId.of(IgorScheduledTaskConfig.IGOR_WAKEUP_TASK, taskId.trim());

        var existing = schedulerClient.getScheduledExecution(id);
        if (existing.isEmpty()) {
            return "Nie znaleziono zadania o ID: " + taskId;
        }

        IgorTaskPayload data = (IgorTaskPayload) existing.get().getData();
        if (user.role() != Role.ADMIN && !user.uuid().equals(data.appUserId())) {
            return "ACCESS DENIED: Możesz anulować tylko własne zadania.";
        }

        schedulerClient.cancel(id);
        log.info("Anulowano zadanie {} (przez {})", taskId, user.name());
        return "Anulowano zadanie: " + taskId;
    }
}
