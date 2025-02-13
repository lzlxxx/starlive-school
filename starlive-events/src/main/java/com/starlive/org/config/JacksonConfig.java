package com.starlive.org.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import co.elastic.clients.elasticsearch._types.GeoLocation;

@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addSerializer(GeoLocation.class, new GeoLocationJsonSerializer());
        module.addDeserializer(GeoLocation.class, new GeoLocationJsonDeserializer());
        mapper.registerModule(module);
        return mapper;
    }
} 