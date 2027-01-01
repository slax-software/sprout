const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(userId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId,
    displayName: "Alice",
    age: 29,
    sex: "FEMALE",
    heightCm: 168.0,
    currentWeightKg: 64.5,
    targetWeightKg: 60.0,
    activityLevel: "MODERATE",
    goalType: "LOSE",
    preferredUnit: "METRIC",
    useCustomTargets: false,
    calorieTarget: 1700,
    proteinPct: 30,
    carbsPct: 40,
    fatPct: 30,
    proteinGoalG: 128,
    carbsGoalG: 170,
    fatGoalG: 57,
    onboardingCompleted: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validFood(userId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId,
    dateKey: "2027-01-01",
    mealType: "BREAKFAST",
    name: "Greek Yogurt Bowl",
    servingLabel: "1 bowl (200g)",
    servings: 1.0,
    calories: 280,
    proteinG: 22.0,
    carbsG: 30.0,
    fatG: 8.0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validWeight(userId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId,
    dateKey: "2027-01-01",
    weightKg: 64.5,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validWater(userId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId,
    dateKey: "2027-01-01",
    amountMl: 250,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validExercise(userId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId,
    dateKey: "2027-01-01",
    name: "Brisk Walking",
    category: "CARDIO",
    durationMinutes: 30,
    caloriesBurned: 140,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("foodLogs").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("weightLogs").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("waterLogs").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("exerciseLogs").get());
});

test("UserProfile supports optional dailyWaterGoalMl and enforces bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID);

  // Backward compatible create WITHOUT dailyWaterGoalMl
  await assertSucceeds(ref.set(validProfile(ALICE_UID)));

  // Partial update setting valid dailyWaterGoalMl
  await assertSucceeds(
    ref.update({
      dailyWaterGoalMl: 3000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range water goal
  await assertFails(
    ref.update({
      dailyWaterGoalMl: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ref.update({
      dailyWaterGoalMl: 15000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(ref.update({ isAdmin: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(ref.update({ updatedAt: new Date(Date.now() + 60000) }));
});

test("Cross-user isolation blocks Bob from Alice's water, exercise, food, weight, and profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("foodLogs").doc("f1").set(validFood(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("weightLogs").doc("w1").set(validWeight(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("waterLogs").doc("h1").set(validWater(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("exerciseLogs").doc("e1").set(validExercise(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("waterLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("h1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("exerciseLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("exerciseLogs").doc("e1").update({ caloriesBurned: 999 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("foodLogs").doc("f1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("weightLogs").doc("w1").update({ weightKg: 70.0 }));
});

test("WaterLogEntry create, list, update, delete, and bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const water = aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs");

  await assertSucceeds(water.get());
  await assertSucceeds(water.doc("h_1").set(validWater(ALICE_UID)));
  await assertSucceeds(
    water.doc("h_1").update({
      amountMl: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid volume, spoofed UID, extra id key, bad date
  await assertFails(water.doc("h_zero").set(validWater(ALICE_UID, { amountMl: 0 })));
  await assertFails(water.doc("h_huge").set(validWater(ALICE_UID, { amountMl: 9999 })));
  await assertFails(water.doc("h_spoof").set(validWater(BOB_UID)));
  await assertFails(water.doc("h_id").set(validWater(ALICE_UID, { id: "h_id" })));
  await assertFails(water.doc("h_date").set(validWater(ALICE_UID, { dateKey: "2027/01/01" })));
  await assertFails(water.doc("h_1").update({ createdAt: new Date(Date.now() - 100), updatedAt: new Date(Date.now() - 100) }));

  await assertSucceeds(water.doc("h_1").delete());
});

test("ExerciseLogEntry create, list, update, delete, and bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const workouts = aliceDb.collection("users").doc(ALICE_UID).collection("exerciseLogs");

  await assertSucceeds(workouts.get());
  await assertSucceeds(workouts.doc("e_1").set(validExercise(ALICE_UID)));
  await assertSucceeds(
    workouts.doc("e_1").update({
      name: "Tempo Run",
      category: "CARDIO",
      durationMinutes: 45,
      caloriesBurned: 410,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid category, zero duration, negative calories, empty name, extra id
  await assertFails(workouts.doc("e_cat").set(validExercise(ALICE_UID, { category: "DANCING" })));
  await assertFails(workouts.doc("e_dur").set(validExercise(ALICE_UID, { durationMinutes: 0 })));
  await assertFails(workouts.doc("e_cal").set(validExercise(ALICE_UID, { caloriesBurned: 0 })));
  await assertFails(workouts.doc("e_name").set(validExercise(ALICE_UID, { name: "" })));
  await assertFails(workouts.doc("e_id").set(validExercise(ALICE_UID, { id: "e_id" })));

  await assertSucceeds(workouts.doc("e_1").delete());
});

test("FoodLogEntry and WeightLogEntry update, delete, and strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const foods = aliceDb.collection("users").doc(ALICE_UID).collection("foodLogs");
  const weights = aliceDb.collection("users").doc(ALICE_UID).collection("weightLogs");

  await assertSucceeds(foods.doc("m_1").set(validFood(ALICE_UID)));
  await assertSucceeds(foods.doc("m_1").update({ servings: 2.0, calories: 560, updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(foods.doc("m_1").delete());

  await assertSucceeds(weights.doc("w_1").set(validWeight(ALICE_UID, { note: "Morning" })));
  await assertSucceeds(weights.doc("w_1").update({ weightKg: 64.1, note: "After walk", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(weights.doc("w_1").set(validWeight(ALICE_UID, { note: null })));
  await assertSucceeds(weights.doc("w_1").delete());
});
