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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  return new Date(Date.now() - 5000);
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedClassAndInvite(classId = "cls_fisika12", code = "FIS12A") {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTimestamp();
  await assertSucceeds(
    aliceDb.collection("classes").doc(classId).set({
      classId,
      localId: 1001,
      code,
      name: "Fisika XII",
      teacher: "Alice",
      color: "indigo",
      creatorUid: ALICE_UID,
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      assignmentIds: [],
      scheduleIds: [],
      noteIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("class_invites").doc(code).set({
      code,
      classId,
      className: "Fisika XII",
      teacher: "Alice",
      color: "indigo",
      creatorUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
}

test("Unauthenticated user cannot read or list classes or invites", async () => {
  await seedClassAndInvite();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("class_invites").doc("FIS12A").get());
  await assertFails(unauthDb.collection("classes").doc("cls_fisika12").get());
  await assertFails(unauthDb.collection("classes").get());
});

test("Authenticated non-member cannot list all invites or read unjoined class directly", async () => {
  await seedClassAndInvite();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("class_invites").get());
  await assertFails(bobDb.collection("classes").doc("cls_fisika12").get());
  await assertFails(bobDb.collection("classes").get());
});

test("Authenticated user can resolve invite code, join class, sync items, edit & delete shared items", async () => {
  await seedClassAndInvite();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTimestamp();

  // Alice creates an assignment, schedule, and note before Bob joins
  await assertSucceeds(
    aliceDb.collection("classes").doc("cls_fisika12").collection("assignments").doc("asg_1").set({
      classId: "cls_fisika12",
      localId: 2001,
      title: "Soal Bab 1",
      description: "Kerjakan nomor 1-5",
      dueDate: "2026-11-20",
      dueTime: "23:59",
      sharedBy: "Alice",
      createdByUid: ALICE_UID,
      priority: "Tinggi",
      label: "Kelas",
      reminderMinutesBefore: 30,
      completedByUids: [],
      memberUids: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("classes").doc("cls_fisika12").collection("schedules").doc("sch_1").set({
      classId: "cls_fisika12",
      localId: 3001,
      title: "Kuliah Fisika",
      dayOrDate: "2026-11-20",
      startTime: "08:00",
      endTime: "10:00",
      room: "Gedung A",
      sharedBy: "Alice",
      createdByUid: ALICE_UID,
      type: "Kelas",
      isOnline: false,
      repeatInterval: 1,
      repeatUnit: "WEEK",
      recurrenceGroupId: "grp_1",
      memberUids: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("classes").doc("cls_fisika12").collection("notes").doc("not_1").set({
      classId: "cls_fisika12",
      localId: 4001,
      title: "Ringkasan Kinematika",
      body: "Rumus GLBB",
      label: "Kelas",
      color: "sky",
      pinned: false,
      links: [],
      sharedBy: "Alice",
      createdByUid: ALICE_UID,
      createdAtDate: "2026-11-13",
      updatedAtDate: "2026-11-13",
      memberUids: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("classes").doc("cls_fisika12").update({
      assignmentIds: ["asg_1"],
      scheduleIds: ["sch_1"],
      noteIds: ["not_1"],
      updatedAt: pastTimestamp(),
    })
  );

  // Bob looks up exact invite code
  const inviteSnap = await assertSucceeds(bobDb.collection("class_invites").doc("FIS12A").get());
  if (inviteSnap.data().classId !== "cls_fisika12") {
    throw new Error("Invite resolution mismatch");
  }

  // Bob joins the class (adding only himself)
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      updatedAt: pastTimestamp(),
    })
  );

  // Bob can now query his classes and read the joined class
  await assertSucceeds(bobDb.collection("classes").where("memberUids", "array-contains", BOB_UID).get());

  // Bob syncs his uid onto existing sub-items and queries them
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").collection("assignments").doc("asg_1").update({
      memberUids: [ALICE_UID, BOB_UID],
    })
  );
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").collection("schedules").doc("sch_1").update({
      memberUids: [ALICE_UID, BOB_UID],
    })
  );
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").collection("notes").doc("not_1").update({
      memberUids: [ALICE_UID, BOB_UID],
    })
  );
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").collection("assignments")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Bob can edit shared assignment and toggle completion for himself
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").collection("assignments").doc("asg_1").update({
      title: "Soal Bab 1 (Revisi)",
      completedByUids: [BOB_UID],
      updatedAt: pastTimestamp(),
    })
  );

  // Charlie (non-member) cannot list unscoped assignments, query Alice's assignments, or read asg_1
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertFails(
    charlieDb.collection("classes").doc("cls_fisika12").collection("assignments").get()
  );
  await assertFails(
    charlieDb.collection("classes").doc("cls_fisika12").collection("assignments")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("classes").doc("cls_fisika12").collection("assignments").doc("asg_1").get()
  );
  const charlieSnap = await assertSucceeds(
    charlieDb.collection("classes").doc("cls_fisika12").collection("assignments")
      .where("memberUids", "array-contains", CHARLIE_UID)
      .get()
  );
  if (!charlieSnap.empty) {
    throw new Error("Non-member should not receive any assignment documents");
  }
});

test("Shadow update with ghost field on class fails", async () => {
  await seedClassAndInvite();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("classes").doc("cls_fisika12").update({
      name: "Fisika XII",
      isVerified: true,
      updatedAt: pastTimestamp(),
    })
  );
});

test("Member can leave class by removing only their own uid", async () => {
  await seedClassAndInvite();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      updatedAt: pastTimestamp(),
    })
  );
  // Bob cannot kick Alice when leaving
  await assertFails(
    bobDb.collection("classes").doc("cls_fisika12").update({
      memberUids: [BOB_UID],
      updatedAt: pastTimestamp(),
    })
  );
  // Bob cleanly leaves
  await assertSucceeds(
    bobDb.collection("classes").doc("cls_fisika12").update({
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      updatedAt: pastTimestamp(),
    })
  );
});
