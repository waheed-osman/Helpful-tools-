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

test("Unauthenticated user: denied all reads and writes across tasks, notes, and scans", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scans").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Unauth task",
      details: "",
      priority: "MEDIUM",
      category: "PERSONAL",
      completed: false,
      dueLabel: "",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner: valid Kotlin-mirrored task CRUD and rejection of shadow/invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1");

  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "مراجعة التقرير اليومي",
      details: "إرسال النسخة النهائية",
      priority: "HIGH",
      category: "WORK",
      completed: false,
      dueLabel: "اليوم",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin observeTasks()
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  // Partial toggle completion update
  await assertSucceeds(
    taskRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full editable fields update preserving createdAt
  await assertSucceeds(
    taskRef.update({
      title: "مراجعة التقرير المحدث",
      details: "تم الإرسال",
      priority: "MEDIUM",
      category: "WORK",
      completed: true,
      dueLabel: "تم",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    taskRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject @DocumentId "id" ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_2").set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Invalid ID field",
      details: "",
      priority: "LOW",
      category: "PERSONAL",
      completed: false,
      dueLabel: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_future").set({
      userId: ALICE_UID,
      title: "Future timestamp",
      details: "",
      priority: "LOW",
      category: "PERSONAL",
      completed: false,
      dueLabel: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid priority enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad_enum").set({
      userId: ALICE_UID,
      title: "Bad priority",
      details: "",
      priority: "URGENT",
      category: "PERSONAL",
      completed: false,
      dueLabel: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(taskRef.delete());
});

test("Authenticated owner: valid note and scan payloads succeed; shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const noteRef = aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1");

  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "أفكار المشروع",
      content: "تطوير واجهة سهلة الاستخدام باللغة العربية",
      colorTag: "TEAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    noteRef.update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    noteRef.update({
      isAdmin: true,
      pinned: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const scanRef = aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1");
  await assertSucceeds(
    scanRef.set({
      userId: ALICE_UID,
      rawValue: "https://example.com",
      formatLabel: "QR_CODE",
      kind: "URL",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scans").get());
  await assertSucceeds(scanRef.delete());
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_t1").set({
      userId: BOB_UID,
      title: "Bob Private Task",
      details: "",
      priority: "MEDIUM",
      category: "PERSONAL",
      completed: false,
      dueLabel: "",
      createdAt: created,
      updatedAt: created,
    });
    await adminDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_n1").set({
      userId: BOB_UID,
      title: "Bob Private Note",
      content: "Secret",
      colorTag: "SAND",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_t1").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_t1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_n1").delete());
});
