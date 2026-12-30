package net.patrykdobrowolski.igor.adapter.scheduler;

import com.github.kagkarlsson.scheduler.boot.config.DbSchedulerOverrides;
import com.github.kagkarlsson.scheduler.serializer.Serializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class DbSchedulerConfig {

    @Bean
    DbSchedulerOverrides dbSchedulerOverrides(ObjectMapper objectMapper) {
        Serializer jsonSerializer = new DbSchedulerSerializer(objectMapper);
        return DbSchedulerOverrides.builder().serializer(jsonSerializer).build();
    }
}