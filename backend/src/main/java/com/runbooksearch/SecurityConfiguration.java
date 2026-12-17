package com.runbooksearch;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, Environment environment) {
        return http.authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers(HttpMethod.GET, "/api/health").permitAll();
                    if (environment.acceptsProfiles(Profiles.of("local-submission"))) {
                        authorize
                                .requestMatchers(HttpMethod.GET, "/api/runbooks/submission-token")
                                .permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/runbooks")
                                .permitAll();
                    }
                    authorize.anyRequest().denyAll();
                })
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }
}
