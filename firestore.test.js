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

function buildSettingsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    currencySymbol: "$",
    themeMode: "SYSTEM",
    categories: ["A", "B", "C", "N", "Z"],
    markets: ["DSE", "NYSE", "NASDAQ"],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildBuyRecordPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    type: "BUY",
    amount: 2500.0,
    fee: 12.5,
    marketType: "NYSE",
    shareCategory: "A",
    symbol: "AAPL",
    quantity: 10.0,
    pricePerShare: 250.0,
    note: "Core holding",
    tradeTimestampMillis: Date.now() - 5000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildDepositRecordPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    type: "DEPOSIT",
    amount: 5000.0,
    fee: 0.0,
    marketType: "",
    shareCategory: "",
    symbol: "",
    quantity: 0.0,
    pricePerShare: 0.0,
    note: "Initial funding",
    tradeTimestampMillis: Date.now() - 10000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildQuotePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    symbol: "AAPL",
    marketType: "NYSE",
    currentPrice: 265.0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildSettingsPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("records").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("records").doc("rec_1").set(buildDepositRecordPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quotes").get());
});

test("Cross-user isolation blocks Bob from Alice settings, records, and quotes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(buildSettingsPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("records").doc("rec_1").set(buildDepositRecordPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("NYSE__AAPL").set(buildQuotePayload(ALICE_UID))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ currencySymbol: "€", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("records").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("records").doc("rec_1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quotes").get());
});

test("Owner settings create, partial update, and invalid/ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const settingsRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(settingsRef.set(buildSettingsPayload(ALICE_UID)));
  await assertSucceeds(settingsRef.get());

  // Valid partial update adding a custom category and switching themeMode
  await assertSucceeds(
    settingsRef.update({
      categories: ["A", "B", "C", "N", "Z", "TECH"],
      themeMode: "DARK",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on update
  await assertFails(
    settingsRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    settingsRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject invalid themeMode
  await assertFails(
    settingsRef.update({
      themeMode: "RAINBOW",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner ledger records create, list, update, delete, and validation enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recordsCol = aliceDb.collection("users").doc(ALICE_UID).collection("records");

  // Create deposit and buy records matching Kotlin serialization
  await assertSucceeds(recordsCol.doc("dep_1").set(buildDepositRecordPayload(ALICE_UID)));
  await assertSucceeds(recordsCol.doc("buy_1").set(buildBuyRecordPayload(ALICE_UID)));

  // List subcollection (even when queried directly, isolated by {userId})
  await assertSucceeds(recordsCol.get());

  // Partial update on buy record preserving createdAt and userId
  await assertSucceeds(
    recordsCol.doc("buy_1").update({
      fee: 15.0,
      note: "Updated brokerage fee",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` field in payload
  await assertFails(
    recordsCol.doc("buy_2").set({
      id: "buy_2",
      ...buildBuyRecordPayload(ALICE_UID),
    })
  );

  // Reject future server timestamp spoofing
  await assertFails(
    recordsCol.doc("buy_3").set(
      buildBuyRecordPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Reject BUY record missing symbol or zero quantity
  await assertFails(
    recordsCol.doc("buy_bad").set(
      buildBuyRecordPayload(ALICE_UID, {
        symbol: "",
        quantity: 0.0,
      })
    )
  );

  // Reject userId spoofing
  await assertFails(
    recordsCol.doc("spoof_1").set(buildDepositRecordPayload(BOB_UID))
  );

  // Delete allowed by owner
  await assertSucceeds(recordsCol.doc("dep_1").delete());
});

test("Owner stock quotes create, update, and validation enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const quoteRef = aliceDb.collection("users").doc(ALICE_UID).collection("quotes").doc("NYSE__AAPL");

  await assertSucceeds(quoteRef.set(buildQuotePayload(ALICE_UID)));
  await assertSucceeds(
    quoteRef.update({
      currentPrice: 272.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject non-positive price
  await assertFails(
    quoteRef.update({
      currentPrice: 0.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating symbol on update
  await assertFails(
    quoteRef.update({
      symbol: "MSFT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
