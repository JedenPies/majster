package net.patrykdobrowolski.igor.adapter.scheduler;

import com.github.kagkarlsson.scheduler.task.TaskDescriptor;

public final class ScheduledTaskDescriptors {

    public static final TaskDescriptor<IgorTaskPayload> IGOR_WAKEUP =
            TaskDescriptor.of("igor-wakeup", IgorTaskPayload.class);

    public static final TaskDescriptor<Void> MEMORY_EXTRACT =
            TaskDescriptor.of("memory-extract");

    private ScheduledTaskDescriptors() {
    }
}