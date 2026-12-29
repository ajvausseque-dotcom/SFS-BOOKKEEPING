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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write SFS collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("clients").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("invoices").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("clients").doc("C1").set({
      userId: ALICE_UID,
      company: "SYNERGY",
      contact: "MR SIDAT",
      email: "ya-eesh@blackmediainc.co.za",
      fee: 10395,
      address: "",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid client, invoice, note, checklist & dropFile payloads succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      cloudEmail: "sajida@sfsbookkeepers.co.za",
      activeWindowName: "MARCH 2026 - FEB 2027",
      seeded: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("clients").doc("C1").set({
      userId: ALICE_UID,
      company: "SYNERGY",
      contact: "MR YA-EESH SIDAT",
      email: "ya-eesh@blackmediainc.co.za",
      fee: 10395.0,
      address: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("INV_330").set({
      userId: ALICE_UID,
      windowId: "WIN_2026",
      ref: 330,
      monthGroup: "DECEMBER 2026 (BIG VAT)",
      contact: "MR SIDAT",
      email: "ya-eesh@blackmediainc.co.za",
      address: "",
      company: "SYNERGY",
      detail: "Monthly bookkeeping fee",
      amount: 10395.0,
      paid: 0.0,
      status: "PENDING",
      docsDone: true,
      comments: "",
      paymentDate: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("INV_330").update({
      paid: 10395.0,
      status: "PAID",
      paymentDate: "2026-12-28",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyNotes").doc("N1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-28",
      text: "Review overdue debtors",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("checklistItems").doc("CK1").set({
      userId: ALICE_UID,
      text: "Verify December 2026 invoices sent on 18 Dec",
      done: true,
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dropFiles").doc("DF1").set({
      userId: ALICE_UID,
      clientId: "C1",
      subfolder: "Bank statements",
      fileName: "Dec2026.pdf",
      dateStr: "2026-12-28",
      sizeBytes: 20480,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("clients").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("invoices").get());
});

test("Security bounds: rejects cross-user access, ghost fields, future timestamps, and non-removable admin deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("practiceAdmins").doc("ADM1").set({
      userId: ALICE_UID,
      name: "Mrs Sajida F Smith",
      username: "Sajida1",
      pin: "1003",
      role: "Main Administrator",
      removable: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-removable admin cannot be deleted
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("practiceAdmins").doc("ADM1").delete()
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("practiceAdmins").get()
  );

  // Ghost @DocumentId `id` field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("clients").doc("C2").set({
      id: "C2",
      userId: ALICE_UID,
      company: "REBEL FIRE",
      contact: "CODY BLANC",
      email: "sales@rebelfire.co.za",
      fee: 2750,
      address: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyNotes").doc("N2").set({
      userId: ALICE_UID,
      dateKey: "2026-12-28",
      text: "Tampered timestamp",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );
});
