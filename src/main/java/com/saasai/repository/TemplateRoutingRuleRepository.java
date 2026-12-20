package com.saasai.repository;

import com.saasai.entity.TemplateRoutingRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TemplateRoutingRuleRepository
                extends JpaRepository<TemplateRoutingRule, Long> {

        List<TemplateRoutingRule> findByAssistantCodeAndTopicCodeAndActiveTrueOrderByPriorityDesc(
                        String assistantCode,
                        String topicCode);

        Optional<TemplateRoutingRule> findByAssistantCodeAndTopicCodeAndTemplateCode(
                        String assistantCode,
                        String topicCode,
                        String templateCode);
}