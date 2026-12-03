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
const COLLECTIONS = ["leaderboard", "leaderboard_tajwid"];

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

for (const colName of COLLECTIONS) {
  test(`[${colName}] Unauthenticated user: cannot read, list, or write`, async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(unauthDb.collection(colName).where("visibility", "==", "public").get());
    await assertFails(unauthDb.collection(colName).doc(ALICE_UID).get());
    await assertFails(
      unauthDb.collection(colName).doc(ALICE_UID).set({
        userId: ALICE_UID,
        playerName: "Ahmad",
        bestScore: 100,
        quizzesCleared: 2,
        missionsCompleted: 0,
        visibility: "public",
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
    );
  });

  test(`[${colName}] Authenticated owner: valid create and partial updates succeed`, async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const created = new Date(Date.now() - 10000);

    await assertSucceeds(aliceDb.collection(colName).doc(ALICE_UID).get());

    await assertSucceeds(
      aliceDb.collection(colName).doc(ALICE_UID).set({
        userId: ALICE_UID,
        playerName: "Ahmad",
        bestScore: 0,
        quizzesCleared: 0,
        missionsCompleted: 0,
        visibility: "public",
        createdAt: created,
        updatedAt: created,
      })
    );

    await assertSucceeds(
      aliceDb.collection(colName).doc(ALICE_UID).update({
        playerName: "Ahmad Zaki",
        updatedAt: new Date(Date.now() - 2000),
      })
    );

    await assertSucceeds(
      aliceDb.collection(colName).doc(ALICE_UID).update({
        playerName: "Ahmad Zaki",
        bestScore: 240,
        quizzesCleared: 4,
        missionsCompleted: 1,
        updatedAt: new Date(Date.now() - 1000),
      })
    );
  });

  test(`[${colName}] Authenticated owner: rejects lowering score, immutable mutations, ghost fields, and bad bounds`, async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const created = new Date(Date.now() - 10000);

    await assertSucceeds(
      aliceDb.collection(colName).doc(ALICE_UID).set({
        userId: ALICE_UID,
        playerName: "Ahmad",
        bestScore: 200,
        quizzesCleared: 3,
        missionsCompleted: 1,
        visibility: "public",
        createdAt: created,
        updatedAt: created,
      })
    );

    await assertFails(
      aliceDb.collection(colName).doc(ALICE_UID).update({
        playerName: "Ahmad",
        bestScore: 100,
        quizzesCleared: 3,
        missionsCompleted: 1,
        updatedAt: new Date(Date.now() - 1000),
      })
    );

    await assertFails(
      aliceDb.collection(colName).doc(ALICE_UID).update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
    );

    await assertFails(
      aliceDb.collection(colName).doc(BOB_UID).set({
        id: BOB_UID,
        userId: ALICE_UID,
        playerName: "Ahmad",
        bestScore: 0,
        quizzesCleared: 0,
        missionsCompleted: 0,
        visibility: "public",
        createdAt: created,
        updatedAt: created,
      })
    );

    await assertFails(
      aliceDb.collection(colName).doc(ALICE_UID).update({
        playerName: "A",
        updatedAt: new Date(Date.now() - 500),
      })
    );

    await assertFails(
      aliceDb.collection(colName).doc(ALICE_UID).update({
        playerName: "Ahmad",
        updatedAt: new Date(Date.now() + 60000),
      })
    );
  });

  test(`[${colName}] Shared public leaderboard: all signed-in users can list public scores, but cannot modify others`, async () => {
    await testEnv.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      const ts = new Date(Date.now() - 10000);
      await db.collection(colName).doc(BOB_UID).set({
        userId: BOB_UID,
        playerName: "Fatimah",
        bestScore: 520,
        quizzesCleared: 8,
        missionsCompleted: 2,
        visibility: "public",
        createdAt: ts,
        updatedAt: ts,
      });
    });

    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

    await assertSucceeds(
      aliceDb.collection(colName).where("visibility", "==", "public").get()
    );

    await assertFails(aliceDb.collection(colName).get());

    await assertFails(
      aliceDb.collection(colName).doc(BOB_UID).update({
        playerName: "Hacked",
        updatedAt: new Date(Date.now() - 500),
      })
    );
    await assertFails(aliceDb.collection(colName).doc(BOB_UID).delete());
  });
}

