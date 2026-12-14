package com.restock.procurement.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers demo Sentinel flow rules so the {@code blockHandler} (QPS throttling)
 * can be exercised without an external Sentinel dashboard.
 */
@Configuration
public class SentinelRuleConfig {

    /** Maximum restock requests per second before the block handler kicks in. */
    private static final double RESTOCK_QPS_LIMIT = 5.0;

    @PostConstruct
    public void loadFlowRules() {
        List<FlowRule> rules = new ArrayList<>();
        rules.add(flowRule("restockOrder", RESTOCK_QPS_LIMIT));
        rules.add(flowRule("restockDegradeTest", RESTOCK_QPS_LIMIT));
        rules.add(flowRule("aiAgentChat", RESTOCK_QPS_LIMIT));
        FlowRuleManager.loadRules(rules);
    }

    private FlowRule flowRule(String resource, double count) {
        FlowRule rule = new FlowRule();
        rule.setResource(resource);
        rule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        rule.setCount(count);
        return rule;
    }
}
