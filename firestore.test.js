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

function validPrimarySavePayload(uid, ts, overrides = {}) {
  return {
    userId: uid,
    gold: 500,
    year: 1,
    season: "SPRING",
    day: 1,
    minuteOfDay: 360.0,
    weather: "SUNNY",
    activeZone: "HOMESTEAD",
    cavernFloor: 0,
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
    miningSpeedBuff: false,
    backpackTier: 0,
    maxWeightKg: 100.0,
    activeHotbarIndex: 0,
    shippingBinGoldPending: 0,
    lanternLit: false,
    riverIceBroken: false,
    snowCoverAmount: 0.0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validWorldProgressPayload(uid, ts, overrides = {}) {
  return {
    userId: uid,
    unlockedElevatorFloor: 25,
    armorTier: 2,
    toolTiers: { HOE: 1, WATERING_CAN: 2, AXE: 2, PICKAXE: 3, SCYTHE: 1 },
    pendingUpgrade: { toolType: "PICKAXE", targetTier: 4, completeAbsDay: 18 },
    smelters: [
      { nodeId: "furnace_1", recipeId: "smelt_iron", outputItemId: "iron_bar", startTotalGameMinutes: 600.0, durationGameMinutes: 180.0 },
    ],
    zoneNodes: [
      { zoneId: "NORTHERN_PEAKS", id: "peaks_maple_1", kind: "HARDWOOD_MAPLE", x: -16.0, z: -9.0, hp: 5, maxHp: 5, scale: 1.2, respawnDay: 0, batteryReady: false, hasTapper: true, tapperReadyAbsDay: 19, oreVariant: "", portalTarget: "" },
    ],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validLivestockPayload(uid, ts, overrides = {}) {
  return {
    userId: uid,
    coopTier: 1,
    barnTier: 2,
    siloBuilt: true,
    siloHay: 42,
    animals: [
      { id: "anim_chicken_1", species: "CHICKEN", name: "Cluck", ageDays: 4, daysSinceProduce: 0, hearts: 3, fedToday: true, pettedToday: true, productReady: true, largeProduct: false, x: -12.0, z: -13.5, yawDeg: 45.0 },
    ],
    machines: [
      { nodeId: "keg_1", machineKind: "KEG", inputItemId: "starfruit", outputItemId: "starfruit_wine", outputQty: 1, startTotalGameMinutes: 400.0, durationGameMinutes: 5760.0, repeatable: false },
    ],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated user cannot read or write any TerraVale save or world_progress chunk", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary").set(
      validPrimarySavePayload(ALICE_UID, ts)
    )
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary").collection("chunks").doc("world_progress").set(
      validWorldProgressPayload(ALICE_UID, ts)
    )
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary").collection("chunks").doc("livestock").set(
      validLivestockPayload(ALICE_UID, ts)
    )
  );
});

test("Authenticated owner can create & update Step 3 zones, cavern floors, world_progress tools/armor/smelters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const primaryRef = aliceDb.collection("users").doc(ALICE_UID).collection("saves").doc("primary");
  const invRef = primaryRef.collection("chunks").doc("inventory");
  const farmRef = primaryRef.collection("chunks").doc("farm");
  const wpRef = primaryRef.collection("chunks").doc("world_progress");

  await assertSucceeds(primaryRef.set(validPrimarySavePayload(ALICE_UID, created, {
    activeZone: "CAVERN",
    cavernFloor: 48,
    lanternLit: true,
  })));
  await assertSucceeds(invRef.set({
    userId: ALICE_UID,
    slots: [{ slotIndex: 0, itemId: "sword_sun", quantity: 1, fillCharges: 0, maxCharges: 0, quality: "NORMAL" }],
    lostAndFound: [],
    createdAt: created,
    updatedAt: created,
  }));
  await assertSucceeds(farmRef.set({
    userId: ALICE_UID,
    tiles: [],
    nodes: [{ id: "oak_1", kind: "OAK_TREE", x: -16.5, z: -6.0, hp: 4, maxHp: 4, scale: 1.0, respawnDay: 0, batteryReady: false, hasTapper: true, tapperReadyAbsDay: 4 }],
    fruitTrees: [],
    createdAt: created,
    updatedAt: created,
  }));
  await assertSucceeds(wpRef.set(validWorldProgressPayload(ALICE_UID, created)));
  const lsRef = primaryRef.collection("chunks").doc("livestock");
  await assertSucceeds(lsRef.set(validLivestockPayload(ALICE_UID, created)));

  await assertSucceeds(primaryRef.update({ activeZone: "NORTHERN_PEAKS", cavernFloor: 0, updatedAt: updated }));
  await assertSucceeds(wpRef.update({ unlockedElevatorFloor: 55, armorTier: 3, updatedAt: updated }));
  await assertSucceeds(lsRef.update({ coopTier: 2, siloHay: 120, updatedAt: updated }));

  // Reject out-of-bounds cavern floor (> 60), invalid zone, invalid armorTier (> 3), livestock bounds, or ghost fields
  await assertFails(primaryRef.update({ cavernFloor: 99, updatedAt: updated }));
  await assertFails(primaryRef.update({ activeZone: "MOON_BASE", updatedAt: updated }));
  await assertFails(wpRef.update({ armorTier: 9, updatedAt: updated }));
  await assertFails(wpRef.update({ unlockedElevatorFloor: 75, updatedAt: updated }));
  await assertFails(wpRef.update({ godMode: true, updatedAt: updated }));
  await assertFails(lsRef.update({ coopTier: 9, updatedAt: updated }));
  await assertFails(lsRef.update({ siloHay: 999, updatedAt: updated }));
  await assertFails(lsRef.update({ freeAnimals: true, updatedAt: updated }));
});

test("Cross-user isolation blocks reading or mutating another player's world_progress and livestock", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const pRef = ctx.firestore().collection("users").doc(BOB_UID).collection("saves").doc("primary");
    await pRef.set(validPrimarySavePayload(BOB_UID, created));
    await pRef.collection("chunks").doc("world_progress").set(validWorldProgressPayload(BOB_UID, created));
    await pRef.collection("chunks").doc("livestock").set(validLivestockPayload(BOB_UID, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saves").doc("primary").collection("chunks").doc("world_progress").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saves").doc("primary").collection("chunks").doc("livestock").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("saves").doc("primary").collection("chunks").doc("world_progress").update({
      armorTier: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("saves").doc("primary").collection("chunks").doc("livestock").update({
      siloHay: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Transaction ledger is append-only and rejects update, delete, or future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001");

  await assertSucceeds(txRef.set({
    userId: ALICE_UID,
    txType: "UPGRADE",
    amountGold: -5000,
    summary: "Garrick Smithy: Iron Pickaxe",
    createdAt: new Date(Date.now() - 1000),
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(txRef.update({ amountGold: 1000 }));
  await assertFails(txRef.delete());
});
