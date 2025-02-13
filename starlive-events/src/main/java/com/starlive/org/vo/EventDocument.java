package com.starlive.org.vo;

import co.elastic.clients.elasticsearch._types.GeoLocation;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.starlive.org.config.GeoLocationJsonDeserializer;
import com.starlive.org.config.GeoLocationJsonSerializer;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
public class EventDocument {
    private Long id;
    
    @JsonProperty("organizer_id")
    private Long organizerId;
    
    private String title;
    
    private String description;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @JsonProperty("start_time")
    private Date startTime;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @JsonProperty("end_time")
    private Date endTime;
    
    private String location;
    
    @JsonProperty("location_point")
    @JsonSerialize(using = GeoLocationJsonSerializer.class)
    @JsonDeserialize(using = GeoLocationJsonDeserializer.class)
    private GeoLocation locationPoint;
    
    @JsonProperty("organizer_name")
    private String organizerName;
    
    private List<EventRewardsVo> rewards = new ArrayList<>();
    
    private List<EventScheduleVo> schedule = new ArrayList<>();
    
    private String status;
    
    @JsonProperty("del_flag")
    private Integer delFlag;
    
    @JsonProperty("poster_url")
    private String posterUrl;
    
    public void setLocationPoint(double latitude, double longitude) {
        this.locationPoint = GeoLocation.of(b -> b
                .coords(List.of(longitude, latitude)));
    }
    
    public Double getLat() {
        if (locationPoint != null && locationPoint.isCoords()) {
            List<Double> coords = locationPoint.coords();
            return coords != null && coords.size() > 1 ? coords.get(1) : null;
        }
        return null;
    }
    
    public Double getLon() {
        if (locationPoint != null && locationPoint.isCoords()) {
            List<Double> coords = locationPoint.coords();
            return coords != null && !coords.isEmpty() ? coords.get(0) : null;
        }
        return null;
    }
}
