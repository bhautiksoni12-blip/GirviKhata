const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_jeweller_1";
const BOB_UID = "bob_jeweller_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validLoanPayload(uid, overrides = {}) {
  const now = Date.now();
  const past = new Date(now - 2000);
  return {
    userId: uid,
    khataNumber: "GK-101",
    customerName: "Ramesh Kumar Soni",
    customerPhone: "9876543210",
    customerAddress: "Sarafa Bazaar, Indore",
    customerIdNote: "Ref: Mohan Ji",
    metalCategory: "GOLD",
    items: [
      {
        name: "Gold Mangalsutra",
        metalType: "GOLD",
        purityLabel: "22K (91.6%)",
        purityFactor: 0.916,
        grossWeightGrams: 18.5,
        deductionGrams: 0.5,
        netWeightGrams: 18.0,
        fineWeightGrams: 16.488,
        packetTag: "P-14",
      },
    ],
    totalNetWeightGrams: 18.0,
    totalFineWeightGrams: 16.488,
    estimatedCollateralValue: 135000,
    principalAmount: 90000,
    topUpAmount: 0,
    interestRateMonthly: 2.0,
    interestType: "SIMPLE_MONTHLY",
    roundingRule: "EXACT_DAYS",
    pledgeDateMillis: now - 86400000 * 30,
    dueDateMillis: now + 86400000 * 150,
    releasedDateMillis: 0,
    totalPaidAmount: 0,
    interestPaidAmount: 0,
    principalPaidAmount: 0,
    discountAmount: 0,
    status: "ACTIVE",
    lockerNumber: "L-04",
    notes: "Hallmarked 916",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validTxPayload(uid, loanId, overrides = {}) {
  const past = new Date(Date.now() - 1500);
  return {
    userId: uid,
    loanId,
    txType: "DISBURSEMENT",
    amount: 90000,
    interestComponent: 0,
    principalComponent: 90000,
    discountComponent: 0,
    paymentMode: "CASH",
    txDateMillis: Date.now() - 86400000 * 30,
    remarks: "Initial Girvi disbursement",
    createdAt: past,
    ...overrides,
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

test("Unauthenticated user cannot read or write any Girvi data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("loans").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1").set(validLoanPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("profile").get()
  );
});

test("Authenticated owner can create and update ShopProfile, others cannot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("profile").set({
      userId: ALICE_UID,
      shopName: "Shri Laxmi Jewellers",
      ownerName: "Suresh Verma",
      phone: "9826012345",
      address: "Sarafa Bazaar",
      defaultInterestRate: 2.0,
      defaultInterestType: "SIMPLE_MONTHLY",
      goldRate24kPerGram: 8200,
      silverRatePerGram: 98,
      updatedAt: past,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("profile").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("other_doc").set({
      userId: ALICE_UID,
      shopName: "Invalid",
      defaultInterestRate: 2.0,
      defaultInterestType: "SIMPLE_MONTHLY",
      goldRate24kPerGram: 8200,
      silverRatePerGram: 98,
      updatedAt: past,
    })
  );
});

test("Authenticated owner: valid GirviLoan create, payment update, release lock, and reject invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const loanRef = aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1");

  // 1. Create valid loan
  await assertSucceeds(loanRef.set(validLoanPayload(ALICE_UID)));

  // 2. List loans succeeds (even when filtering or listing owned subcollection)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("loans").get());

  // 3. Reject shadow ghost field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_ghost").set(
      validLoanPayload(ALICE_UID, { id: "loan_ghost", isVerified: true })
    )
  );

  // 4. Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_future").set(
      validLoanPayload(ALICE_UID, { createdAt: new Date(Date.now() + 120000) })
    )
  );

  // 5. Partial payment update succeeds
  await assertSucceeds(
    loanRef.update({
      principalAmount: 90000,
      topUpAmount: 0,
      totalPaidAmount: 1800,
      interestPaidAmount: 1800,
      principalPaidAmount: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 6. Reject immutable createdAt mutation
  await assertFails(
    loanRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // 7. Settle and release Girvi succeeds
  await assertSucceeds(
    loanRef.update({
      status: "RELEASED",
      releasedDateMillis: Date.now(),
      totalPaidAmount: 91800,
      interestPaidAmount: 1800,
      principalPaidAmount: 90000,
      discountAmount: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 8. Terminal state locking: cannot update RELEASED loan
  await assertFails(
    loanRef.update({
      notes: "Tampering after release",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation: Bob cannot read, update, or delete Alice's loans or transactions", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("loans").doc("loan_alice").set(validLoanPayload(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("loans").doc("loan_alice")
      .collection("transactions").doc("tx_1").set(validTxPayload(ALICE_UID, "loan_alice"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("loans").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_alice").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_alice").delete());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_alice")
      .collection("transactions").get()
  );
});

test("Atomic batch creation of loan + disbursement transaction succeeds, orphan transaction fails, tx updates fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const loanRef = aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_batch");
  const txRef = loanRef.collection("transactions").doc("tx_init");

  const batch = aliceDb.batch();
  batch.set(loanRef, validLoanPayload(ALICE_UID));
  batch.set(txRef, validTxPayload(ALICE_UID, "loan_batch"));
  await assertSucceeds(batch.commit());

  // Cannot update immutable transaction
  await assertFails(txRef.update({ amount: 5000 }));

  // Orphan transaction without existing parent loan fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("nonexistent_loan")
      .collection("transactions").doc("tx_orphan").set(validTxPayload(ALICE_UID, "nonexistent_loan"))
  );
});
