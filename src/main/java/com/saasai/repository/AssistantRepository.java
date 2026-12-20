package com.saasai.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.saasai.entity.Assistant;

import java.util.Optional;

@Repository
public interface AssistantRepository extends JpaRepository<Assistant, Integer> {
    Optional<Assistant> findByAssistantCode(String assistantCode);
}
