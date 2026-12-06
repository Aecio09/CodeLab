package com.codelab.core.kafka;

import com.codelab.core.entities.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Publica atualizacoes de pontos e streak para sincronizar com o auth-service.
 */
@Service
public class UserStatsEventProducer {

    public static final String TOPIC = "user.stats.updated";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public UserStatsEventProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishUserStatsUpdated(User user) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("userId", user.getId());
            event.put("email", user.getEmail());
            event.put("userPoints", user.getUserPoints());
            event.put("userStreak", user.getUserStreak());
            event.put("lastActivityDate", user.getLastActivityDate() != null ? user.getLastActivityDate().toString() : null);

            String key = user.getId() != null ? user.getId().toString() : user.getEmail();
            kafkaTemplate.send(TOPIC, key, objectMapper.writeValueAsString(event));
        } catch (Exception e) {
            System.err.println("[UserStatsEventProducer] Erro ao publicar " + TOPIC + ": " + e.getMessage());
        }
    }
}
