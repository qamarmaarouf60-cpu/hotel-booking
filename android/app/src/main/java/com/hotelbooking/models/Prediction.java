package com.hotelbooking.models;

import org.json.JSONObject;

public class Prediction {

    private final JSONObject data;

    public Prediction(JSONObject data) {
        this.data = data;
    }

    public int getId() {
        return data.optInt("id");
    }

    public Integer getReservationId() {

        if (data.isNull("reservation")) {
            return null;
        }

        return data.optInt("reservation");
    }

    public String getModelName() {
        return data.optString("model_name");
    }

    public String getModelLabel() {
        return data.optString("model_label");
    }

    public int getPrediction() {
        return data.optInt("prediction", -1);
    }

    public String getPredictionLabel() {
        return data.optString("prediction_label");
    }

    public double getProbability() {
        return data.optDouble("probability");
    }

    public double getProbabilityPercentage() {
        return data.optDouble("probability_percentage");
    }

    public String getRiskLevel() {
        return data.optString("risk_level");
    }

    public String getRiskLabel() {
        return data.optString("risk_label");
    }

    public String getRecommendation() {
        return data.optString("recommendation");
    }

    public String getCreatedAt() {
        return data.optString("created_at");
    }

    public JSONObject getInputData() {
        return data.optJSONObject("input_data");
    }

    public boolean isHighRisk() {
        return "high".equals(getRiskLevel());
    }

    public JSONObject getData() {
        return data;
    }
}