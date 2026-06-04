/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.core;

import org.springframework.boot.autoconfigure.condition.ConditionMessage;
import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

import java.util.Map;

/**
 * Spring {@link org.springframework.context.annotation.Condition} that resolves flags from
 * the {@code feature*.properties} bundle (same source as {@link FeatureSource}).
 */
class OnFeatureCondition extends SpringBootCondition {

    @Override
    public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(ConditionalOnFeature.class.getName());
        if (attributes == null) {
            return ConditionOutcome.noMatch("No @ConditionalOnFeature attributes");
        }

        String featureKey = (String) attributes.get("value");
        boolean matchIfMissing = (Boolean) attributes.get("matchIfMissing");

        boolean enabled = FeatureFlagResolver.isEnabled(context.getEnvironment(), featureKey, matchIfMissing);
        if (enabled) {
            return ConditionOutcome.match(ConditionMessage.forCondition(ConditionalOnFeature.class)
                    .because(featureKey + " is enabled"));
        }
        return ConditionOutcome.noMatch(ConditionMessage.forCondition(ConditionalOnFeature.class)
                .because(featureKey + " is disabled or missing"));
    }
}
