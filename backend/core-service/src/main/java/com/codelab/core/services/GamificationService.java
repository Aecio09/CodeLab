package com.codelab.core.services;

import com.codelab.core.entities.User;
import com.codelab.core.kafka.UserStatsEventProducer;
import com.codelab.core.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Centraliza o calculo de pontuacao e streak ao aprovar atividades das trilhas.
 */
@Service
public class GamificationService {

    private static final Map<String, Float> POINTS_BY_DIFFICULTY = Map.of(
            "EASY", 500f,
            "MEDIUM", 1000f,
            "HARD", 2000f
    );

    private final UserRepository userRepository;
    private final UserStatsEventProducer userStatsEventProducer;

    public GamificationService(UserRepository userRepository, UserStatsEventProducer userStatsEventProducer) {
        this.userRepository = userRepository;
        this.userStatsEventProducer = userStatsEventProducer;
    }

    public void recordApproval(User userRef, String difficulty, boolean firstApprovalForQuestion) {
        if (userRef == null) {
            return;
        }

        User user = resolveUser(userRef);
        if (user == null) {
            return;
        }

        if (firstApprovalForQuestion && difficulty != null) {
            float earned = POINTS_BY_DIFFICULTY.getOrDefault(difficulty.toUpperCase(), 0f);
            user.setUserPoints(Math.max(0f, user.getUserPoints() + earned));
        }

        updateStreak(user);

        User saved = userRepository.save(user);
        userStatsEventProducer.publishUserStatsUpdated(saved);
    }

    private User resolveUser(User userRef) {
        if (userRef.getId() != null) {
            var byId = userRepository.findById(userRef.getId());
            if (byId.isPresent()) {
                return byId.get();
            }
        }
        if (userRef.getEmail() != null && !userRef.getEmail().isBlank()) {
            return userRepository.findByEmail(userRef.getEmail()).orElse(null);
        }
        return null;
    }

    private void updateStreak(User user) {
        LocalDate today = LocalDate.now();
        LocalDateTime lastActivity = user.getLastActivityDate();

        if (lastActivity == null || user.getUserStreak() <= 0) {
            user.setUserStreak(1);
        } else {
            LocalDate lastDate = lastActivity.toLocalDate();
            if (today.isEqual(lastDate.plusDays(1))) {
                user.setUserStreak(user.getUserStreak() + 1);
            } else if (today.isAfter(lastDate.plusDays(1))) {
                user.setUserStreak(1);
            }
        }

        user.setLastActivityDate(LocalDateTime.now());
    }
}
