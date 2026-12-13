package com.example.mtickets.tickets.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfig {

    @Bean
    Clock clock(@Value("${app.zona}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}
