package com.rednote.infrastructure.config;

import com.rednote.domain.moderation.ContentFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainBeanConfig {

    @Bean
    public ContentFilter.SensitiveWordFilter sensitiveWordFilter() {
        return new ContentFilter.SensitiveWordFilter();
    }

    @Bean
    public ContentFilter.Chain contentFilterChain() {
        return ContentFilter.Chain.defaultChain();
    }
}
