package com.codelab.auth.kafka;

import com.codelab.auth.entities.User;
import com.codelab.auth.repositories.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Consome atualizacoes de pontos e streak publicadas pelo core-service
 * e sincroniza os valores no banco auth_db.
 */
@Component
public class UserStatsUpdatedConsumer {

    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public UserStatsUpdatedConsumer(UserRepository userRepository, ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "user.stats.updated", groupId = "codelab-auth")
    public void consume(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String email = node.hasNonNull("email") ? node.get("email").asText() : null;
            Long userId = node.hasNonNull("userId") ? node.get("userId").asLong() : null;

            Optional<User> userOpt = Optional.empty();
            if (email != null && !email.isBlank()) {
                userOpt = userRepository.findByEmail(email);
            }
            if (userOpt.isEmpty() && userId != null) {
                userOpt = userRepository.findById(userId);
            }

            userOpt.ifPresentOrElse(user -> {
                if (node.hasNonNull("userPoints")) {
                    user.setUserPoints((float) node.get("userPoints").asDouble());
                }
                if (node.hasNonNull("userStreak")) {
                    user.setUserStreak(node.get("userStreak").asInt());
                }
                if (node.hasNonNull("lastActivityDate")) {
                    user.setLastActivityDate(LocalDateTime.parse(node.get("lastActivityDate").asText()));
                }
                userRepository.save(user);
            }, () -> System.err.println("[UserStatsUpdatedConsumer] Usuario nao encontrado para email="
                    + email + " userId=" + userId));
        } catch (Exception e) {
            System.err.println("[UserStatsUpdatedConsumer] Erro ao processar user.stats.updated: " + e.getMessage());
        }
    }
}
