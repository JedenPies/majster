package net.patrykdobrowolski.igor.adapter.scheduler;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.boot.config.DbSchedulerOverrides;
import com.github.kagkarlsson.scheduler.exceptions.SerializationException;
import com.github.kagkarlsson.scheduler.serializer.Serializer;
import com.github.kagkarlsson.scheduler.task.Task;
import com.github.kagkarlsson.scheduler.task.TaskDescriptor;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.util.Optional;

@Configuration
public class DbSchedulerConfig {

    public static final String TASK_WRITER_SCHEDULER_CLIENT = "taskWriterSchedulerClient";

    @Bean
    DbSchedulerOverrides dbSchedulerOverrides(ObjectMapper objectMapper) {
        Serializer jsonSerializer = createJsonSerializer(objectMapper);
        return DbSchedulerOverrides.builder().serializer(jsonSerializer).build();
    }

    @Bean(name = TASK_WRITER_SCHEDULER_CLIENT)
    SchedulerClient taskWriterSchedulerClient(
            DataSource dataSource,
            ObjectMapper objectMapper,
            @Value("${db-scheduler.table-name:scheduled_tasks}") String tableName
    ) {
        return SchedulerClient.Builder.create(
                        dataSource,
                        schemaOnlyTask(ScheduledTaskDescriptors.IGOR_WAKEUP),
                        schemaOnlyTask(ScheduledTaskDescriptors.MEMORY_EXTRACT)
                )
                .tableName(tableName)
                .serializer(createJsonSerializer(objectMapper))
                .build();
    }

    private static <T> Task<T> schemaOnlyTask(TaskDescriptor<T> descriptor) {
        return Tasks.oneTime(descriptor).execute((inst, ctx) -> {
            throw new UnsupportedOperationException(
                    "SchedulerClient służy wyłącznie do zapisu/odczytu, nie wykonuje zadań: " + descriptor.getTaskName()
            );
        });
    }

    private static Serializer createJsonSerializer(ObjectMapper objectMapper) {
        return new DbSchedulerSerializer(objectMapper);
    }
}