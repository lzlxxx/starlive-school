package com.starlive.org.config;

import co.elastic.clients.elasticsearch._types.GeoLocation;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GeoLocationDeserializer extends JsonDeserializer<GeoLocation> {
    @Override
    public GeoLocation deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode node = p.getCodec().readTree(p);
        
        // 处理数组格式 [lon, lat]
        if (node.isArray()) {
            List<Double> coords = new ArrayList<>();
            coords.add(node.get(0).asDouble());  // longitude
            coords.add(node.get(1).asDouble());  // latitude
            return GeoLocation.of(b -> b.coords(coords));
        }
        
        // 处理对象格式 {"lat": xx, "lon": xx}
        if (node.isObject() && node.has("lat") && node.has("lon")) {
            return GeoLocation.of(b -> b.latlon(l -> l
                    .lat(node.get("lat").asDouble())
                    .lon(node.get("lon").asDouble())));
        }
        
        // 处理字符串格式 "lat,lon"
        if (node.isTextual()) {
            String[] parts = node.asText().split(",");
            if (parts.length == 2) {
                return GeoLocation.of(b -> b.text(node.asText()));
            }
        }
        
        throw new IOException("Invalid GeoLocation format");
    }
} 