package net.patrykdobrowolski.igor.adapter.db.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "memory_extraction_buffer")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MemoryExtractionBufferEntity {

    @Id
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private String conversationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "speaker_name", nullable = false)
    private String speakerName;

    @Column(name = "user_message", nullable = false, columnDefinition = "text")
    private String userMessage;

    @Column(name = "assistant_message", nullable = false, columnDefinition = "text")
    private String assistantMessage;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "processed", nullable = false)
    private boolean processed;
}