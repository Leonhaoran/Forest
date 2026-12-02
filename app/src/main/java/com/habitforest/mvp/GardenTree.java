package com.habitforest.mvp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One immutable-in-history growing cycle inside a habit garden. */
final class GardenTree {
    enum Status { ACTIVE, MATURE, WITHERED }

    final String id;
    final int species;
    final String plantedOn;
    String periodAnchorOn;
    int scheduleActionOffset;
    boolean scheduledStart;
    final List<String> wateringDates;
    final List<CycleFootprint> cycleFootprints = new ArrayList<>();
    int waterCount;
    int missedInStage;
    private int missesBeforeLastStageAdvance;
    int evaluatedPeriods;
    String evaluatedThrough;
    String lastWatered;
    String interruptedBeforePeriod;
    String finishedOn;
    Status status;

    GardenTree(int species, LocalDate plantedDate) {
        this(
                UUID.randomUUID().toString(),
                clampSpecies(species),
                plantedDate.toString(),
                plantedDate.toString(),
                0,
                false,
                0,
                0,
                1,
                plantedDate.toString(),
                "",
                "",
                "",
                Status.ACTIVE,
                new ArrayList<>()
        );
    }

    private GardenTree(String id, int species, String plantedOn, String periodAnchorOn,
                       int scheduleActionOffset, boolean scheduledStart,
                       int waterCount, int missedInStage,
                       int evaluatedPeriods,
                       String evaluatedThrough, String lastWatered, String interruptedBeforePeriod,
                       String finishedOn, Status status, List<String> wateringDates) {
        this.id = id;
        this.species = clampSpecies(species);
        this.plantedOn = plantedOn;
        this.periodAnchorOn = periodAnchorOn;
        this.scheduleActionOffset = Math.max(0, Math.min(scheduleActionOffset, wateringDates.size()));
        this.scheduledStart = scheduledStart;
        this.waterCount = Math.max(0, waterCount);
        this.missedInStage = Math.max(0, missedInStage);
        this.evaluatedPeriods = Math.max(0, evaluatedPeriods);
        this.evaluatedThrough = evaluatedThrough;
        this.lastWatered = lastWatered;
        this.interruptedBeforePeriod = interruptedBeforePeriod;
        this.finishedOn = finishedOn;
        this.status = status;
        this.wateringDates = wateringDates;
    }

    int stage() {
        int result = 0;
        for (int i = 0; i < Habit.STAGE_THRESHOLDS.length; i++) {
            if (waterCount >= Habit.STAGE_THRESHOLDS[i]) result = i;
        }
        return result;
    }

    int nextStageTarget() {
        int current = stage();
        return current == Habit.STAGE_THRESHOLDS.length - 1
                ? Habit.STAGE_THRESHOLDS[current]
                : Habit.STAGE_THRESHOLDS[current + 1];
    }

    int missLimit() {
        int stage = stage();
        if (stage >= Habit.MISS_LIMITS.length) return Integer.MAX_VALUE;
        return Habit.MISS_LIMITS[stage];
    }

    boolean wateredOn(LocalDate date) {
        return wateringDates.contains(date.toString());
    }

    int actionsInPeriod(LocalDate date, int periodDays) {
        LocalDate anchor = scheduleAnchor(date);
        int targetPeriod = Habit.periodIndex(anchor, date, periodDays);
        int count = 0;
        for (int i = scheduleActionOffset; i < wateringDates.size(); i++) {
            String raw = wateringDates.get(i);
            LocalDate watered = parseDate(raw, null);
            if (watered != null && !watered.isBefore(anchor)
                    && Habit.periodIndex(anchor, watered, periodDays) == targetPeriod) count++;
        }
        return count;
    }

    LocalDate scheduleAnchor(LocalDate fallback) {
        return parseDate(periodAnchorOn, parseDate(plantedOn, fallback));
    }

    boolean completedPeriod(LocalDate date, int periodDays, int targetCount) {
        return actionsInPeriod(date, periodDays) >= Math.max(1, targetCount);
    }

    boolean water(LocalDate today) {
        return water(today, 1, 1);
    }

