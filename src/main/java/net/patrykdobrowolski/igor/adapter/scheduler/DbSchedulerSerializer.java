package net.patrykdobrowolski.igor.adapter.scheduler;

import com.github.kagkarlsson.scheduler.exceptions.SerializationException;
import com.github.kagkarlsson.scheduler.serializer.Serializer;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

@RequiredArgsConstructor
public class DbSchedulerSerializer implements Serializer {

    private final ObjectMapper objectMapper;

    @Override
    public byte[] serialize(Object data) {
        if (data == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsBytes(data);
        } catch (Exception e) {
            throw new SerializationException("Błąd serializacji payloadu zadania", e);
        }
    }

    @Override
    public <T> T deserialize(Class<T> clazz, byte[] serializedData) {
        if (serializedData == null) {
            return null;
        }
        try {
            return objectMapper.readValue(serializedData, clazz);
        } catch (Exception e) {
            throw new SerializationException("Błąd deserializacji payloadu zadania", e);
        }
    }
}
