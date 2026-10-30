package com.habitforest.mvp;

import java.time.LocalDate;

/** Lightweight rule verification that can run without a test framework. */
public final class GardenRulesSelfTest {
    public static void main(String[] args) {
        verifiesGrowthThresholdsAndMaturity();
        verifiesMissLimits();
        verifiesMissesResetOnStageChange();
        verifiesManualReplanting();
        verifiesMixedSpeciesGarden();
        verifiesFlexibleSchedules();
        verifiesCurrentPeriodPresentationRules();
        verifiesReminderConfigurationPersistence();
        verifiesPauseStartsAFreshPeriod();
        verifiesCurrentPeriodUndo();
        verifiesDeveloperSimulationHelpers();
        System.out.println("Garden rule self-test passed");
    }

    private static void verifiesGrowthThresholdsAndMaturity() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        GardenTree tree = new GardenTree(0, start);
        int[] expectedStages = {1, 4, 9, 16, 30};
        for (int day = 0; day < 30; day++) {
            check(tree.water(start.plusDays(day)), "watering should succeed once per day");
            int count = day + 1;
            for (int stage = 1; stage < Habit.STAGE_THRESHOLDS.length; stage++) {
                if (count == expectedStages[stage - 1]) {
                    check(tree.stage() == stage, "unexpected stage at " + count + " check-ins");
                }
            }
        }
        check(tree.status == GardenTree.Status.MATURE, "30 check-ins should mature the tree");
    }

    private static void verifiesMissLimits() {
        int[] startingCounts = {0, 1, 4, 9, 16};
        LocalDate start = LocalDate.of(2026, 2, 1);
        for (int stage = 0; stage < Habit.MISS_LIMITS.length; stage++) {
            GardenTree tree = treeWithWaterings(start, startingCounts[stage]);
            int limit = Habit.MISS_LIMITS[stage];
            int firstDueOffset = Math.max(1, startingCounts[stage]);
            if (limit > 1) {
                tree.evaluateMisses(start.plusDays(firstDueOffset + limit - 1));
                check(tree.status == GardenTree.Status.ACTIVE, "tree died before stage miss limit");
            }
            tree.evaluateMisses(start.plusDays(firstDueOffset + limit));
            check(tree.status == GardenTree.Status.WITHERED, "tree should wither at stage " + stage + " miss limit");
        }
    }

    private static void verifiesMissesResetOnStageChange() {
        LocalDate start = LocalDate.of(2026, 3, 1);
        GardenTree tree = treeWithWaterings(start, 4);
        tree.evaluateMisses(start.plusDays(5));
        check(tree.missedInStage == 1, "stage miss should be recorded");
        tree.water(start.plusDays(5));
        tree.water(start.plusDays(6));
        tree.water(start.plusDays(7));
        tree.water(start.plusDays(8));
        tree.water(start.plusDays(9));
        check(tree.waterCount == 9 && tree.stage() == 3, "tree should enter stage four");
        check(tree.missedInStage == 0, "stage change should clear accumulated misses");
    }

    private static void verifiesManualReplanting() {
        Habit habit = new Habit("阅读", 0);
        check(habit.trees.size() == 1 && habit.hasActiveTree(), "habit should start with one active tree");
        habit.activeTree().status = GardenTree.Status.MATURE;
        check(!habit.hasActiveTree(), "completed tree should leave no active tree");
        check(habit.plantNewTree(), "manual replant should create a new active tree");
        check(habit.trees.size() == 2, "completed tree must remain in the garden");
        check(!habit.plantNewTree(), "a second active tree must not be created");
        check(habit.water(), "first daily check-in should succeed");
        check(!habit.water(), "same-day duplicate check-in must fail");
    }

    private static void verifiesDeveloperSimulationHelpers() {
        LocalDate date = LocalDate.of(2026, 5, 1);
        Habit habit = new Habit("运动", 1);
        check(habit.water(date), "developer success day should use the supplied date");
        check(!habit.water(date), "developer date must still reject duplicate check-ins");
        int historyBeforeReset = habit.trees.size();
        check(habit.resetActiveTree(date.plusDays(1)), "developer reset should replace the active tree");
        check(habit.trees.size() == historyBeforeReset, "reset should not create an extra garden record");
        check(habit.totalWaterCount() == 0, "reset should remove only the reset tree's test check-ins");
        check(habit.simulateMiss(date.plusDays(2)), "developer miss should be accepted");
        check(!habit.hasActiveTree(), "a first-stage simulated miss should permanently wither the tree");
    }

    private static void verifiesMixedSpeciesGarden() {
        LocalDate date = LocalDate.of(2026, 4, 1);
        Habit habit = new Habit("早睡", 0);
        check(habit.activeTree().species == 0, "first tree should use the selected species");
        habit.activeTree().status = GardenTree.Status.MATURE;
        check(habit.plantNewTree(2, date), "replant should accept a different species");
        check(habit.trees.size() == 2, "both trees should remain in the garden");
        check(habit.trees.get(0).species == 0, "historical tree species must not change");
        check(habit.trees.get(1).species == 2, "new tree should store its own species");
        check(habit.displaySpecies() == 2, "current display should use the active tree species");
    }

    private static void verifiesFlexibleSchedules() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        GardenTree drinking = new GardenTree(0, start);
        for (int i = 0; i < 7; i++) {
            check(drinking.water(start, 1, 8), "each action before the daily target should be accepted");
        }
        check(drinking.waterCount == 0, "partial progress must not grow the tree");
        check(drinking.water(start, 1, 8), "the eighth daily action should complete the period");
        check(drinking.waterCount == 1, "a completed target should grow the tree once");
        check(!drinking.water(start, 1, 8), "actions above the period target must be rejected");
        check(drinking.water(start.plusDays(1), 1, 8), "the next day should start a fresh period");

        Habit exercise = new Habit("运动", 0, 7, 3);
        LocalDate planted = LocalDate.now();
        check(exercise.water(planted) && exercise.water(planted) && exercise.water(planted),
                "three actions should complete a seven-day target");
        check(exercise.currentTreeWaterCount() == 1, "three actions should produce one successful cycle");
        check(!exercise.water(planted.plusDays(6)), "a completed seven-day period must reject extra actions");
        check(exercise.water(planted.plusDays(7)), "a new seven-day period should accept progress");

        GardenTree incomplete = new GardenTree(0, start);
        incomplete.water(start.plusDays(7), 7, 3);
        incomplete.water(start.plusDays(8), 7, 3);
        incomplete.evaluateMisses(start.plusDays(14), 7, 3);
        check(incomplete.status == GardenTree.Status.WITHERED,
                "an incomplete finished period should count as one miss");

        exercise.changeSchedule(14, 5, LocalDate.now());
        check(exercise.periodDays == 14 && exercise.targetCount == 5,
                "custom schedule changes should be stored on the habit");

        GardenTree legacy = GardenTree.fromLegacy(0, 1, "2026-01-01", "", java.util.List.of("2026-01-01"));
        check(legacy.evaluatedPeriods > 1, "legacy data should not accrue retroactive misses after migration");
    }

    private static void verifiesCurrentPeriodPresentationRules() {
        Habit habit = new Habit("运动", 0, 7, 3);
        LocalDate planted = LocalDate.now();
        check(habit.currentPeriodStart(planted.plusDays(3)).equals(planted),
                "current period should retain its planting-aligned start date");
        check(habit.currentPeriodEnd(planted.plusDays(3)).equals(planted.plusDays(6)),
                "seven-day period should end six days after it starts");
        check(habit.health(planted) == Habit.Health.NEW,
                "untouched active period should invite the first action without calling it a failure");
        check(habit.water(planted), "partial period action should be accepted");
        check(habit.health(planted) == Habit.Health.IN_PROGRESS,
                "an unfinished open period should be presented as in progress, not thirsty");
    }

    private static void verifiesReminderConfigurationPersistence() {
        Habit habit = new Habit("喝水", 0, 1, 8);
        habit.setReminders(java.util.List.of("20:30", "08:00", "08:00", "invalid"), false);
        check(habit.reminderTimes.equals(java.util.List.of("08:00", "20:30")),
                "reminder times should be validated, deduplicated and sorted");
        check(!habit.deadlineReminder, "deadline reminder preference should be configurable");
    }

    private static void verifiesPauseStartsAFreshPeriod() {
        LocalDate today = LocalDate.now();
        Habit habit = new Habit("运动", 0, 7, 3);
        check(habit.water(today), "progress before a pause should be accepted");
        check(habit.pauseUntil(today.plusDays(5), today), "active habit should be pausable");
        check(habit.isPaused(today.plusDays(3)), "pause should include its end date");
        check(!habit.water(today.plusDays(3)), "watering should be disabled during a pause");
        check(!habit.evaluate(today.plusDays(5)), "pause should not accrue misses");
        check(habit.evaluate(today.plusDays(6)), "expired pause should resume the schedule");
        check(!habit.isPaused(today.plusDays(6)), "habit should leave paused state after the end date");
        check(habit.currentPeriodStart(today.plusDays(6)).equals(today.plusDays(6)),
                "resume should begin a fresh period");
        check(habit.periodProgress(today.plusDays(6)) == 0,
                "actions from before the pause must not count in the fresh period");
    }

    private static void verifiesCurrentPeriodUndo() {
        LocalDate today = LocalDate.now();
        Habit partial = new Habit("喝水", 0, 1, 2);
        check(partial.water(today) && partial.water(today), "two actions should complete the period");
        check(partial.currentTreeWaterCount() == 1, "completed period should grow once");
        check(partial.undoLatestAction(today), "latest current-period action should be undoable");
        check(partial.periodProgress(today) == 1 && partial.currentTreeWaterCount() == 0,
                "undo should reverse both progress and growth when target is no longer met");

        Habit mature = new Habit("阅读", 0, 1, 1);
        for (int day = 0; day < 30; day++) check(mature.water(today.plusDays(day)), "maturity setup should water");
        LocalDate finalDay = today.plusDays(29);
        check(!mature.hasActiveTree(), "tree should be mature before undo");
        check(mature.undoLatestAction(finalDay), "the action that caused maturity should be undoable");
        check(mature.hasActiveTree() && mature.currentTreeWaterCount() == 29,
                "undoing maturity should restore the active tree at 29 cycles");
    }

    private static GardenTree treeWithWaterings(LocalDate start, int count) {
        GardenTree tree = new GardenTree(0, start);
        for (int day = 0; day < count; day++) tree.water(start.plusDays(day));
        return tree;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
