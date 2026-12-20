package com.hotelbooking.models;

import org.json.JSONObject;

public class Reservation {

    private final JSONObject data;

    private String risk = "unknown";

    public Reservation(JSONObject data) {
        this.data = data;
    }

    public int getId() {
        return data.optInt("id");
    }

    public String getHotel() {
        return data.optString("hotel_name");
    }

    public String getRoom() {
        return data.optString("room_number");
    }

    public String getArrival() {
        return data.optString("arrival_date");
    }

    public String getDeparture() {
        return data.optString("departure_date");
    }

    public String getStatus() {
        return data.optString("status");
    }

    public String getPrice() {
        return data.optString("total_price");
    }

    public String getUsername() {
        return data.optString("username");
    }

    public boolean isActive() {
        return "pending".equals(getStatus())
                || "confirmed".equals(getStatus());
    }

    public void setRisk(String risk) {
        this.risk = risk;
    }

    public String getRisk() {
        return risk;
    }

    public JSONObject getData() {
        return data;
    }
}