package com.habitforest.mvp;

import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class Habit {
    static final int[] STAGE_THRESHOLDS = {0, 1, 3, 5, 8, 14};
    static final String[] STAGE_NAMES = {"种子", "萌发", "出芽", "幼苗", "小树", "成年树"};

    final String id;
    String name;
    int waterCount;
    String lastWatered;
    String recoveredOn;
    int species;
    final List<String> wateringDates;

    Habit(String name) {
        this(UUID.randomUUID().toString(), name, 0, "", "", 0, new ArrayList<>());
    }

    Habit(String name, int species) {
        this(UUID.randomUUID().toString(), name, 0, "", "", species, new ArrayList<>());
    }

    private Habit(String id, String name, int waterCount, String lastWatered, String recoveredOn,
                  int species, List<String> wateringDates) {
        this.id = id;
        this.name = name;
        this.waterCount = waterCount;
        this.lastWatered = lastWatered;
        this.recoveredOn = recoveredOn;
        this.species = species;
        this.wateringDates = wateringDates;
    }

    boolean wateredToday() {
        return today().equals(lastWatered);
    }

    void water() {
        if (wateredToday()) return;
        long gap = daysSinceWatering();
        waterCount += 1;
        if (gap >= 2 && gap < Long.MAX_VALUE) recoveredOn = today();
        lastWatered = today();
        wateringDates.add(today());
    }

    int stage() {
        int result = 0;
        for (int i = 0; i < STAGE_THRESHOLDS.length; i++) {
            if (waterCount >= STAGE_THRESHOLDS[i]) result = i;
        }
        return result;
    }

    int nextStageTarget() {
        int current = stage();
        return current == STAGE_THRESHOLDS.length - 1 ? STAGE_THRESHOLDS[current] : STAGE_THRESHOLDS[current + 1];
    }

    long daysSinceWatering() {
        if (lastWatered == null || lastWatered.isEmpty()) return Long.MAX_VALUE;
        try {
            return Math.max(0, ChronoUnit.DAYS.between(LocalDate.parse(lastWatered), LocalDate.now()));
        } catch (Exception ignored) {
            return Long.MAX_VALUE;
        }
    }

    Health health() {
        if (today().equals(recoveredOn)) return Health.RECOVERING;
        long days = daysSinceWatering();
        if (days == Long.MAX_VALUE) return Health.NEW;
        if (days == 0) return Health.HEALTHY;
        if (days == 1) return Health.THIRSTY;
        if (days <= 3) return Health.DORMANT;
        return Health.WITHERED;
    }

    JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("name", name);
        object.put("waterCount", waterCount);
        object.put("lastWatered", lastWatered);
        object.put("recoveredOn", recoveredOn);
        object.put("species", species);
        JSONArray dates = new JSONArray();
        for (String date : wateringDates) dates.put(date);
        object.put("wateringDates", dates);
        return object;
    }

    static Habit fromJson(JSONObject object) {
        List<String> dates = new ArrayList<>();
        JSONArray array = object.optJSONArray("wateringDates");
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                String date = array.optString(i, "");
                if (!date.isEmpty()) dates.add(date);
            }
        }
        String lastWatered = object.optString("lastWatered", "");
        if (dates.isEmpty() && !lastWatered.isEmpty()) dates.add(lastWatered);
        return new Habit(
                object.optString("id", UUID.randomUUID().toString()),
                object.optString("name", "我的习惯"),
                object.optInt("waterCount", 0),
                lastWatered,
                object.optString("recoveredOn", ""),
                Math.max(0, Math.min(2, object.optInt("species", 0))),
                dates
        );
    }

    static String today() {
        return LocalDate.now().toString();
    }

    enum Health {
        NEW("等待第一次浇水"),
        HEALTHY("今天已浇水"),
        THIRSTY("缺水"),
        DORMANT("休眠"),
        RECOVERING("正在复苏"),
        WITHERED("已经枯萎");

        final String label;
        Health(String label) { this.label = label; }
    }
}
