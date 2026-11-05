package com.habitforest.mvp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

final class Habit {
    enum Mode { FOREST, DESERT }
    /** Six visual stages reached after 0, 1, 4, 9, 16 and 30 successful check-ins. */
    static final int[] STAGE_THRESHOLDS = {0, 1, 4, 9, 16, 30};
    /** Permanent-withering thresholds for the five growing stages. */
    static final int[] MISS_LIMITS = {1, 1, 2, 3, 7};
    static final String[] STAGE_NAMES = {"种子", "萌发", "出芽", "幼苗", "小树", "成年树"};

    final String id;
    String name;
    int species;
    int periodDays;
    int targetCount;
    final Mode mode;
    final List<String> reminderTimes;
    boolean deadlineReminder;
    String pausedUntil;
    final List<String> wateringDates;
    final List<GardenTree> trees;

    Habit(String name) {
        this(name, 0);
    }

    Habit(String name, int species) {
        this(name, species, 1, 1);
    }

    Habit(String name, int species, int periodDays, int targetCount) {
        this(name, species, periodDays, targetCount, Mode.FOREST);
    }

    Habit(String name, int species, int periodDays, int targetCount, Mode mode) {
        this(UUID.randomUUID().toString(), name, species, periodDays, targetCount,
                mode, new ArrayList<>(), true, "", new ArrayList<>(), new ArrayList<>());
        plantNewTree(species, LocalDate.now());
    }

