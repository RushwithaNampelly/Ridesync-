package com.example.RideSync.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
public class NominatimLocation {

    private String lat;
    private String lon;

    @JsonProperty("display_name")
    private String displayName;

    public NominatimLocation() {
    }

    public String getLat() {
        return lat;
    }

    public void setLat(String lat) {
        this.lat = lat;
    }

    public String getLon() {
        return lon;
    }

    public void setLon(String lon) {
        this.lon = lon;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }
}