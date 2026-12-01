package com.kenzie.appserver.config;

import com.kenzie.capstone.service.client.VideoGameServiceClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Random;

@Configuration
public class VideoGameServiceClientConfig {

    @Bean
    public VideoGameServiceClient videoGameServiceClient() {
        return new VideoGameServiceClient();
    }

    /** Used to pick a random game suggestion. A bean so tests can make it predictable. */
    @Bean
    public Random suggestionRandom() {
        return new Random();
    }
}
