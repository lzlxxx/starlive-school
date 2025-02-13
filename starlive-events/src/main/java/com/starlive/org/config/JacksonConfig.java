package com.starlive.org.config;

import co.elastic.clients.elasticsearch._types.GeoLocation;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {
    @Bean
    public Module geoLocationModule() {
        SimpleModule module = new SimpleModule();
        module.addDeserializer(GeoLocation.class, new GeoLocationDeserializer());
        return module;
    }
} 