    boolean water(LocalDate today, int periodDays, int targetCount) {
        if (status != Status.ACTIVE) return false;
        if (today.isBefore(scheduleAnchor(today))) {
            if (scheduledStart) return false;
            restartSchedule(today);
        }
        if (completedPeriod(today, periodDays, targetCount)) return false;
        int previousStage = stage();
        lastWatered = today.toString();
        wateringDates.add(today.toString());

        if (!completedPeriod(today, periodDays, targetCount)) return true;
        int previousMisses = missedInStage;
        registerSuccess(today);
        recordCycleResult(periodStartFor(today, periodDays), today, CycleFootprint.Result.COMPLETED);
        if (stage() > previousStage) missesBeforeLastStageAdvance = previousMisses;
        return true;
    }

    /** Records the one harmful watering event that makes a desert period fail. */
    boolean flood(LocalDate today, int periodDays, int failureThreshold) {
        if (status != Status.ACTIVE) return false;
        if (today.isBefore(scheduleAnchor(today))
                || actionsInPeriod(today, periodDays) >= Math.max(1, failureThreshold)) return false;
        lastWatered = today.toString();
        wateringDates.add(today.toString());
        if (actionsInPeriod(today, periodDays) >= Math.max(1, failureThreshold)) {
            LocalDate anchor = scheduleAnchor(today);
            int period = Habit.periodIndex(anchor, today, periodDays);
            registerMiss(today);
            recordCycleResult(Habit.periodStart(anchor, period, periodDays), today,
                    CycleFootprint.Result.INTERRUPTED);
            evaluatedPeriods = Math.max(evaluatedPeriods, period + 1);
            evaluatedThrough = today.toString();
        }
        return true;
    }

    boolean canUndoLatestAction(LocalDate date, int periodDays) {
        return actionsInPeriod(date, periodDays) > 0;
    }

    boolean undoLatestAction(LocalDate date, int periodDays, int targetCount) {
        if (status == Status.WITHERED || !canUndoLatestAction(date, periodDays)) return false;
        boolean completedBefore = completedPeriod(date, periodDays, targetCount);
        LocalDate anchor = scheduleAnchor(date);
        int targetPeriod = Habit.periodIndex(anchor, date, periodDays);
        for (int i = wateringDates.size() - 1; i >= scheduleActionOffset; i--) {
            LocalDate watered = parseDate(wateringDates.get(i), null);
            if (watered != null && !watered.isBefore(anchor)
                    && Habit.periodIndex(anchor, watered, periodDays) == targetPeriod) {
                wateringDates.remove(i);
                break;
            }
        }
        if (completedBefore && !completedPeriod(date, periodDays, targetCount)) {
            removeCycleFootprint(Habit.periodStart(anchor, targetPeriod, periodDays), false);
            int previousStage = stage();
            waterCount = Math.max(0, waterCount - 1);
            if (stage() < previousStage) {
                missedInStage = missesBeforeLastStageAdvance;
                missesBeforeLastStageAdvance = 0;
            }
            if (status == Status.MATURE) {
                status = Status.ACTIVE;
                finishedOn = "";
            }
        }
        lastWatered = "";
        for (String raw : wateringDates) if (raw.compareTo(lastWatered) > 0) lastWatered = raw;
        return true;
    }

    boolean undoLatestFlood(LocalDate date, int periodDays, int failureThreshold) {
        if (!canUndoLatestAction(date, periodDays)) return false;
        LocalDate anchor = scheduleAnchor(date);
        int targetPeriod = Habit.periodIndex(anchor, date, periodDays);
        boolean failedBefore = actionsInPeriod(date, periodDays) >= Math.max(1, failureThreshold);
        for (int i = wateringDates.size() - 1; i >= scheduleActionOffset; i--) {
            LocalDate watered = parseDate(wateringDates.get(i), null);
            if (watered != null && !watered.isBefore(anchor)
                    && Habit.periodIndex(anchor, watered, periodDays) == targetPeriod) {
                wateringDates.remove(i);
                lastWatered = "";
                for (String raw : wateringDates) if (raw.compareTo(lastWatered) > 0) lastWatered = raw;
                if (failedBefore) {
                    removeCycleFootprint(Habit.periodStart(anchor, targetPeriod, periodDays), false);
                    missedInStage = Math.max(0, missedInStage - 1);
                    evaluatedPeriods = Math.min(evaluatedPeriods, targetPeriod);
                    evaluatedThrough = date.toString();
                    if (status == Status.WITHERED) {
                        status = Status.ACTIVE;
                        finishedOn = "";
                    }
                }
                return true;
            }
        }
        return false;
    }

