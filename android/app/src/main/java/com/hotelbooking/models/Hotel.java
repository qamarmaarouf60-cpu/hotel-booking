package com.hotelbooking.models;

import org.json.JSONObject;

public class Hotel {

    private final JSONObject data;

    public Hotel(JSONObject data) {
        this.data = data;
    }

    public int getId() {
        return data.optInt("id");
    }

    public String getName() {
        return data.optString("name");
    }

    public String getHotelType() {
        return data.optString("hotel_type");
    }

    public String getCity() {
        return data.optString("city");
    }

    public String getAddress() {
        return data.optString("address");
    }

    public String getDescription() {
        return data.optString("description");
    }

    public int getStars() {
        return data.optInt("stars");
    }

    public boolean isActive() {
        return data.optBoolean("is_active");
    }

    public JSONObject getData() {
        return data;
    }

    @Override
    public String toString() {
        return getName() + " - " + getCity();
    }
}