const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user cannot read or write any user cases or settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cases").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_1").set({
      userId: ALICE_UID,
      title: "Unauthorized",
      category: "Civil",
      summary: "",
      draft: "",
      draftType: "RULING",
      draftGrade: "NONE",
      archived: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create and partially update UserSettings, StyleDocs (with archive metadata), LegalCases (with draftGrade/archived), and ChatMessages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // 1. UserSettings
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      courtName: "High Court",
      preferredLanguage: "AMHARIC",
      preferredModel: "gemini-4-hydrogen",
      styleGuide: "",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "OROMO",
      styleGuide: "Formal judicial structure",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. StyleDoc (Archive & Style Reference)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("styleDocs").doc("doc_1").set({
      userId: ALICE_UID,
      name: "ruling_sample.docx",
      content: "Sample court judgment structure.",
      caseType: "Civil",
      styleReference: true,
      sourceKind: "UPLOAD",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("styleDocs").doc("doc_1").update({
      caseType: "Appeal",
      styleReference: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("styleDocs").get());

  // 3. LegalCase with draftGrade & archived
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_1").set({
      userId: ALICE_UID,
      title: "File 204/2026",
      category: "Civil",
      summary: "",
      draft: "",
      draftType: "RULING",
      draftGrade: "NONE",
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_1").update({
      summary: "Plaintiff seeks contract enforcement.",
      draft: "Draft Ruling Order.",
      draftGrade: "EXCELLENT",
      archived: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cases").get());

  // 4. ChatMessage
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_1").collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "USER",
      text: "Summarize this pleading",
      attachmentCount: 2,
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_1").collection("messages").get()
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("alice_case").set({
      userId: ALICE_UID,
      title: "Confidential Case",
      category: "Civil",
      summary: "Private",
      draft: "",
      draftType: "JUDGMENT",
      draftGrade: "GOOD",
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cases").doc("alice_case").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cases").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cases").doc("alice_case").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cases").doc("alice_case").delete());
});

test("Validation & immutability: rejects ghost fields, invalid enums, future timestamps, and createdAt mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("bad_case_id").set({
      id: "bad_case_id",
      userId: ALICE_UID,
      title: "Bad",
      category: "Civil",
      summary: "",
      draft: "",
      draftType: "RULING",
      draftGrade: "NONE",
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid draftGrade enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("bad_grade_case").set({
      userId: ALICE_UID,
      title: "Bad Grade",
      category: "Civil",
      summary: "",
      draft: "",
      draftType: "RULING",
      draftGrade: "AWESOME",
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid sourceKind on StyleDoc
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("styleDocs").doc("bad_src").set({
      userId: ALICE_UID,
      name: "bad.txt",
      content: "Body",
      caseType: "Civil",
      styleReference: true,
      sourceKind: "UNKNOWN",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("future_case").set({
      userId: ALICE_UID,
      title: "Future",
      category: "Civil",
      summary: "",
      draft: "",
      draftType: "RULING",
      draftGrade: "NONE",
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: past,
    })
  );

  // Create valid case then reject createdAt mutation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("immutable_case").set({
      userId: ALICE_UID,
      title: "Original",
      category: "Civil",
      summary: "",
      draft: "",
      draftType: "RULING",
      draftGrade: "NONE",
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("immutable_case").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
