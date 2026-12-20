package com.hotelbooking.models;

import org.json.JSONObject;

public class Room {

    private final JSONObject data;

    public Room(JSONObject data) {
        this.data = data;
    }

    public int getId() {
        return data.optInt("id");
    }

    public int getHotelId() {
        return data.optInt("hotel");
    }

    public String getHotelName() {
        return data.optString("hotel_name");
    }

    public String getNumber() {
        return data.optString("number");
    }

    public String getRoomType() {
        return data.optString("room_type");
    }

    public int getCapacity() {
        return data.optInt("capacity");
    }

    public String getPricePerNight() {
        return data.optString("price_per_night");
    }

    public String getDescription() {
        return data.optString("description");
    }

    public boolean isActive() {
        return data.optBoolean("is_active");
    }

    public String getRoomTypeLabel() {

        switch (getRoomType()) {

            case "single":
                return "Chambre simple";

            case "double":
                return "Chambre double";

            case "family":
                return "Chambre familiale";

            case "suite":
                return "Suite";

            default:
                return getRoomType();
        }
    }

    public JSONObject getData() {
        return data;
    }

    @Override
    public String toString() {

        return "Chambre " + getNumber()
                + " - " + getRoomTypeLabel();
    }
}