package com.codelab.core.repositories;

import com.codelab.core.entities.QuestionNetwork;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionNetworkRepository extends JpaRepository<QuestionNetwork, Long> {

    boolean existsByTitle(String title);

    Optional<QuestionNetwork> findByTitle(String title);
}
