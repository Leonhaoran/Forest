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
        verifiesDormancyOnlyTracksPreviousPeriod();
        verifiesPauseStartsAFreshPeriod();
        verifiesCurrentPeriodUndo();
        verifiesSettlementBeforeWatering();
        verifiesUndoRestoresStageMisses();
        verifiesTrackedCycleFootprints();
        verifiesEarlyPeriodAdvance();
        verifiesDesertModeRules();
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

        GardenTree legacy = GardenTree.fromLegacy(0, 1, "2026-01-01", java.util.List.of("2026-01-01"));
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

    private static void verifiesDormancyOnlyTracksPreviousPeriod() {
        LocalDate planted = LocalDate.now();
        Habit forest = new Habit("阅读", 0, 2, 2);
        for (int i = 0; i < 4; i++) {
            LocalDate day = planted.plusDays(i * 2L);
            forest.evaluate(day);
            check(forest.water(day) && forest.water(day), "forest setup should complete each period");
        }
        LocalDate missed = planted.plusDays(8);
        forest.evaluate(missed);
        check(forest.water(missed) && forest.health(missed.plusDays(1)) != Habit.Health.DORMANT,
                "an open period with partial progress should not trigger dormancy");
        LocalDate following = missed.plusDays(2);
        forest.evaluate(following);
        check(forest.health(following) == Habit.Health.DORMANT, "the period after a miss should be dormant");
        check(forest.water(following) && forest.water(following),
                "dormancy should allow the full target to be completed");
        check(forest.health(following.plusDays(1)) == Habit.Health.DORMANT,
                "the previous period stays the same until the current period ends");
        LocalDate recovered = following.plusDays(2);
        forest.evaluate(recovered);
        check(forest.currentMisses() == 1 && forest.health(recovered) != Habit.Health.DORMANT,
                "a successful period should end dormancy while keeping the accumulated miss");
        forest.evaluate(recovered.plusDays(2));
        check(forest.health(recovered.plusDays(2)) == Habit.Health.WITHERED,
                "a fatal miss should show withering");

        Habit desert = new Habit("少吃甜食", 0, 2, 2, Habit.Mode.DESERT);
        LocalDate flood = planted.plusDays(8);
        desert.evaluate(flood);
        check(desert.water(flood) && desert.water(flood), "desert setup should fail this period");
        check(desert.health(flood) == Habit.Health.FLOODED, "current desert failure should show immediately");
        LocalDate next = flood.plusDays(2);
        desert.evaluate(next);
        check(desert.health(next) == Habit.Health.DORMANT, "previous desert failure should trigger dormancy");
        desert.evaluate(next.plusDays(2));
        check(desert.currentMisses() == 1 && desert.health(next.plusDays(2)) == Habit.Health.DRY,
                "a successful desert period should end dormancy");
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

    private static void verifiesSettlementBeforeWatering() {
        LocalDate planted = LocalDate.now();
        Habit forest = new Habit("跨日阅读", 0);
        check(forest.water(planted), "the first cycle should be completed");
        check(!forest.water(planted.plusDays(2)), "watering should settle a fatal earlier miss first");
        check(forest.health(planted.plusDays(2)) == Habit.Health.WITHERED
                        && forest.totalWaterCount() == 1,
                "a fatal missed cycle must leave no new watering record");

        Habit desert = new Habit("跨日沙漠", 0, 1, 1, Habit.Mode.DESERT);
        check(!desert.water(planted.plusDays(30)), "a desert plant should mature before accepting new water");
        check(desert.health(planted.plusDays(30)) == Habit.Health.MATURE && desert.totalWaterCount() == 0,
                "the new action must not change a plant that matured during settlement");
    }

    private static void verifiesUndoRestoresStageMisses() {
        LocalDate planted = LocalDate.now();
        Habit forest = new Habit("跨阶段撤销", 0);
        for (int day = 0; day < 9; day++) {
            if (day != 4) check(forest.water(planted.plusDays(day)), "the setup should complete eight cycles");
        }
        LocalDate ninth = planted.plusDays(9);
        check(forest.currentMisses() == 1, "the old stage should have one miss");
        check(forest.water(ninth) && forest.currentMisses() == 0, "advancing should clear the current stage misses");
        check(forest.undoLatestAction(ninth), "stage advancement should be undoable");
        check(forest.currentTreeWaterCount() == 8 && forest.currentMisses() == 1,
                "undo should recover the original stage and its miss count");
        check(forest.water(ninth) && forest.undoLatestAction(ninth) && forest.currentMisses() == 1,
                "repeating the action and undo should preserve the same prior-stage count");
    }

    private static void verifiesTrackedCycleFootprints() {
        LocalDate planted = LocalDate.now();
        Habit forest = new Habit("追踪阅读", 0);
        check(forest.water(planted) && hasFootprint(forest, planted, CycleFootprint.Result.COMPLETED),
                "completed watering should leave a cycle footprint");
        check(forest.undoLatestAction(planted) && forest.cycleFootprintsOn(planted).isEmpty(),
                "undo should remove the matching cycle footprint");
        check(forest.water(planted), "completion should be recordable again");
        forest.evaluate(planted.plusDays(2));
        check(hasFootprint(forest, planted.plusDays(1), CycleFootprint.Result.INTERRUPTED),
                "a missed forest cycle should be recorded on its last day");

        Habit desert = new Habit("追踪沙漠", 0, 1, 1, Habit.Mode.DESERT);
        LocalDate tomorrow = planted.plusDays(1);
        check(desert.evaluate(tomorrow) && hasFootprint(desert, planted, CycleFootprint.Result.COMPLETED),
                "a no-water desert cycle should leave a footprint");
        check(desert.water(tomorrow) && hasFootprint(desert, tomorrow, CycleFootprint.Result.INTERRUPTED),
                "a failed desert cycle should leave a footprint immediately");
        check(desert.undoLatestAction(tomorrow) && desert.cycleFootprintsOn(tomorrow).isEmpty(),
                "undo should remove the desert failure footprint");
        check(desert.pauseUntil(tomorrow.plusDays(3), tomorrow)
                        && hasFootprint(desert, tomorrow.plusDays(2), CycleFootprint.Result.PAUSED),
                "paused dates should show the pause in the calendar");
        check(desert.resume(tomorrow.plusDays(1))
                        && hasFootprint(desert, tomorrow, CycleFootprint.Result.PAUSED)
                        && desert.cycleFootprintsOn(tomorrow.plusDays(2)).isEmpty(),
                "early resume should keep only the dates actually paused");
    }

    private static boolean hasFootprint(Habit habit, LocalDate date, CycleFootprint.Result result) {
        return habit.cycleFootprintsOn(date).stream().anyMatch(footprint -> footprint.result == result);
    }

    private static void verifiesEarlyPeriodAdvance() {
        LocalDate today = LocalDate.now();
        Habit weekly = new Habit("整理房间", 0, 7, 3);
        check(weekly.water(today) && weekly.water(today) && weekly.water(today),
                "weekly setup should complete the current period");
        check(weekly.canAdvanceCompletedPeriod(today),
                "a completed multi-day period should allow an early advance");
        check(weekly.advanceCompletedPeriod(today), "early advance should succeed");
        check(weekly.periodProgress(today) == 0,
                "same-day actions from the completed period must not leak into the new period");
        check(weekly.isWaitingForPeriodStart(today),
                "an early-advanced period should wait through the rest of today");
        check(weekly.currentPeriodStart(today).equals(today.plusDays(1))
                        && weekly.currentPeriodEnd(today).equals(today.plusDays(7)),
                "the advanced period should start tomorrow with a full schedule window");
        check(weekly.nextPeriodStart(today).equals(today.plusDays(1)),
                "the next period should start tomorrow instead of skipping a period");
        check(!weekly.water(today), "the advanced period must reject progress before tomorrow");
        LocalDate tomorrow = today.plusDays(1);
        check(weekly.water(tomorrow) && weekly.water(tomorrow) && weekly.water(tomorrow),
                "the advanced period should accept progress after it starts");
        check(weekly.canAdvanceCompletedPeriod(tomorrow) && weekly.advanceCompletedPeriod(tomorrow),
                "a later completed period may be advanced without an artificial daily-history limit");

        Habit missedAfterAdvance = new Habit("每周整理", 0, 7, 1);
        check(missedAfterAdvance.water(today), "advance miss setup should complete a period");
        check(missedAfterAdvance.advanceCompletedPeriod(today), "advance miss setup should advance");
        check(missedAfterAdvance.evaluate(today.plusDays(8)),
                "the first intentionally advanced period must be evaluated at its deadline");
        check(!missedAfterAdvance.hasActiveTree(),
                "an unfinished advanced period should obey the current stage miss limit");

        Habit finalDay = new Habit("周期末整理", 0, 7, 1);
        LocalDate lastDay = today.plusDays(6);
        check(finalDay.water(lastDay), "final-day setup should complete its period");
        check(!finalDay.canAdvanceCompletedPeriod(lastDay),
                "an early-advance action is redundant and must be hidden on the final day");

        Habit daily = new Habit("阅读", 0, 1, 1);
        check(daily.water(today), "daily setup should complete its period");
        check(!daily.canAdvanceCompletedPeriod(today) && !daily.advanceCompletedPeriod(today),
                "daily habits must not expose early period advance");
    }

    private static void verifiesDesertModeRules() {
        LocalDate today = LocalDate.now();
        Habit dry = new Habit("不喝奶茶", 2, 3, 1, Habit.Mode.DESERT);
        check(dry.mode == Habit.Mode.DESERT, "desert mode should be stored on the habit");
        check(dry.health(today) == Habit.Health.DRY, "an untouched desert period should stay dry");
        check(!dry.evaluate(today.plusDays(2)), "an open desert period must not grow early");
        check(dry.currentTreeWaterCount() == 0, "desert growth waits for the full period");
        check(dry.evaluate(today.plusDays(3)), "a fully dry period should be evaluated");
        check(dry.currentTreeWaterCount() == 1 && dry.stage() == 1,
                "a fully dry desert period should grow the plant once");
        check(dry.water(today.plusDays(3)), "the next desert period should accept a watering record");
        check(dry.undoLatestAction(today.plusDays(3)), "the next-period watering should be undoable");
        check(dry.currentTreeWaterCount() == 1,
                "undoing a desert watering must not remove growth earned by earlier dry periods");
        check(!dry.canAdvanceCompletedPeriod(today.plusDays(3)),
                "desert periods cannot be advanced before their no-water result is known");

        Habit flooded = new Habit("不熬夜", 0, 2, 1, Habit.Mode.DESERT);
        check(flooded.water(today), "desert watering should record the failed-period event");
        check(!flooded.hasActiveTree(), "a first-stage desert failure should wither immediately");
        check(!flooded.water(today.plusDays(1)), "one watering record is enough for a desert period");
        check(flooded.health(today) == Habit.Health.WITHERED, "immediate fatal failure should show withered state");
        check(flooded.undoLatestAction(today), "an accidental desert watering should be undoable");
        check(flooded.hasActiveTree() && flooded.health(today) == Habit.Health.DRY,
                "undo should revive the plant and restore the dry state");
        check(flooded.water(today), "watering can be recorded again after undo");
        check(!flooded.hasActiveTree(), "repeated fatal failure should again wither immediately");

        Habit sameDayReplant = new Habit("当天禁止连续涝死", 0, 2, 1, Habit.Mode.DESERT);
        check(sameDayReplant.water(today) && !sameDayReplant.hasActiveTree(),
                "the first desert plant should wither from a fatal watering");
        check(sameDayReplant.plantNewTree(1, today),
                "a replacement desert plant may still be planted on the failure day");
        check(sameDayReplant.isWaitingForPeriodStart(today),
                "a same-day replacement must wait until tomorrow to start");
        check(!sameDayReplant.water(today),
                "a same-day replacement must reject watering until tomorrow");
        check(!sameDayReplant.isWaitingForPeriodStart(today.plusDays(1))
                        && sameDayReplant.water(today.plusDays(1)),
                "the replacement should accept its first action on the next day");

        Habit sweets = new Habit("少吃甜食", 1, 1, 3, Habit.Mode.DESERT);
        check(!sweets.recordedWaterOn(today),
                "an untouched desert plant should have no watering record today");
        check(sweets.water(today) && sweets.water(today),
                "a threshold of three should allow the first two desert watering records");
        check(sweets.recordedWaterOn(today),
                "allowed desert watering must still count as a watering record today");
        check(!sweets.wateredOn(today) && sweets.health(today) == Habit.Health.DAMP,
                "watering below the threshold should keep the desert period safe");
        check(sweets.evaluate(today.plusDays(1)) && sweets.currentTreeWaterCount() == 1,
                "a desert period below its watering threshold should grow once");

        Habit exceeded = new Habit("甜食上限", 1, 1, 3, Habit.Mode.DESERT);
        check(exceeded.water(today) && exceeded.water(today) && exceeded.water(today),
                "the configured threshold action should still be recorded");
        check(!exceeded.hasActiveTree() && exceeded.health(today) == Habit.Health.WITHERED,
                "the third watering should immediately wither a first-stage threshold-three plant");
        check(!exceeded.water(today), "watering above the failure threshold should be rejected");

        Habit tolerant = new Habit("成长后的沙漠植物", 1, 7, 1, Habit.Mode.DESERT);
        for (int i = 0; i < 4; i++) check(tolerant.simulateSuccess(today.plusDays(i)), "tolerant-stage setup should grow");
        LocalDate failureDay = today.plusDays(4);
        check(tolerant.water(failureDay), "a later-stage desert failure should be recorded immediately");
        check(tolerant.hasActiveTree() && tolerant.currentMisses() == 1
                        && tolerant.health(failureDay) == Habit.Health.FLOODED,
                "a tolerated immediate failure should not incorrectly kill the plant");
        check(tolerant.canAdvanceCompletedPeriod(failureDay),
                "a tolerated failed multi-day desert period should allow early advance");
        check(tolerant.advanceCompletedPeriod(failureDay) && tolerant.isWaitingForPeriodStart(failureDay),
                "an advanced failed desert period should wait until tomorrow");
        check(tolerant.health(failureDay.plusDays(1)) == Habit.Health.DORMANT,
                "an early start should preserve the previous desert failure for the next period");
        check(!tolerant.water(failureDay),
                "an advanced desert period must reject same-day actions to prevent repeated failures");

        Habit desertLastDay = new Habit("周期末失败", 1, 7, 1, Habit.Mode.DESERT);
        for (int i = 0; i < 4; i++) check(desertLastDay.simulateSuccess(today.plusDays(i)), "last-day setup should grow");
        LocalDate desertFinalDay = today.plusDays(6);
        check(desertLastDay.water(desertFinalDay), "last-day desert failure should be recorded");
        check(desertLastDay.hasActiveTree() && !desertLastDay.canAdvanceCompletedPeriod(desertFinalDay),
                "a failed desert period on its final day must not expose redundant early advance");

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
