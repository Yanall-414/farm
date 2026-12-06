const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_terravale";
const BOB_UID = "bob_terravale";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPrimarySavePayload(uid, ts) {
  return {
    userId: uid,
    gold: 500,
    year: 1,
    season: "SPRING",
    day: 1,
    minuteOfDay: 360.0,
    weather: "SUNNY",
    activeZone: "HOMESTEAD",
    playerX: -4.0,
    playerZ: -6.0,
    hp: 100.0,
    maxHp: 100.0,
    stamina: 100.0,
    maxStamina: 100.0,
    hunger: 100.0,
    thirst: 100.0,
    bodyTempC: 24.5,
    sicknessMinutes: 0.0,
    deepSleepBuff: false,
    backpackTier: 0,
    maxWeightKg: 100.0,
    activeHotbarIndex: 0,
    shippingBinGoldPending: 0,
    lanternLit: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any TerraVale save or transaction", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary").set(
      validPrimarySavePayload(ALICE_UID, ts)
    )
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("Authenticated owner can create and partially update sharded save & chunks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const primaryRef = aliceDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary");
  const invRef = primaryRef.collection("chunks").doc("inventory");
  const farmRef = primaryRef.collection("chunks").doc("farm");

  await assertSucceeds(primaryRef.set(validPrimarySavePayload(ALICE_UID, created)));
  await assertSucceeds(invRef.set({
    userId: ALICE_UID,
    slots: [{ slotIndex: 0, itemId: "hoe_primitive", quantity: 1, fillCharges: 0, maxCharges: 0 }],
    lostAndFound: [],
    createdAt: created,
    updatedAt: created,
  }));
  await assertSucceeds(farmRef.set({
    userId: ALICE_UID,
    tiles: [{ gx: 0, gz: 0, tilled: true, watered: true, seedId: "seed_radish", growthDays: 0, maxGrowthDays: 4, readyToHarvest: false }],
    nodes: [{ id: "oak_1", kind: "OAK_TREE", x: -16.5, z: -6.0, hp: 4, maxHp: 4, scale: 1.05, respawnDay: 0 }],
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(primaryRef.update({
    gold: 620,
    hunger: 92.5,
    thirst: 88.0,
    updatedAt: updated,
  }));

  // Reject immutable createdAt tamper & ghost field shadow update
  await assertFails(primaryRef.update({ createdAt: updated, updatedAt: updated }));
  await assertFails(primaryRef.update({ isAdmin: true, updatedAt: updated }));
});

test("Cross-user isolation blocks reading or mutating another player's save", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("saves").doc("primary")
      .set(validPrimarySavePayload(BOB_UID, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saves").doc("primary").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("saves").doc("primary").update({
      gold: 999999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Transaction ledger is append-only and rejects update, delete, or future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001");

  await assertSucceeds(txRef.set({
    userId: ALICE_UID,
    txType: "BUY",
    amountGold: -100,
    summary: "Purchased Radish Seeds x5",
    createdAt: new Date(Date.now() - 1000),
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(txRef.update({ amountGold: 1000 }));
  await assertFails(txRef.delete());

  const futureTxRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_future");
  await assertFails(futureTxRef.set({
    userId: ALICE_UID,
    txType: "SELL",
    amountGold: 500,
    summary: "Tampered timestamp",
    createdAt: new Date(Date.now() + 60000),
  }));
});
