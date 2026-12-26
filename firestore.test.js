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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleProfile(uid, ts) {
  return {
    userId: uid,
    nickname: "كريم صلاح",
    phone: "01012345678",
    email: "karim@example.com",
    position: "MID",
    jerseyNumber: 10,
    matchesPlayed: 24,
    goals: 18,
    mvpAwards: 5,
    attendanceRate: 92,
    reminderTwoHours: true,
    newMatchAlert: true,
    waitlistPromoAlert: true,
    onboardingDone: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleMatch(ts) {
  return {
    title: "ماتش السبت الثابت",
    pitchName: "ملعب أرينا المعادي",
    locationUrl: "https://maps.app.goo.gl/z5MURnmua8P5gyU68",
    dayLabel: "كل سبت",
    timeLabel: "2:00 ص – 4:00 ص",
    kickoffEpochMs: Date.now() + 86400000,
    pricePerPlayer: 120,
    capacity: 14,
    recurring: true,
    status: "OPEN",
    confirmedPlayers: [{ name: "كريم صلاح", position: "MID", jerseyNumber: 10, tag: "كابتن" }],
    waitlistPlayers: [],
    blueTeamNames: ["كريم صلاح"],
    goldTeamNames: [],
    autoBalanced: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("messages").get());
});

test("Owner can create, read, and partially update profile; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ nickname: "Hacker", updatedAt: new Date(Date.now() - 500) }));

  // Partial update preserves immutable fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "أبو كرم",
      jerseyNumber: 7,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "توقيت مزيف",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Match CRUD, list query, extra id rejection, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_sat").set(sampleMatch(created))
  );

  // List matches succeeds on empty or populated user subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );

  // Partial booking update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_sat").update({
      status: "FULL",
      autoBalanced: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject redundant @DocumentId `id` field inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_bad").set({
      id: "match_bad",
      ...sampleMatch(created),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_sat").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Past matches, hangout messages, and polls follow schema & ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pastMatches").doc("pm_1").set({
      dateLabel: "السبت ١٩ ديسمبر",
      blueScore: 6,
      goldScore: 4,
      topScorer: "عمر حسن",
      topScorerGoals: 3,
      mvpName: "كريم صلاح",
      mvpCandidates: ["كريم صلاح", "عمر حسن"],
      mvpVotes: { "كريم صلاح": 5, "عمر حسن": 3 },
      userVotedMvp: "كريم صلاح",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      senderName: "أحمد المنظم",
      senderTag: "المنظم",
      text: "يا شباب الحضور الساعة ١:٤٥ عشان نبدأ في ميعادنا!",
      timeLabel: "9:15 م",
      pinned: true,
      fromMe: false,
      reactions: { "🔥": 4, "⚽": 3 },
      sortOrder: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("polls").doc("poll_1").set({
      question: "أطقم الماتش الجاي؟",
      options: ["أزرق × ذهبي", "أبيض × أسود"],
      votes: { "0": 8, "1": 3 },
      selectedOptionIndex: 0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user blocked on all subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pastMatches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("polls").get());
});
