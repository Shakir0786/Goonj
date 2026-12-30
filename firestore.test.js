const fs = require("node:fs");
const { test, before, after, beforeEach } = require("node:test");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "goonj-4ea8c";
const DATABASE_ID = "ai-studio-android-goonj-5b9f271c-42d6-4ed0-8a52-d7b33790aec7";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function getDb(authContext) {
  return authContext.firestore(DATABASE_ID);
}

function nowTs() {
  return new Date(Date.now() - 2000);
}

function validUserData(userId) {
  const ts = nowTs();
  return {
    userId,
    displayName: "Meera Sonar",
    userHandle: "@meera.sonar",
    email: "meera@example.com",
    photoUrl: "https://example.com/photo.jpg",
    droppedCount: 0,
    blockedCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPinData(userId, pinId) {
  const ts = nowTs();
  return {
    pinId,
    userId,
    title: "Evening flute jam near park",
    transcriptHint: "Fresh live voice note recorded right at this spot.",
    authorHandle: "@meera.sonar",
    categoryName: "MUSIC",
    latitude: 12.9352,
    longitude: 77.6245,
    durationSec: 18,
    waveformCsv: "0.2,0.5,0.8",
    couponClaimed: false,
    likesCount: 1,
    moderationStatus: "APPROVED",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validReplyData(userId, replyId, pinId) {
  return {
    replyId,
    pinId,
    userId,
    authorHandle: "@meera.sonar",
    noteSummary: "Heard this right across the cafe!",
    durationSec: 9,
    waveformCsv: "0.3,0.6,0.4",
    moderationStatus: "APPROVED",
    createdAt: nowTs(),
  };
}

function validModLogData(userId, logId) {
  return {
    logId,
    userId,
    contentType: "VOICE_PIN",
    category: "PROFANITY",
    severity: "HIGH",
    reasonHi: "ऑडियो में अभद्र भाषा पाई गई इसलिए इसे ब्लॉक कर दिया गया।",
    flaggedExcerpt: "blocked-sample",
    localAudioDeleted: true,
    createdAt: nowTs(),
  };
}

test("unauthenticated user cannot read or write any document", async () => {
  const db = getDb(testEnv.unauthenticatedContext());
  await assertFails(db.doc("users/alice").get());
  await assertFails(db.doc("users/alice").set(validUserData("alice")));
  await assertFails(db.collection("users/alice/voice_pins").get());
});

test("owner can create, read, and update valid profile", async () => {
  const db = getDb(testEnv.authenticatedContext("alice"));
  const userRef = db.doc("users/alice");
  await assertSucceeds(userRef.set(validUserData("alice")));
  await assertSucceeds(userRef.get());
  await assertSucceeds(
    userRef.update({
      displayName: "Meera K",
      droppedCount: 1,
      updatedAt: nowTs(),
    })
  );
  await assertFails(userRef.delete());
  await assertFails(db.collection("users").get());
});

test("cross-user access is denied for profiles and subcollections", async () => {
  const aliceDb = getDb(testEnv.authenticatedContext("alice"));
  const bobDb = getDb(testEnv.authenticatedContext("bob"));
  await assertSucceeds(aliceDb.doc("users/alice").set(validUserData("alice")));
  await assertSucceeds(
    aliceDb.doc("users/alice/voice_pins/pin_1").set(validPinData("alice", "pin_1"))
  );
  await assertFails(bobDb.doc("users/alice").get());
  await assertFails(bobDb.doc("users/alice/voice_pins/pin_1").get());
  await assertFails(bobDb.collection("users/alice/voice_pins").get());
  await assertFails(bobDb.doc("users/alice/voice_pins/pin_1").delete());
});

test("owner can manage voice pins, immutable replies, and moderation logs", async () => {
  const db = getDb(testEnv.authenticatedContext("alice"));
  const pinRef = db.doc("users/alice/voice_pins/pin_100");
  await assertSucceeds(pinRef.set(validPinData("alice", "pin_100")));
  await assertSucceeds(db.collection("users/alice/voice_pins").get());
  await assertSucceeds(
    pinRef.update({
      likesCount: 2,
      couponClaimed: true,
      updatedAt: nowTs(),
    })
  );
  // Cannot mutate immutable userId
  await assertFails(
    pinRef.update({
      userId: "bob",
      updatedAt: nowTs(),
    })
  );

  const replyRef = db.doc("users/alice/voice_replies/rep_1");
  await assertSucceeds(replyRef.set(validReplyData("alice", "rep_1", "pin_100")));
  await assertFails(replyRef.update({ noteSummary: "tampered" }));
  await assertSucceeds(replyRef.delete());

  const logRef = db.doc("users/alice/moderation_logs/log_1");
  await assertSucceeds(logRef.set(validModLogData("alice", "log_1")));
  await assertFails(logRef.update({ severity: "LOW" }));
  await assertSucceeds(db.collection("users/alice/moderation_logs").get());
});

test("invalid payload fields and spoofed userId are rejected", async () => {
  const db = getDb(testEnv.authenticatedContext("alice"));
  const spoofedPin = validPinData("bob", "pin_bad");
  await assertFails(db.doc("users/alice/voice_pins/pin_bad").set(spoofedPin));

  const badCategory = { ...validPinData("alice", "pin_bad2"), categoryName: "UNKNOWN" };
  await assertFails(db.doc("users/alice/voice_pins/pin_bad2").set(badCategory));

  const badDuration = { ...validPinData("alice", "pin_bad3"), durationSec: 120 };
  await assertFails(db.doc("users/alice/voice_pins/pin_bad3").set(badDuration));
});