// ============================================================
// Per-Class Leaderboards (/class_leaderboards/{gradeId}/entries/{userId})
// ============================================================
test("[class_leaderboards] Unauthenticated user cannot read, list, or write", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("class_leaderboards").doc("kelas_7").collection("entries")
      .where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("class_leaderboards").doc("kelas_7").collection("entries").doc(ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("class_leaderboards").doc("kelas_7").collection("entries").doc(ALICE_UID).set({
      userId: ALICE_UID,
      gradeNumber: 7,
      faseId: "fase_d",
      playerName: "Budi",
      bestScore: 100,
      pancasilaBestScore: 100,
      uudNkriBestScore: 0,
      kahootBestScore: 0,
      quizzesCleared: 1,
      missionsCompleted: 0,
      examsCompleted: 0,
      visibility: "public",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("[class_leaderboards] Owner can create, update puzzle & Kahoot scores, and isolate between classes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const k7Ref = aliceDb.collection("class_leaderboards").doc("kelas_7").collection("entries").doc(ALICE_UID);
  const k8Ref = aliceDb.collection("class_leaderboards").doc("kelas_8").collection("entries").doc(ALICE_UID);

  await assertSucceeds(k7Ref.set({
    userId: ALICE_UID,
    gradeNumber: 7,
    faseId: "fase_d",
    playerName: "Budi Santoso",
    bestScore: 0,
    pancasilaBestScore: 0,
    uudNkriBestScore: 0,
    kahootBestScore: 0,
    quizzesCleared: 0,
    missionsCompleted: 0,
    examsCompleted: 0,
    visibility: "public",
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(k7Ref.update({
    playerName: "Budi S.",
    updatedAt: new Date(Date.now() - 5000),
  }));

  await assertSucceeds(k7Ref.update({
    playerName: "Budi S.",
    bestScore: 340,
    pancasilaBestScore: 340,
    quizzesCleared: 5,
    missionsCompleted: 2,
    updatedAt: new Date(Date.now() - 3000),
  }));

  await assertSucceeds(k7Ref.update({
    playerName: "Budi S.",
    bestScore: 4850,
    kahootBestScore: 4850,
    examsCompleted: 1,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Class 8 remains empty & isolated
  const k8Snap = await assertSucceeds(k8Ref.get());
  if (k8Snap.exists) {
    throw new Error("Expected kelas_8 entry to stay empty when only kelas_7 was written");
  }

  // Shared public listing for kelas_7 succeeds, unfiltered fails
  await assertSucceeds(
    aliceDb.collection("class_leaderboards").doc("kelas_7").collection("entries")
      .where("visibility", "==", "public").get()
  );
  await assertFails(
    aliceDb.collection("class_leaderboards").doc("kelas_7").collection("entries").get()
  );
});

test("[class_leaderboards] Rejects grade/fase mismatch, invalid gradeId, lowering scores, and cross-user writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  // Mismatched fase for grade 7 (fase_a instead of fase_d)
  await assertFails(
    aliceDb.collection("class_leaderboards").doc("kelas_7").collection("entries").doc(ALICE_UID).set({
      userId: ALICE_UID,
      gradeNumber: 7,
      faseId: "fase_a",
      playerName: "Budi",
      bestScore: 0,
      pancasilaBestScore: 0,
      uudNkriBestScore: 0,
      kahootBestScore: 0,
      quizzesCleared: 0,
      missionsCompleted: 0,
      examsCompleted: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid grade collection ID
  await assertFails(
    aliceDb.collection("class_leaderboards").doc("kelas_13").collection("entries").doc(ALICE_UID).set({
      userId: ALICE_UID,
      gradeNumber: 13,
      faseId: "fase_f",
      playerName: "Budi",
      bestScore: 0,
      pancasilaBestScore: 0,
      uudNkriBestScore: 0,
      kahootBestScore: 0,
      quizzesCleared: 0,
      missionsCompleted: 0,
      examsCompleted: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid create for Alice in kelas_10 (fase_e)
  const k10Ref = aliceDb.collection("class_leaderboards").doc("kelas_10").collection("entries").doc(ALICE_UID);
  await assertSucceeds(k10Ref.set({
    userId: ALICE_UID,
    gradeNumber: 10,
    faseId: "fase_e",
    playerName: "Siti Rahma",
    bestScore: 900,
    pancasilaBestScore: 900,
    uudNkriBestScore: 0,
    kahootBestScore: 0,
    quizzesCleared: 4,
    missionsCompleted: 1,
    examsCompleted: 0,
    visibility: "public",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Rejects score decrease
  await assertFails(k10Ref.update({
    bestScore: 200,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Rejects Bob modifying Alice's entry
  await assertFails(
    bobDb.collection("class_leaderboards").doc("kelas_10").collection("entries").doc(ALICE_UID).update({
      playerName: "Hacker",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// ============================================================
// Live Kahoot Rooms (/kahoot_rooms/{roomPin} and participants)
// ============================================================
test("[kahoot_rooms] Host creates & advances room, participants join & submit scores", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 10000);
  const pin = "482910";

  const roomRefAlice = aliceDb.collection("kahoot_rooms").doc(pin);
  const roomRefBob = bobDb.collection("kahoot_rooms").doc(pin);

  // Unauthenticated blocked
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("kahoot_rooms").doc(pin).get());

  // Host creates room in LOBBY
  await assertSucceeds(roomRefAlice.set({
    pin,
    hostUserId: ALICE_UID,
    hostName: "Bu Guru Ani",
    gradeId: "kelas_7",
    subjectId: "all",
    questionIds: [701, 702, 703, 716, 717],
    secondsPerQuestion: 20,
    status: "LOBBY",
    currentQuestionIndex: 0,
    visibility: "public",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Host can list their own rooms; Bob cannot list Alice's rooms globally
  await assertSucceeds(
    aliceDb.collection("kahoot_rooms").where("hostUserId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("kahoot_rooms").get());

  // Bob can get room by PIN
  await assertSucceeds(roomRefBob.get());

  // Bob joins as participant
  const bobParticipantRef = roomRefBob.collection("participants").doc(BOB_UID);
  await assertSucceeds(bobParticipantRef.set({
    userId: BOB_UID,
    roomPin: pin,
    playerName: "Dimas",
    score: 0,
    correctCount: 0,
    streak: 0,
    lastAnsweredIndex: -1,
    lastAnswerCorrect: false,
    lastPointsEarned: 0,
    joinedAt: ts,
    updatedAt: ts,
  }));

  // Participants query filtered by roomPin succeeds
  await assertSucceeds(
    roomRefBob.collection("participants").where("roomPin", "==", pin).get()
  );

  // Bob CANNOT advance room status (host-only)
  await assertFails(roomRefBob.update({
    status: "QUESTION",
    currentQuestionIndex: 0,
    updatedAt: new Date(Date.now() - 5000),
  }));

  // Host advances room to QUESTION -> REVEAL -> FINISHED
  await assertSucceeds(roomRefAlice.update({
    status: "QUESTION",
    currentQuestionIndex: 0,
    updatedAt: new Date(Date.now() - 5000),
  }));

  // Bob submits score for Q0
  await assertSucceeds(bobParticipantRef.update({
    score: 920,
    correctCount: 1,
    streak: 1,
    lastAnsweredIndex: 0,
    lastAnswerCorrect: true,
    lastPointsEarned: 920,
    updatedAt: new Date(Date.now() - 3000),
  }));

  // Alice cannot tamper with Bob's participant score
  await assertFails(
    roomRefAlice.collection("participants").doc(BOB_UID).update({
      score: 1000,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(roomRefAlice.update({
    status: "FINISHED",
    currentQuestionIndex: 4,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Terminal state lock: once FINISHED, cannot re-open
  await assertFails(roomRefAlice.update({
    status: "QUESTION",
    currentQuestionIndex: 0,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("[class_leaderboards & kahoot_rooms] Supports Bhinneka Tunggal Ika scores on new and legacy docs + live room filter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  // Legacy class entry created without bhinnekaBestScore
  const legacyRef = aliceDb.collection("class_leaderboards").doc("kelas_5").collection("entries").doc(ALICE_UID);
  await assertSucceeds(legacyRef.set({
    userId: ALICE_UID,
    gradeNumber: 5,
    faseId: "fase_c",
    playerName: "Sari",
    bestScore: 200,
    pancasilaBestScore: 200,
    uudNkriBestScore: 0,
    kahootBestScore: 0,
    quizzesCleared: 2,
    missionsCompleted: 0,
    examsCompleted: 0,
    visibility: "public",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Updating legacy doc to add bhinnekaBestScore succeeds & prevents decreasing later
  await assertSucceeds(legacyRef.update({
    bestScore: 450,
    bhinnekaBestScore: 450,
    quizzesCleared: 5,
    updatedAt: new Date(Date.now() - 3000),
  }));
  await assertFails(legacyRef.update({
    bhinnekaBestScore: 100,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // New class entry with bhinnekaBestScore included from start succeeds
  await assertSucceeds(
    bobDb.collection("class_leaderboards").doc("kelas_5").collection("entries").doc(BOB_UID).set({
      userId: BOB_UID,
      gradeNumber: 5,
      faseId: "fase_c",
      playerName: "Raka",
      bestScore: 300,
      pancasilaBestScore: 0,
      uudNkriBestScore: 0,
      bhinnekaBestScore: 300,
      kahootBestScore: 0,
      quizzesCleared: 3,
      missionsCompleted: 1,
      examsCompleted: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Live room with subjectId = bhinneka_tunggal_ika succeeds
  await assertSucceeds(
    aliceDb.collection("kahoot_rooms").doc("771204").set({
      pin: "771204",
      hostUserId: ALICE_UID,
      hostName: "Pak Joe",
      gradeId: "kelas_5",
      subjectId: "bhinneka_tunggal_ika",
      questionIds: [2061, 2062, 2063, 2064, 2065],
      secondsPerQuestion: 20,
      status: "LOBBY",
      currentQuestionIndex: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

