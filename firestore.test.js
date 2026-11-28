const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const RICCARDO_UID = "riccardo_uid_01";
const OTHER_UID = "other_user_uid_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function makeValidProfile(uid, ts) {
  return {
    userId: uid,
    explorerName: "Riccardo",
    xp: 120,
    level: 2,
    streakDays: 3,
    totalStudyMinutes: 45,
    unlockedBadges: ["first_world"],
    checkUpIntervalMinutes: 10,
    highQuality3d: true,
    voiceEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeValidWorld(uid, ts) {
  return {
    userId: uid,
    title: "L'Antica Roma",
    subject: "Storia",
    worldArchetype: "ANCIENT_HISTORY",
    primaryHex: "#D97706",
    accentHex: "#38BDF8",
    summary: "Viaggio tra Colosseo, Foro Romano e acquedotti.",
    sourceType: "UPLOADED",
    sourcePageCount: 3,
    sections: [{ id: "sec_1", title: "La Fondazione" }],
    conceptNodes: [{ id: "node_root", label: "Antica Roma" }],
    conceptEdges: [{ fromId: "node_root", toId: "node_1", label: "include" }],
    exercises: [{ id: "ex_1", prompt: "Spiega cos'era il Foro." }],
    flashcards: [{ id: "fc_1", front: "753 a.C.", back: "Fondazione di Roma" }],
    exploredZones: ["BIBLIOTECA"],
    studiedSectionIds: ["sec_1"],
    masteryPercent: 40,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeValidAttempt(uid, ts) {
  return {
    userId: uid,
    worldId: "world_roma",
    worldTitle: "L'Antica Roma",
    activityType: "EXERCISE",
    questionText: "A cosa servivano gli acquedotti romani?",
    studentAnswer: "Portavano l'acqua fresca dalle montagne fino alle città.",
    outcome: "CORRECT",
    gradeTen: 9,
    comprehensionScore: 5,
    correctnessScore: 5,
    completenessScore: 4,
    precisionScore: 4,
    expressionScore: 5,
    feedback: "Ottimo lavoro Riccardo!",
    modelAnswer: "Gli acquedotti portavano l'acqua potabile dalle sorgenti alle città romane.",
    xpEarned: 35,
    createdAt: ts,
  };
}

function makeValidReview(uid, ts) {
  return {
    userId: uid,
    worldId: "world_roma",
    worldTitle: "L'Antica Roma",
    topicTitle: "La Repubblica Romana",
    recommendedActivity: "FLASHCARD",
    intervalLabel: "Domani",
    dueDateEpochMs: Date.now() + 86400000,
    difficultyWeight: 4,
    completed: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(RICCARDO_UID).get());
  await assertFails(unauthDb.collection("users").doc(RICCARDO_UID).set(makeValidProfile(RICCARDO_UID, past)));
  await assertFails(unauthDb.collection("users").doc(RICCARDO_UID).collection("worlds").get());
  await assertFails(unauthDb.collection("users").doc(RICCARDO_UID).collection("attempts").get());
  await assertFails(unauthDb.collection("users").doc(RICCARDO_UID).collection("reviews").get());
});

test("Owner can create, read, and partially update UserProfile; shadow & future-timestamp writes fail", async () => {
  const db = testEnv.authenticatedContext(RICCARDO_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const profileRef = db.collection("users").doc(RICCARDO_UID);

  await assertSucceeds(profileRef.set(makeValidProfile(RICCARDO_UID, past)));
  await assertSucceeds(profileRef.get());

  // Valid partial progress update
  await assertSucceeds(profileRef.update({
    xp: 200,
    level: 3,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Valid parent settings update
  await assertSucceeds(profileRef.update({
    checkUpIntervalMinutes: 15,
    highQuality3d: false,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject ghost field ("shadow update")
  await assertFails(profileRef.update({
    isAdmin: true,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject immutable createdAt modification
  await assertFails(profileRef.update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject future timestamp
  await assertFails(profileRef.update({
    xp: 250,
    updatedAt: new Date(Date.now() + 60000),
  }));
});

test("Owner can create, list, update, and delete StudyWorlds; extra id field & cross-user access fail", async () => {
  const db = testEnv.authenticatedContext(RICCARDO_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const worldsCol = db.collection("users").doc(RICCARDO_UID).collection("worlds");

  await assertSucceeds(worldsCol.doc("world_roma").set(makeValidWorld(RICCARDO_UID, past)));
  await assertSucceeds(worldsCol.get());

  // Valid progress update
  await assertSucceeds(worldsCol.doc("world_roma").update({
    exploredZones: ["BIBLIOTECA", "MAPPA"],
    masteryPercent: 65,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject document with forbidden @DocumentId "id" key in body
  await assertFails(worldsCol.doc("world_bad").set({
    ...makeValidWorld(RICCARDO_UID, past),
    id: "world_bad",
  }));

  // Reject cross-user read, list, update, delete
  const otherWorldsCol = otherDb.collection("users").doc(RICCARDO_UID).collection("worlds");
  await assertFails(otherWorldsCol.get());
  await assertFails(otherWorldsCol.doc("world_roma").get());
  await assertFails(otherWorldsCol.doc("world_roma").update({ masteryPercent: 99, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(otherWorldsCol.doc("world_roma").delete());

  // Owner delete succeeds
  await assertSucceeds(worldsCol.doc("world_roma").delete());
});

test("Owner can create, list, and delete ActivityAttempts (immutable after create) and manage ReviewSchedule", async () => {
  const db = testEnv.authenticatedContext(RICCARDO_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const past = new Date(Date.now() - 5000);

  const attemptsCol = db.collection("users").doc(RICCARDO_UID).collection("attempts");
  await assertSucceeds(attemptsCol.doc("att_1").set(makeValidAttempt(RICCARDO_UID, past)));
  await assertSucceeds(attemptsCol.get());

  // Attempts are immutable after creation
  await assertFails(attemptsCol.doc("att_1").update({ gradeTen: 10 }));
  await assertFails(otherDb.collection("users").doc(RICCARDO_UID).collection("attempts").get());
  await assertSucceeds(attemptsCol.doc("att_1").delete());

  // Reviews create, list, update, delete
  const reviewsCol = db.collection("users").doc(RICCARDO_UID).collection("reviews");
  await assertSucceeds(reviewsCol.doc("rev_1").set(makeValidReview(RICCARDO_UID, past)));
  await assertSucceeds(reviewsCol.get());
  await assertSucceeds(reviewsCol.doc("rev_1").update({
    completed: true,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(otherDb.collection("users").doc(RICCARDO_UID).collection("reviews").doc("rev_1").get());
  await assertSucceeds(reviewsCol.doc("rev_1").delete());
});
