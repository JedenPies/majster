package net.patrykdobrowolski.igor.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class ClockTool implements PublicAITool {

    @Tool(description = "Returns the current date and time in the Europe/Warsaw timezone.")
    public String currentTime() {
        return ZonedDateTime.now(ZoneId.of("Europe/Warsaw"))
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z, E"));
    }
}
