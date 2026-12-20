package com.saasai.repository;

import com.saasai.entity.PromptConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PromptConfigRepository
                extends JpaRepository<PromptConfig, Long> {

        List<PromptConfig> findByActiveTrueOrderByPriorityAsc();

        Optional<PromptConfig> findByUniqueKey(String uniqueKey);
}