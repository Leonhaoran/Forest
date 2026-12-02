package com.habitforest.mvp;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

final class CycleFootprint {
    enum Result {
        COMPLETED("周期达标"), INTERRUPTED("周期中断"), PAUSED("习惯暂停");

        final String label;

        Result(String label) {
            this.label = label;
        }
    }

    final LocalDate start;
    final LocalDate through;
    final Result result;
    final int scheduleActionOffset;

    CycleFootprint(LocalDate start, LocalDate through, Result result, int scheduleActionOffset) {
        this.start = start;
        this.through = through;
        this.result = result;
        this.scheduleActionOffset = scheduleActionOffset;
    }

    boolean appearsOn(LocalDate date) {
        if (result == Result.PAUSED) return !date.isBefore(start) && !date.isAfter(through);
        return date.equals(through);
    }

    JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("start", start.toString());
        object.put("through", through.toString());
        object.put("result", result.name());
        object.put("scheduleActionOffset", scheduleActionOffset);
        return object;
    }

    static CycleFootprint fromJson(JSONObject object) {
        if (object == null) return null;
        try {
            LocalDate start = LocalDate.parse(object.optString("start"));
            LocalDate through = LocalDate.parse(object.optString("through"));
            Result result = Result.valueOf(object.optString("result"));
            return through.isBefore(start) ? null
                    : new CycleFootprint(start, through, result, object.optInt("scheduleActionOffset", 0));
        } catch (DateTimeParseException | IllegalArgumentException ignored) {
            return null;
        }
    }
}
