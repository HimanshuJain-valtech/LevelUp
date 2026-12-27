package com.levelup2027.data

/** Every table that makes up [PlanData]. */
val PlanTableNames = arrayOf(
    "day_template",
    "template_block",
    "weekday_assignment",
    "day_choice",
    "block_override",
    "habit",
    "streak_policy",
    "event",
    "run_session",
    "training_block",
    "exercise",
    "routine",
    "routine_item",
    "routine_day",
    "roadmap_item",
    "challenge",
    "reward",
    "vision_item",
    "chore",
    "meal",
    "meal_plan",
    "project",
    "reminder",
)

/** The version 1 tables. Call inside a transaction. */
suspend fun PlanDao.readCorePlan(): PlanData = PlanData(
    templates = allTemplates(),
    blocks = allBlocks(),
    assignments = allAssignments(),
    choices = allChoices(),
    overrides = allOverrides(),
    habits = allHabits(),
    policies = allPolicies(),
)

/** Replaces the version 1 tables only. Call inside a transaction. */
suspend fun PlanDao.replaceCorePlan(plan: PlanData) {
    clearTemplates()
    clearBlocks()
    clearAssignments()
    clearChoices()
    clearOverrides()
    clearHabits()
    clearPolicies()
    putTemplates(plan.templates)
    putBlocks(plan.blocks)
    putAssignments(plan.assignments)
    putChoices(plan.choices)
    putOverrides(plan.overrides)
    putHabits(plan.habits)
    putPolicies(plan.policies)
}

/** Call inside a transaction. */
suspend fun LevelUpDatabase.readPlan(): PlanData = planDao().readCorePlan().copy(
    events = trainDao().allEvents(),
    sessions = trainDao().allSessions(),
    trainingBlocks = trainDao().allTrainingBlocks(),
    exercises = trainDao().allExercises(),
    routines = trainDao().allRoutines(),
    routineItems = trainDao().allRoutineItems(),
    routineDays = trainDao().allRoutineDays(),
    roadmap = lifeDao().allRoadmap(),
    challenges = lifeDao().allChallenges(),
    rewards = lifeDao().allRewards(),
    visionItems = lifeDao().allVisionItems(),
    chores = lifeDao().allChores(),
    meals = lifeDao().allMeals(),
    mealPlan = lifeDao().allMealPlan(),
    projects = lifeDao().allProjects(),
    reminders = lifeDao().allReminders(),
)

/** Call inside a transaction. */
suspend fun LevelUpDatabase.replacePlan(plan: PlanData) {
    planDao().replaceCorePlan(plan)
    trainDao().clearEvents()
    trainDao().clearSessions()
    trainDao().clearTrainingBlocks()
    trainDao().clearExercises()
    trainDao().clearRoutines()
    trainDao().clearRoutineItems()
    trainDao().clearRoutineDays()
    lifeDao().clearRoadmap()
    lifeDao().clearChallenges()
    lifeDao().clearRewards()
    lifeDao().clearVisionItems()
    lifeDao().clearChores()
    lifeDao().clearMeals()
    lifeDao().clearMealPlan()
    lifeDao().clearProjects()
    lifeDao().clearReminders()
    trainDao().putEvents(plan.events)
    trainDao().putSessions(plan.sessions)
    trainDao().putTrainingBlocks(plan.trainingBlocks)
    trainDao().putExercises(plan.exercises)
    trainDao().putRoutines(plan.routines)
    trainDao().putRoutineItems(plan.routineItems)
    trainDao().putRoutineDays(plan.routineDays)
    lifeDao().putRoadmap(plan.roadmap)
    lifeDao().putChallenges(plan.challenges)
    lifeDao().putRewards(plan.rewards)
    lifeDao().putVisionItems(plan.visionItems)
    lifeDao().putChores(plan.chores)
    lifeDao().putMeals(plan.meals)
    lifeDao().putMealPlan(plan.mealPlan)
    lifeDao().putProjects(plan.projects)
    lifeDao().putReminders(plan.reminders)
}

/** Inserts the version 2 plan rows that are not there yet. Call inside a transaction. */
suspend fun LevelUpDatabase.addNewPlanRows(plan: PlanData) {
    trainDao().addEvents(plan.events)
    trainDao().addSessions(plan.sessions)
    trainDao().addTrainingBlocks(plan.trainingBlocks)
    trainDao().addExercises(plan.exercises)
    trainDao().addRoutines(plan.routines)
    trainDao().addRoutineItems(plan.routineItems)
    trainDao().addRoutineDays(plan.routineDays)
    lifeDao().addRoadmap(plan.roadmap)
    lifeDao().addChallenges(plan.challenges)
    lifeDao().addRewards(plan.rewards)
    lifeDao().addVisionItems(plan.visionItems)
    lifeDao().addChores(plan.chores)
    lifeDao().addMeals(plan.meals)
    lifeDao().addMealPlan(plan.mealPlan)
    lifeDao().addProjects(plan.projects)
    lifeDao().addReminders(plan.reminders)
}