    private Habit(String id, String name, int species, int periodDays, int targetCount,
                  Mode mode, List<String> reminderTimes, boolean deadlineReminder, String pausedUntil,
                  List<String> wateringDates,
                  List<GardenTree> trees) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.periodDays = clampPeriodDays(periodDays);
        this.targetCount = clampTargetCount(targetCount);
        this.mode = mode == null ? Mode.FOREST : mode;
        this.reminderTimes = reminderTimes;
        this.deadlineReminder = deadlineReminder;
        this.pausedUntil = pausedUntil == null ? "" : pausedUntil;
        this.wateringDates = wateringDates;
        this.trees = trees;
    }

    GardenTree activeTree() {
        for (int i = trees.size() - 1; i >= 0; i--) {
            GardenTree tree = trees.get(i);
            if (tree.status == GardenTree.Status.ACTIVE) return tree;
        }
        return null;
    }

    GardenTree latestTree() {
        return trees.isEmpty() ? null : trees.get(trees.size() - 1);
    }

    boolean hasActiveTree() {
        return activeTree() != null;
    }

    boolean plantNewTree() {
        return plantNewTree(LocalDate.now());
    }

    boolean plantNewTree(LocalDate plantedDate) {
        return plantNewTree(species, plantedDate);
    }

    boolean plantNewTree(int selectedSpecies, LocalDate plantedDate) {
        if (hasActiveTree()) return false;
        GardenTree previous = latestTree();
        boolean waitUntilTomorrow = mode == Mode.DESERT
                && previous != null
                && previous.status == GardenTree.Status.WITHERED
                && plantedDate.toString().equals(previous.finishedOn);
        species = Math.max(0, Math.min(2, selectedSpecies));
        pausedUntil = "";
        GardenTree planted = new GardenTree(species, plantedDate);
        trees.add(planted);
        if (waitUntilTomorrow) planted.advanceCompletedPeriod(plantedDate.plusDays(1));
        else if (mode == Mode.DESERT) planted.evaluatedPeriods = 0;
        return true;
    }

    boolean evaluate(LocalDate today) {
        GardenTree active = activeTree();
        if (active == null || isPaused(today)) return false;
        boolean changed = false;
        LocalDate until = pausedUntilDate();
        if (until != null && today.isAfter(until)) {
            restartSchedule(active, until.plusDays(1));
            pausedUntil = "";
            changed = true;
        }
        return (mode == Mode.DESERT
                ? active.evaluateDesertPeriods(today, periodDays, targetCount)
                : active.evaluateMisses(today, periodDays, targetCount)) || changed;
    }

    boolean isPaused(LocalDate date) {
        LocalDate until = pausedUntilDate();
        return hasActiveTree() && until != null && !date.isAfter(until);
    }

    boolean pauseUntil(LocalDate until, LocalDate today) {
        if (!hasActiveTree() || until == null || until.isBefore(today)) return false;
        pausedUntil = until.toString();
        return true;
    }

    boolean resume(LocalDate date) {
        GardenTree active = activeTree();
        if (active == null || pausedUntil.isEmpty()) return false;
        pausedUntil = "";
        restartSchedule(active, date);
        return true;
    }

    LocalDate pausedUntilDate() {
        return parseDate(pausedUntil, null);
    }

    boolean wateredToday() {
        return wateredOn(LocalDate.now());
    }

    boolean wateredOn(LocalDate date) {
        GardenTree active = activeTree();
        return active != null && (mode == Mode.DESERT
                ? active.actionsInPeriod(date, periodDays) >= targetCount
                : active.completedPeriod(date, periodDays, targetCount));
    }

    boolean recordedWaterOn(LocalDate date) {
        GardenTree active = activeTree();
        return active != null && active.wateredOn(date);
    }

    boolean water() {
        return water(LocalDate.now());
    }

    boolean water(LocalDate date) {
        GardenTree active = activeTree();
        if (active == null || isPaused(date) || isWaitingForPeriodStart(date) || wateredOn(date)) return false;
        boolean recorded = mode == Mode.DESERT
                ? active.flood(date, periodDays, targetCount)
                : active.water(date, periodDays, targetCount);
        if (!recorded) return false;
        wateringDates.add(date.toString());
        return true;
    }

    boolean canAdvanceCompletedPeriod(LocalDate date) {
        GardenTree active = activeTree();
        return periodDays > 1
                && active != null
                && !isPaused(date)
                && (mode == Mode.FOREST
                    ? active.completedPeriod(date, periodDays, targetCount)
                    : active.actionsInPeriod(date, periodDays) >= targetCount)
                && currentPeriodEnd(date).isAfter(date);
    }

    boolean advanceCompletedPeriod(LocalDate date) {
        if (!canAdvanceCompletedPeriod(date)) return false;
        activeTree().advanceCompletedPeriod(date.plusDays(1));
        return true;
    }

    boolean isWaitingForPeriodStart(LocalDate date) {
        GardenTree active = activeTree();
        return active != null && active.waitingForScheduledStart(date);
    }

    boolean simulateMiss(LocalDate date) {
        GardenTree active = activeTree();
        return active != null && active.simulateMiss(date);
    }

    boolean simulateSuccess(LocalDate date) {
        GardenTree active = activeTree();
        if (active == null) return false;
        if (mode == Mode.DESERT) return active.simulateDesertSuccess(date);
        boolean changed = false;
        while (activeTree() != null && periodProgress(date) < targetCount) {
            if (!water(date)) break;
            changed = true;
        }
        if (changed && activeTree() != null) activeTree().markPeriodEvaluated(date, periodDays);
        return changed;
    }

    void changeSchedule(int selectedPeriodDays, int selectedTargetCount, LocalDate date) {
        int nextDays = clampPeriodDays(selectedPeriodDays);
        int nextTarget = clampTargetCount(selectedTargetCount);
        if (periodDays == nextDays && targetCount == nextTarget) return;
        periodDays = nextDays;
        targetCount = nextTarget;
        GardenTree active = activeTree();
        if (active != null) {
            active.rebaseEvaluation(date, periodDays);
            if (mode == Mode.DESERT) active.evaluatedPeriods = 0;
        }
    }

    void setReminders(List<String> times, boolean deadlineEnabled) {
        reminderTimes.clear();
        for (String time : times) {
            if (time != null && time.matches("(?:[01]\\d|2[0-3]):[0-5]\\d") && !reminderTimes.contains(time)) {
                reminderTimes.add(time);
            }
        }
        Collections.sort(reminderTimes);
        deadlineReminder = deadlineEnabled;
    }

    int periodProgress(LocalDate date) {
        GardenTree active = activeTree();
        return active == null ? 0 : active.actionsInPeriod(date, periodDays);
    }

    LocalDate nextPeriodStart(LocalDate date) {
        GardenTree active = activeTree();
        LocalDate anchor = active == null ? date : active.scheduleAnchor(date);
        if (date.isBefore(anchor)) return anchor;
        return periodStart(anchor, periodIndex(anchor, date, periodDays) + 1, periodDays);
    }

    LocalDate currentPeriodStart(LocalDate date) {
        GardenTree active = activeTree();
        LocalDate anchor = active == null ? date : active.scheduleAnchor(date);
        return periodStart(anchor, periodIndex(anchor, date, periodDays), periodDays);
    }

    LocalDate currentPeriodEnd(LocalDate date) {
        GardenTree active = activeTree();
        LocalDate anchor = active == null ? date : active.scheduleAnchor(date);
        return periodEnd(anchor, periodIndex(anchor, date, periodDays), periodDays);
    }

    boolean canUndoLatestAction(LocalDate date) {
        GardenTree tree = activeTree();
        if (tree == null && latestTree() != null && latestTree().status == GardenTree.Status.MATURE) tree = latestTree();
        if (tree == null && mode == Mode.DESERT && latestTree() != null
                && latestTree().status == GardenTree.Status.WITHERED) tree = latestTree();
        return tree != null && tree.canUndoLatestAction(date, periodDays);
    }

    boolean undoLatestAction(LocalDate date) {
        GardenTree tree = activeTree();
        if (tree == null && latestTree() != null && latestTree().status == GardenTree.Status.MATURE) tree = latestTree();
        if (tree == null && mode == Mode.DESERT && latestTree() != null
                && latestTree().status == GardenTree.Status.WITHERED) tree = latestTree();
        if (tree == null || !(mode == Mode.DESERT
                ? tree.undoLatestFlood(date, periodDays, targetCount)
                : tree.undoLatestAction(date, periodDays, targetCount))) return false;
        LocalDate anchor = tree.scheduleAnchor(date);
        int targetPeriod = periodIndex(anchor, date, periodDays);
        for (int i = wateringDates.size() - 1; i >= 0; i--) {
            LocalDate watered = parseDate(wateringDates.get(i), null);
            if (watered != null && !watered.isBefore(anchor)
                    && periodIndex(anchor, watered, periodDays) == targetPeriod) {
                wateringDates.remove(i);
                break;
            }
        }
        return true;
    }

    boolean resetActiveTree(LocalDate date) {
        GardenTree active = activeTree();
        if (active == null) return false;
        for (String wateringDate : active.wateringDates) wateringDates.remove(wateringDate);
        trees.remove(active);
        GardenTree replacement = new GardenTree(active.species, date);
        if (mode == Mode.DESERT) replacement.evaluatedPeriods = 0;
        trees.add(replacement);
        pausedUntil = "";
        return true;
    }

    int stage() {
        GardenTree display = displayTree();
        return display == null ? 0 : display.stage();
    }

    int displaySpecies() {
        GardenTree display = displayTree();
        return display == null ? species : display.species;
    }

    int currentTreeWaterCount() {
        GardenTree display = displayTree();
        return display == null ? 0 : display.waterCount;
    }

    int totalWaterCount() {
        return wateringDates.size();
    }

    int nextStageTarget() {
        GardenTree display = displayTree();
        return display == null ? STAGE_THRESHOLDS[STAGE_THRESHOLDS.length - 1] : display.nextStageTarget();
    }

    int currentMisses() {
        GardenTree active = activeTree();
        return active == null ? 0 : active.missedInStage;
    }

    int currentMissLimit() {
        GardenTree active = activeTree();
        return active == null ? 0 : active.missLimit();
    }

    Health health() {
        return health(LocalDate.now());
    }

    Health health(LocalDate date) {
        GardenTree display = displayTree();
        if (display == null) return Health.NEW;
        if (isPaused(date)) return Health.PAUSED;
        if (isWaitingForPeriodStart(date)) return Health.WAITING;
        if (mode == Mode.DESERT && display.status == GardenTree.Status.ACTIVE) {
            int actions = display.actionsInPeriod(date, periodDays);
            return actions >= targetCount ? Health.FLOODED : actions > 0 ? Health.DAMP : Health.DRY;
        }
        return display.health(date, periodDays, targetCount);
    }

    int matureTreeCount() {
        int count = 0;
        for (GardenTree tree : trees) if (tree.status == GardenTree.Status.MATURE) count++;
        return count;
    }

    int witheredTreeCount() {
        int count = 0;
        for (GardenTree tree : trees) if (tree.status == GardenTree.Status.WITHERED) count++;
        return count;
    }

    List<GardenTree> gardenTrees() {
        return Collections.unmodifiableList(trees);
    }

    private GardenTree displayTree() {
        GardenTree active = activeTree();
        return active != null ? active : latestTree();
    }

    JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("schemaVersion", 9);
        object.put("id", id);
        object.put("name", name);
        object.put("species", species);
        object.put("periodDays", periodDays);
        object.put("targetCount", targetCount);
        object.put("mode", mode.name());
        JSONArray reminders = new JSONArray();
        for (String time : reminderTimes) reminders.put(time);
        object.put("reminderTimes", reminders);
        object.put("deadlineReminder", deadlineReminder);
        object.put("pausedUntil", pausedUntil);
        JSONArray dates = new JSONArray();
        for (String date : wateringDates) dates.put(date);
        object.put("wateringDates", dates);
        JSONArray treeArray = new JSONArray();
        for (GardenTree tree : trees) treeArray.put(tree.toJson());
        object.put("trees", treeArray);
        return object;
    }

    static Habit fromJson(JSONObject object) {
        int legacySpecies = Math.max(0, Math.min(2, object.optInt("species", 0)));
        boolean migratingPresetFrequency = !object.has("periodDays");
        int periodDays = !migratingPresetFrequency
                ? object.optInt("periodDays", 1)
                : legacyPeriodDays(object.optString("frequency", "DAILY"));
        int targetCount = object.optInt("targetCount", 1);
        Mode mode;
        try { mode = Mode.valueOf(object.optString("mode", Mode.FOREST.name())); }
        catch (Exception ignored) { mode = Mode.FOREST; }
        List<String> reminders = readDates(object.optJSONArray("reminderTimes"));
        reminders.removeIf(time -> !time.matches("(?:[01]\\d|2[0-3]):[0-5]\\d"));
        Collections.sort(reminders);
        boolean deadlineReminder = object.optBoolean("deadlineReminder", true);
        List<String> dates = readDates(object.optJSONArray("wateringDates"));
        List<GardenTree> trees = new ArrayList<>();
        JSONArray treeArray = object.optJSONArray("trees");
        if (treeArray != null) {
            for (int i = 0; i < treeArray.length(); i++) {
                JSONObject tree = treeArray.optJSONObject(i);
                if (tree != null) trees.add(GardenTree.fromJson(
                        tree, legacySpecies, periodDays, migratingPresetFrequency));
            }
        } else {
            String lastWatered = object.optString("lastWatered", "");
            if (dates.isEmpty() && !lastWatered.isEmpty()) dates.add(lastWatered);
            trees.add(GardenTree.fromLegacy(
                    legacySpecies,
                    object.optInt("waterCount", dates.size()),
                    lastWatered,
                    object.optString("recoveredOn", ""),
                    dates
            ));
        }
        if (trees.isEmpty()) trees.add(new GardenTree(legacySpecies, LocalDate.now()));
        return new Habit(
                object.optString("id", UUID.randomUUID().toString()),
                object.optString("name", "我的习惯"),
                trees.isEmpty() ? legacySpecies : trees.get(trees.size() - 1).species,
                periodDays,
                targetCount,
                mode,
                reminders,
                deadlineReminder,
                object.optString("pausedUntil", ""),
                dates,
                trees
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

    static String today() {
        return LocalDate.now().toString();
    }

    enum Health {
        NEW("等待第一次浇水"),
        DRY("保持干燥"),
        DAMP("仍在安全范围"),
        FLOODED("本周期已失败"),
        PAUSED("休息中"),
        WAITING("明天开始"),
        IN_PROGRESS("本周期进行中"),
        HEALTHY("本周期已完成"),
        DORMANT("休眠"),
        RECOVERING("正在复苏"),
        WITHERED("已经枯萎"),
        MATURE("已经长成");

        final String label;
        Health(String label) { this.label = label; }
    }

    static int periodIndex(LocalDate planted, LocalDate date, int periodDays) {
        if (date.isBefore(planted)) return 0;
        return (int) (java.time.temporal.ChronoUnit.DAYS.between(planted, date)
                / clampPeriodDays(periodDays));
    }

    static LocalDate periodStart(LocalDate planted, int period, int periodDays) {
        return planted.plusDays((long) Math.max(0, period) * clampPeriodDays(periodDays));
    }

    static LocalDate periodEnd(LocalDate planted, int period, int periodDays) {
        return periodStart(planted, period + 1, periodDays).minusDays(1);
    }

    private static int legacyPeriodDays(String raw) {
        if ("WEEKLY".equals(raw)) return 7;
        if ("HALF_MONTHLY".equals(raw)) return 15;
        if ("MONTHLY".equals(raw)) return 30;
        return 1;
    }

    private static int clampPeriodDays(int value) {
        return Math.max(1, Math.min(365, value));
    }

    private static int clampTargetCount(int value) {
        return Math.max(1, Math.min(99, value));
    }

    private static LocalDate parseDate(String raw, LocalDate fallback) {
        try {
            return LocalDate.parse(raw);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private void restartSchedule(GardenTree tree, LocalDate date) {
        if (mode == Mode.DESERT) tree.restartDesertSchedule(date);
        else tree.restartSchedule(date);
    }
}
