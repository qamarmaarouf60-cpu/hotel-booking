package com.hotelbooking.utils;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PredictionIndex {

    private PredictionIndex() {
    }

    public static Map<Integer, JSONObject> latest(
            List<JSONObject> rows
    ) {

        Map<Integer, JSONObject> result = new HashMap<>();

        for (JSONObject row : rows) {

            int reservation = row.optInt(
                    "reservation",
                    -1
            );

            if (reservation <= 0) {
                continue;
            }

            JSONObject current = result.get(reservation);

            if (current == null
                    || row.optInt("id") > current.optInt("id")) {

                result.put(reservation, row);
            }
        }

        return result;
    }
}