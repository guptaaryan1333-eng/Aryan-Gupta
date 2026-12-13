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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("days").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("mistakes").doc("m1").set({
      subject: "Economics",
      text: "Unauthorized trap",
      mastered: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("StudyProfile: owner create, partial update, shadow field & cross-user rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      activeDay: 5,
      themeMode: "light",
      seeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of activeDay & themeMode succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeDay: 6,
      themeMode: "dark",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeDay: 7,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      activeDay: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("StudyDay & StudyNoteDoc: create, update, list, and immutable guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("days").doc("day_05").set({
      dayNumber: 5,
      phase: 1,
      slot1Topic: "Economics: National Income & Aggregates",
      slot2Topic: "Eng Ch 5 & Hin Ch 5",
      slot1Done: true,
      slot2Done: true,
      slot3Done: true,
      slot4Done: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("days").doc("day_05").update({
      slot4Done: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List own days succeeds; Bob cannot list Alice's days
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("days").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("days").get()
  );

  // Notes create and update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("day_05_slot_1").set({
      dayNumber: 5,
      slotNumber: 1,
      title: "Day 05 — Slot 1",
      subtitle: "National Income",
      sections: [{ heading: "1. Rules", summary: "Summary text", traps: "• Trap 1" }],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("day_05_slot_1").update({
      title: "Day 05 — Slot 1 Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("OMR batches, summaries, Slot 4 drills, Mistake Bank, and Coach chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // OMR Summary
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("omrSummaries").doc("day_05").set({
      dayNumber: 5,
      totalScore: 85,
      coreScore: 35,
      englishScore: 36,
      hindiScore: 14,
      createdAt: created,
      updatedAt: created,
    })
  );

  // OMR Batch
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("omrBatches").doc("day_05_batch_01").set({
      dayNumber: 5,
      batchNumber: 1,
      questions: [{ subject: "Economics", question: "Domestic Income is?", optionA: "NDP_FC", optionB: "GDP_MP", optionC: "GNP_MP", optionD: "NNP_MP", correct: "A", explanation: "NDP_FC", trapNote: "Domestic Income = NDP_FC" }],
      userAnswers: [""],
      graded: false,
      score: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("omrBatches").doc("day_05_batch_01").update({
      userAnswers: ["A"],
      graded: true,
      score: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Slot 4 Drill
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("slot4Drills").doc("day_05").set({
      dayNumber: 5,
      questions: [{ qno: "Q1 (2 Marks)", text: "Distinguish NDP_FC and NNP_FC" }],
      evaluation: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("slot4Drills").doc("day_05").update({
      evaluation: "**Total Marks:** 18/19",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mistake Trap (valid & invalid subject)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mistakes").doc("m1").set({
      subject: "Economics",
      text: "Domestic Income is always NDP_FC",
      mastered: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mistakes").doc("m_bad").set({
      subject: "Physics",
      text: "Invalid subject",
      mastered: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Coach message create succeeds, update denied, delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coachMessages").doc("msg_1").set({
      role: "user",
      text: "Explain NFIA sign trap",
      orderIndex: 1,
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("coachMessages").doc("msg_1").update({
      text: "Edited",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coachMessages").doc("msg_1").delete()
  );

  // Cross-user isolation check on subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("mistakes").doc("m1").get()
  );
});
