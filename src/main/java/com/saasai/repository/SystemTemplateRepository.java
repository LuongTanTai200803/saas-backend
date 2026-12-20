package com.saasai.repository;

import com.saasai.entity.SystemTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SystemTemplateRepository
                extends JpaRepository<SystemTemplate, Long> {

        Optional<SystemTemplate> findByTopicCodeAndTemplateCodeAndActiveTrue(
                        String topicCode,
                        String templateCode);

        Optional<SystemTemplate> findFirstByTopicCodeAndTemplateCodeContainingAndActiveTrueOrderByIdAsc(
                        String topicCode,
                        String templateCodePart);

        Optional<SystemTemplate> findByTopicCodeAndTemplateCode(
                        String topicCode,
                        String templateCode);
}