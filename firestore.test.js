const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_01";
const BOB_UID = "bob_student_02";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validClass(userId) {
  const ts = pastTime(10000);
  return {
    userId,
    courseCode: "CSC 301",
    courseTitle: "Data Structures & Algorithms",
    instructor: "Dr. Mensah",
    location: "Block B, Room 204",
    dayOfWeek: 1,
    startMinutes: 540,
    endMinutes: 660,
    reminderMinutesBefore: 15,
    reminderEnabled: true,
    colorKey: "TEAL",
    notes: "Bring laptop for lab exercises",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAssignment(userId) {
  const ts = pastTime(10000);
  return {
    userId,
    title: "Database Normalization Report",
    courseCode: "CSC 305",
    description: "Submit 3NF ER diagram and SQL scripts as PDF",
    dueDateMillis: Date.now() + 86400000 * 3,
    priority: "HIGH",
    status: "PENDING",
    reminderMinutesBefore: 1440,
    reminderEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validExam(userId) {
  const ts = pastTime(10000);
  return {
    userId,
    subject: "Operating Systems Midterm",
    courseCode: "CSC 312",
    examDateMillis: Date.now() + 86400000 * 7,
    durationMinutes: 120,
    venue: "Main Examination Hall",
    seatInfo: "Row C · Seat 14",
    examType: "MIDTERM",
    notes: "Covers scheduling, deadlocks, and virtual memory",
    reminderMinutesBefore: 1440,
    reminderEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProfile(userId) {
  const ts = pastTime(10000);
  return {
    userId,
    displayName: "Alice Student",
    email: "alice@university.edu",
    institution: "State University",
    defaultReminderMinutes: 15,
    notificationsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any student collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("classes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("assignments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("exams").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("classes").doc("cls_1").set(validClass(ALICE_UID))
  );
});

test("Profile is strictly private to owner and blocks listing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      institution: "Tech Institute",
      defaultReminderMinutes: 30,
      updatedAt: pastTime(500),
    })
  );

  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ institution: "Hijack", updatedAt: pastTime(500) }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
});

test("Class sessions support Kotlin create, list, partial update, toggle reminder, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("classes").doc("cls_1");

  await assertSucceeds(ref.set(validClass(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("classes").get());
  await assertSucceeds(
    ref.update({
      location: "Lab 3",
      reminderEnabled: false,
      updatedAt: pastTime(500),
    })
  );

  // Reject invalid time range (endMinutes <= startMinutes)
  await assertFails(
    ref.update({
      startMinutes: 700,
      endMinutes: 600,
      updatedAt: pastTime(500),
    })
  );

  // Reject ghost field / @DocumentId id key
  const badRef = aliceDb.collection("users").doc(ALICE_UID).collection("classes").doc("cls_2");
  await assertFails(badRef.set({ ...validClass(ALICE_UID), id: "cls_2" }));
  await assertFails(badRef.set({ ...validClass(ALICE_UID), isAdmin: true }));

  // Reject future timestamp
  await assertFails(badRef.set({ ...validClass(ALICE_UID), updatedAt: new Date(Date.now() + 60000) }));

  // Reject invalid colorKey
  await assertFails(badRef.set({ ...validClass(ALICE_UID), colorKey: "NEON_PINK" }));

  // Cross-user denial
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("classes").doc("cls_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("classes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("classes").doc("cls_1").delete());

  await assertSucceeds(ref.delete());
});

test("Assignments enforce schema bounds, status toggles, and user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("assignments").doc("asg_1");

  await assertSucceeds(ref.set(validAssignment(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("assignments").get());
  await assertSucceeds(
    ref.update({
      status: "COMPLETED",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    ref.update({
      reminderEnabled: false,
      updatedAt: pastTime(400),
    })
  );

  // Reject invalid priority/status
  await assertFails(ref.update({ priority: "URGENT", updatedAt: pastTime(300) }));
  await assertFails(ref.update({ status: "ARCHIVED", updatedAt: pastTime(300) }));

  // Reject cross-user ownership spoofing
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("assignments").doc("asg_2").set(validAssignment(BOB_UID))
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("assignments").doc("asg_1").get());

  await assertSucceeds(ref.delete());
});

test("Exams enforce schema bounds, immutable createdAt, and user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("exams").doc("exm_1");

  await assertSucceeds(ref.set(validExam(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("exams").get());
  await assertSucceeds(
    ref.update({
      venue: "Science Auditorium",
      seatInfo: "Row A · Seat 2",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    ref.update({
      reminderEnabled: false,
      updatedAt: pastTime(400),
    })
  );

  // Reject invalid duration and examType
  await assertFails(ref.update({ durationMinutes: 5, updatedAt: pastTime(300) }));
  await assertFails(ref.update({ examType: "POP_TEST", updatedAt: pastTime(300) }));
  await assertFails(ref.update({ createdAt: pastTime(100), updatedAt: pastTime(100) }));

  // Cross-user isolation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("exams").doc("exm_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("exams").get());

  await assertSucceeds(ref.delete());
});