    /** Evaluates completed schedule periods. The planting period itself is a grace period. */
    boolean evaluateMisses(LocalDate today) {
        return evaluateMisses(today, 1, 1);
    }

    boolean evaluateMisses(LocalDate today, int periodDays, int targetCount) {
        if (status != Status.ACTIVE) return false;
        LocalDate anchor = scheduleAnchor(today);
        int completedPeriods = Math.max(0, Habit.periodIndex(anchor, today, periodDays));
        boolean changed = false;

        while (evaluatedPeriods < completedPeriods) {
            int period = evaluatedPeriods;
            evaluatedPeriods += 1;
            LocalDate start = Habit.periodStart(anchor, period, periodDays);
            evaluatedThrough = start.toString();
            changed = true;
            LocalDate end = Habit.periodEnd(anchor, period, periodDays);
            if (completedPeriod(start, periodDays, targetCount)) {
                if (!hasCycleResult(start)) recordCycleResult(start, end, CycleFootprint.Result.COMPLETED);
                continue;
            }
            registerMiss(end);
            recordCycleResult(start, end, CycleFootprint.Result.INTERRUPTED);
            if (status == Status.WITHERED) break;
        }
        return changed;
    }

    boolean evaluateDesertPeriods(LocalDate today, int periodDays, int failureThreshold) {
        if (status != Status.ACTIVE) return false;
        LocalDate anchor = scheduleAnchor(today);
        int completedPeriods = Math.max(0, Habit.periodIndex(anchor, today, periodDays));
        boolean changed = false;
        while (evaluatedPeriods < completedPeriods) {
            int period = evaluatedPeriods++;
            LocalDate start = Habit.periodStart(anchor, period, periodDays);
            LocalDate end = Habit.periodEnd(anchor, period, periodDays);
            evaluatedThrough = end.toString();
            changed = true;
            boolean failed = actionsInPeriod(start, periodDays) >= Math.max(1, failureThreshold);
            if (failed) registerMiss(end);
            else registerSuccess(end);
            recordCycleResult(start, end, failed ? CycleFootprint.Result.INTERRUPTED
                    : CycleFootprint.Result.COMPLETED);
            if (status != Status.ACTIVE) break;
        }
        return changed;
    }

    boolean simulateDesertSuccess(LocalDate day) {
        if (status != Status.ACTIVE) return false;
        evaluatedPeriods += 1;
        evaluatedThrough = day.toString();
        registerSuccess(day);
        return true;
    }

    boolean simulateMiss(LocalDate day) {
        if (status != Status.ACTIVE) return false;
        evaluatedThrough = day.toString();
        evaluatedPeriods += 1;
        registerMiss(day);
        interruptedBeforePeriod = day.toString();
        return true;
    }

    void markPeriodEvaluated(LocalDate day, int periodDays) {
        LocalDate anchor = scheduleAnchor(day);
        evaluatedPeriods = Math.max(evaluatedPeriods, Habit.periodIndex(anchor, day, periodDays) + 1);
        evaluatedThrough = day.toString();
    }

    void rebaseEvaluation(LocalDate date, int periodDays) {
        restartSchedule(date);
    }

    void advanceCompletedPeriod(LocalDate startDate, boolean interrupted) {
        restartSchedule(startDate);
        // Unlike a newly planted tree, an intentionally advanced cycle is not a grace period.
        evaluatedPeriods = 0;
        scheduledStart = true;
        if (interrupted) interruptedBeforePeriod = startDate.toString();
    }

    private LocalDate periodStartFor(LocalDate date, int periodDays) {
        LocalDate anchor = scheduleAnchor(date);
        return Habit.periodStart(anchor, Habit.periodIndex(anchor, date, periodDays), periodDays);
    }

    boolean hasCycleResult(LocalDate start) {
        for (CycleFootprint footprint : cycleFootprints) {
            if (footprint.scheduleActionOffset == scheduleActionOffset && footprint.start.equals(start)
                    && footprint.result != CycleFootprint.Result.PAUSED) return true;
        }
        return false;
    }

