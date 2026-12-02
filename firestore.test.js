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

function pastDate(offsetMs = 1000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user: cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/families`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/categories`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/activities`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/events`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/dueAccounts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/dueTransactions`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/notes`).get());

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/families`).doc("fam_1").set({
      userId: ALICE_UID,
      familyId: "1",
      name: "Khan",
      fatherName: "Ali",
      address: "Lahore",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice's records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/families`).doc("fam_1").set({
      userId: ALICE_UID,
      familyId: "1",
      name: "Alice Family",
      fatherName: "Ahmad",
      address: "Street 1",
      createdAtMillis: 1700000000000,
      updatedAtMillis: 1700000000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/families`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/families`).doc("fam_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/families`).doc("fam_1").update({
      name: "Hijacked",
      updatedAt: pastDate(),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/families`).doc("fam_1").delete());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/families`).doc("fam_2").set({
      userId: BOB_UID,
      familyId: "2",
      name: "Sneaky",
      fatherName: "Test",
      address: "City",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner CRUD & partial updates: FamilyProfile, ActivityCategory, ActivityRecord, and EventEntry succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Family create & partial update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/families`).doc("fam_1").set({
      userId: ALICE_UID,
      familyId: "11",
      name: "Tariq Mahmood",
      fatherName: "Mahmood",
      address: "Chak 22",
      createdAtMillis: 1700000000000,
      updatedAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/families`).doc("fam_1").update({
      familyId: "11",
      name: "Tariq Mahmood",
      fatherName: "Mahmood",
      address: "Chak 22 Updated",
      updatedAtMillis: 1700000005000,
      updatedAt: pastDate(),
    })
  );

  // Category create & partial update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("default_1").set({
      userId: ALICE_UID,
      name: "شادی",
      colorHex: "#D81B60",
      iconKey: "celebration",
      createdAtMillis: 1700000000000,
      updatedAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("default_1").update({
      name: "شادی",
      colorHex: "#0F5C4D",
      iconKey: "celebration",
      updatedAtMillis: 1700000005000,
      updatedAt: pastDate(),
    })
  );

  // Activity create (including cashAmount, haarAmount, salamiAmount, neondraAmount) & partial update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/activities`).doc("act_1").set({
      userId: ALICE_UID,
      familyDocId: "fam_1",
      familyId: "11",
      name: "Tariq Mahmood",
      fatherName: "Mahmood",
      address: "Chak 22",
      eventType: "شادی",
      eventDetail: "Son Wedding",
      eventDateMillis: 1700000000000,
      direction: "IN",
      homeItems: "Sweet box",
      cashAmount: 5000,
      haarAmount: 1000,
      salamiAmount: 500,
      neondraAmount: 2000,
      reminderEnabled: true,
      reminderAtMillis: 1700000000000,
      reminderMinutesBefore: 60,
      calendarSynced: false,
      createdAtMillis: 1700000000000,
      updatedAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/activities`).doc("act_1").update({
      eventDetail: "Daughter Wedding",
      updatedAtMillis: 1700000009000,
      updatedAt: pastDate(),
    })
  );

  // EventEntry create & partial update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/events`).doc("evt_1").set({
      userId: ALICE_UID,
      title: "Walima Dinner",
      description: "Evening reception",
      eventDateMillis: 1700000000000,
      category: "شادی",
      location: "City Hall",
      familyDocId: "fam_1",
      familyName: "Tariq Mahmood",
      createdAtMillis: 1700000000000,
      updatedAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/events`).doc("evt_1").update({
      title: "Grand Walima",
      updatedAtMillis: 1700000009000,
      updatedAt: pastDate(),
    })
  );

  // List queries succeed for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/families`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/categories`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/activities`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/events`).get());
});

test("Validation & security bounds: reject ghost fields, @DocumentId id key, negative amounts, future timestamps, and createdAt mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Reject ghost field / unexpected `id` field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/families`).doc("fam_bad").set({
      id: "fam_bad",
      userId: ALICE_UID,
      familyId: "1",
      name: "Test",
      fatherName: "",
      address: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/families`).doc("fam_future").set({
      userId: ALICE_UID,
      familyId: "1",
      name: "Future",
      fatherName: "",
      address: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject negative cashAmount or invalid direction
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/activities`).doc("act_neg").set({
      userId: ALICE_UID,
      familyId: "1",
      name: "Test",
      fatherName: "",
      address: "",
      eventType: "شادی",
      eventDetail: "",
      eventDateMillis: 1700000000000,
      direction: "IN",
      homeItems: "",
      cashAmount: -50,
      haarAmount: 0,
      salamiAmount: 0,
      neondraAmount: 0,
      reminderEnabled: false,
      reminderAtMillis: 0,
      reminderMinutesBefore: 0,
      calendarSynced: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/activities`).doc("act_dir").set({
      userId: ALICE_UID,
      familyId: "1",
      name: "Test",
      fatherName: "",
      address: "",
      eventType: "شادی",
      eventDetail: "",
      eventDateMillis: 1700000000000,
      direction: "INVALID",
      homeItems: "",
      neondraAmount: 0,
      reminderEnabled: false,
      reminderAtMillis: 0,
      reminderMinutesBefore: 0,
      calendarSynced: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation on update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/families`).doc("fam_immut").set({
      userId: ALICE_UID,
      familyId: "99",
      name: "Immut",
      fatherName: "",
      address: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/families`).doc("fam_immut").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(),
    })
  );
});

test("Dues Khata (dueAccounts & dueTransactions): owner CRUD, cross-user isolation, and strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Create & update DueAccount
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dueAccounts`).doc("due_acc_1").set({
      userId: ALICE_UID,
      name: "Usman Store",
      phone: "03001234567",
      note: "Monthly khata",
      createdAtMillis: 1700000000000,
      updatedAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dueAccounts`).doc("due_acc_1").update({
      name: "Usman General Store",
      phone: "+923001234567",
      note: "Updated note",
      updatedAtMillis: 1700000005000,
      updatedAt: pastDate(),
    })
  );

  // Create & update DueTransaction
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dueTransactions`).doc("due_tx_1").set({
      userId: ALICE_UID,
      accountId: "due_acc_1",
      type: "YOU_GAVE",
      amount: 5000,
      note: "Cash udhar",
      dateMillis: 1700000001000,
      createdAtMillis: 1700000001000,
      updatedAtMillis: 1700000001000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dueTransactions`).doc("due_tx_1").update({
      type: "YOU_GOT",
      amount: 2500,
      note: "Partial return",
      updatedAtMillis: 1700000009000,
      updatedAt: pastDate(),
    })
  );

  // List queries succeed for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dueAccounts`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dueTransactions`).get());

  // Cross-user access denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dueAccounts`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dueTransactions`).doc("due_tx_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dueAccounts`).doc("due_acc_1").delete());

  // Validation failures: ghost id field, invalid type, zero/negative amount, future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/dueAccounts`).doc("due_bad").set({
      id: "due_bad",
      userId: ALICE_UID,
      name: "Bad",
      phone: "",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/dueTransactions`).doc("due_tx_bad_type").set({
      userId: ALICE_UID,
      accountId: "due_acc_1",
      type: "LOAN",
      amount: 1000,
      note: "",
      dateMillis: 1700000001000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/dueTransactions`).doc("due_tx_zero").set({
      userId: ALICE_UID,
      accountId: "due_acc_1",
      type: "YOU_GAVE",
      amount: 0,
      note: "",
      dateMillis: 1700000001000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/dueAccounts`).doc("due_future").set({
      userId: ALICE_UID,
      name: "Future",
      phone: "",
      note: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dueTransactions`).doc("due_tx_1").delete());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dueAccounts`).doc("due_acc_1").delete());
});

test("Notes: owner CRUD, cross-user isolation, and strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").set({
      userId: ALICE_UID,
      title: "Wedding Shopping",
      content: "Sweets & gifts list",
      checklistJson: "[{\"id\":\"c1\",\"text\":\"Buy sweets\",\"isChecked\":false}]",
      isChecklistMode: true,
      isPinned: true,
      isArchived: false,
      colorTone: "AMBER",
      category: "SHOPPING",
      createdAtMillis: 1700000000000,
      updatedAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").update({
      title: "Wedding Shopping Done",
      isArchived: true,
      colorTone: "MINT",
      updatedAtMillis: 1700000005000,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/notes`).get());

  // Cross-user isolation
  await assertFails(bobDb.collection(`users/${ALICE_UID}/notes`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").update({
      title: "Tampered",
      updatedAt: pastDate(),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").delete());

  // Validation rejections: ghost id, invalid enum, future timestamp, immutable createdAt
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_bad_id").set({
      id: "note_bad_id",
      userId: ALICE_UID,
      title: "Bad",
      content: "",
      checklistJson: "[]",
      isChecklistMode: false,
      isPinned: false,
      isArchived: false,
      colorTone: "DEFAULT",
      category: "PERSONAL",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_bad_tone").set({
      userId: ALICE_UID,
      title: "Bad Tone",
      content: "",
      checklistJson: "[]",
      isChecklistMode: false,
      isPinned: false,
      isArchived: false,
      colorTone: "NEON",
      category: "PERSONAL",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").delete());
});