    void recordCycleResult(LocalDate start, LocalDate through, CycleFootprint.Result result) {
        boolean paused = result == CycleFootprint.Result.PAUSED;
        removeCycleFootprint(start, paused);
        if (!through.isBefore(start)) {
            cycleFootprints.add(new CycleFootprint(start, through, result, scheduleActionOffset));
        }
    }

    private void removeCycleFootprint(LocalDate start, boolean paused) {
        cycleFootprints.removeIf(footprint -> footprint.scheduleActionOffset == scheduleActionOffset
                && footprint.start.equals(start)
                && (footprint.result == CycleFootprint.Result.PAUSED) == paused);
    }

    boolean waitingForScheduledStart(LocalDate date) {
        return scheduledStart && date.isBefore(scheduleAnchor(date));
    }

    void restartSchedule(LocalDate date) {
        periodAnchorOn = date.toString();
        scheduleActionOffset = wateringDates.size();
        evaluatedPeriods = 1;
        evaluatedThrough = date.toString();
        interruptedBeforePeriod = "";
        scheduledStart = false;
    }

    void restartDesertSchedule(LocalDate date) {
        restartSchedule(date);
        evaluatedPeriods = 0;
    }

    private void registerSuccess(LocalDate day) {
        int previousStage = stage();
        waterCount += 1;
        if (stage() > previousStage) missedInStage = 0;
        if (waterCount >= Habit.STAGE_THRESHOLDS[Habit.STAGE_THRESHOLDS.length - 1]) {
            status = Status.MATURE;
            finishedOn = day.toString();
        }
    }

    private void registerMiss(LocalDate day) {
        missedInStage += 1;
        if (missedInStage >= missLimit()) {
            status = Status.WITHERED;
            finishedOn = day.toString();
        }
    }

    Habit.Health health(LocalDate today) {
        return health(today, 1, 1);
    }

    Habit.Health health(LocalDate today, int periodDays, int targetCount) {
        if (status == Status.MATURE) return Habit.Health.MATURE;
        if (status == Status.WITHERED) return Habit.Health.WITHERED;
        if (previousPeriodInterrupted(today, periodDays, targetCount, Habit.Mode.FOREST)) {
            return Habit.Health.DORMANT;
        }
        if (completedPeriod(today, periodDays, targetCount)) return Habit.Health.HEALTHY;
        if (lastWatered == null || lastWatered.isEmpty()) return Habit.Health.NEW;
        return Habit.Health.IN_PROGRESS;
    }

    boolean previousPeriodInterrupted(LocalDate date, int periodDays, int targetCount, Habit.Mode mode) {
        LocalDate anchor = scheduleAnchor(date);
        if (date.isBefore(anchor)) return false;
        int period = Habit.periodIndex(anchor, date, periodDays);
        LocalDate start = Habit.periodStart(anchor, period, periodDays);
        // Early advancement and developer simulation can settle a cycle outside its original schedule.
        if (start.toString().equals(interruptedBeforePeriod)) return true;
        if (period == 0) return false;
        LocalDate previousStart = Habit.periodStart(anchor, period - 1, periodDays);
        if (mode == Habit.Mode.DESERT) return completedPeriod(previousStart, periodDays, targetCount);
        boolean previousWasGracePeriod = period == 1 && !scheduledStart;
        return !previousWasGracePeriod && !completedPeriod(previousStart, periodDays, targetCount);
    }

    JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("species", species);
        object.put("plantedOn", plantedOn);
        object.put("periodAnchorOn", periodAnchorOn);
        object.put("scheduleActionOffset", scheduleActionOffset);
        object.put("scheduledStart", scheduledStart);
        object.put("waterCount", waterCount);
        object.put("missedInStage", missedInStage);
        object.put("missesBeforeLastStageAdvance", missesBeforeLastStageAdvance);
        object.put("evaluatedPeriods", evaluatedPeriods);
        object.put("evaluatedThrough", evaluatedThrough);
        object.put("lastWatered", lastWatered);
        object.put("interruptedBeforePeriod", interruptedBeforePeriod);
        object.put("finishedOn", finishedOn);
        object.put("status", status.name());
        JSONArray dates = new JSONArray();
        for (String date : wateringDates) dates.put(date);
        object.put("wateringDates", dates);
        JSONArray footprints = new JSONArray();
        for (CycleFootprint footprint : cycleFootprints) footprints.put(footprint.toJson());
        object.put("cycleFootprints", footprints);
        return object;
    }

    static GardenTree fromJson(JSONObject object, int fallbackSpecies, int periodDays,
                               boolean recomputeEvaluatedPeriods) {
        List<String> dates = readDates(object.optJSONArray("wateringDates"));
        String plantedOn = object.optString("plantedOn", Habit.today());
        int waterCount = object.has("waterCount")
                ? Math.max(0, object.optInt("waterCount", 0))
                : dates.size();
        Status status;
        try {
            status = Status.valueOf(object.optString("status", Status.ACTIVE.name()));
        } catch (Exception ignored) {
            status = Status.ACTIVE;
        }
        if (waterCount >= Habit.STAGE_THRESHOLDS[Habit.STAGE_THRESHOLDS.length - 1]) {
            status = Status.MATURE;
        }
        LocalDate plantedDate = parseDate(plantedOn, LocalDate.now());
        LocalDate evaluatedDate = parseDate(object.optString("evaluatedThrough", plantedOn), plantedDate);
        int migratedPeriods = Habit.periodIndex(plantedDate, evaluatedDate, periodDays) + 1;
        GardenTree tree = new GardenTree(
                object.optString("id", UUID.randomUUID().toString()),
                object.has("species") ? object.optInt("species", fallbackSpecies) : fallbackSpecies,
                plantedOn,
                object.optString("periodAnchorOn", plantedOn),
                object.optInt("scheduleActionOffset", 0),
                object.optBoolean("scheduledStart", false),
                waterCount,
                object.optInt("missedInStage", 0),
                recomputeEvaluatedPeriods
                        ? migratedPeriods
                        : object.optInt("evaluatedPeriods", migratedPeriods),
                object.optString("evaluatedThrough", plantedOn),
                object.optString("lastWatered", dates.isEmpty() ? "" : dates.get(dates.size() - 1)),
                object.optString("interruptedBeforePeriod", ""),
                object.optString("finishedOn", ""),
                status,
                dates
        );
        tree.missesBeforeLastStageAdvance = Math.max(0, object.optInt("missesBeforeLastStageAdvance", 0));
        JSONArray footprints = object.optJSONArray("cycleFootprints");
        if (footprints != null) {
            for (int i = 0; i < footprints.length(); i++) {
                CycleFootprint footprint = CycleFootprint.fromJson(footprints.optJSONObject(i));
                if (footprint != null) tree.cycleFootprints.add(footprint);
            }
        }
        return tree;
    }

    static GardenTree fromLegacy(int species, int waterCount, String lastWatered,
                                 List<String> wateringDates) {
        List<String> dates = new ArrayList<>(wateringDates);
        String plantedOn = dates.isEmpty() ? Habit.today() : dates.get(0);
        Status status = waterCount >= Habit.STAGE_THRESHOLDS[Habit.STAGE_THRESHOLDS.length - 1]
                ? Status.MATURE : Status.ACTIVE;
        LocalDate plantedDate = parseDate(plantedOn, LocalDate.now());
        int migratedPeriods = Habit.periodIndex(plantedDate, LocalDate.now(), 1) + 1;
        return new GardenTree(
                UUID.randomUUID().toString(),
                species,
                plantedOn,
                plantedOn,
                0,
                false,
                waterCount,
                0,
                migratedPeriods,
                Habit.today(),
                lastWatered,
                "",
                status == Status.MATURE ? lastWatered : "",
                status,
                dates
        );
    }

    private static List<String> readDates(JSONArray array) {
        List<String> dates = new ArrayList<>();
        if (array == null) return dates;
        for (int i = 0; i < array.length(); i++) {
            String date = array.optString(i, "");
            if (!date.isEmpty()) dates.add(date);
        }
        return dates;
    }

    private static LocalDate parseDate(String raw, LocalDate fallback) {
        try {
            return LocalDate.parse(raw);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static int clampSpecies(int species) {
        return Math.max(0, Math.min(2, species));
    }
}
