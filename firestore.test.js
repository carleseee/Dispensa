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
const CHARLIE_UID = "charlie_uid_789";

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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("houses").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("houseInvites").doc("DISP1234").get());
  await assertFails(
    unauthDb.collection("houses").doc("house_1").set({
      name: "Casa Test",
      ownerId: ALICE_UID,
      inviteCode: "DISP1234",
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("UserProfile: owner-only PII isolation and strict key validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Rossi",
      email: "alice@example.com",
      activeHouseId: "house_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice R.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or write Alice's PII profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));

  // Alice cannot inject ghost fields or future timestamps
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("House creation, spaces, items, shopping list, recipes & invite joining flow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Atomic batch create: house + member + invite + default space
  const batch = aliceDb.batch();
  const houseRef = aliceDb.collection("houses").doc("house_1");
  batch.set(houseRef, {
    name: "Casa Rossi",
    ownerId: ALICE_UID,
    inviteCode: "DISP4829",
    memberUids: [ALICE_UID],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(houseRef.collection("members").doc(ALICE_UID), {
    userId: ALICE_UID,
    displayName: "Alice",
    role: "OWNER",
    memberUids: [ALICE_UID],
    joinedAt: now,
  });
  batch.set(aliceDb.collection("houseInvites").doc("DISP4829"), {
    inviteCode: "DISP4829",
    houseId: "house_1",
    houseName: "Casa Rossi",
    ownerId: ALICE_UID,
    createdAt: now,
  });
  batch.set(houseRef.collection("spaces").doc("space_fridge"), {
    houseId: "house_1",
    name: "Frigorifero",
    iconKey: "fridge",
    sortOrder: 0,
    memberUids: [ALICE_UID],
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // 2. Alice creates pantry item, shopping item, and saved recipe (NO @DocumentId id field!)
  await assertSucceeds(
    houseRef.collection("items").doc("item_1").set({
      houseId: "house_1",
      spaceId: "space_fridge",
      addedByUid: ALICE_UID,
      name: "Mozzarella di Bufala",
      brand: "Caseificio",
      barcode: "8001234567890",
      category: "Latticini",
      quantity: 2,
      unit: "pz",
      minQuantity: 1,
      expirationEpochDay: 20800,
      notes: "Per pizza stasera",
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject payload containing `@DocumentId` 'id' field
  await assertFails(
    houseRef.collection("items").doc("item_bad").set({
      id: "item_bad",
      houseId: "house_1",
      spaceId: "space_fridge",
      addedByUid: ALICE_UID,
      name: "Bad Item",
      category: "Altro",
      quantity: 1,
      unit: "pz",
      minQuantity: 0,
      expirationEpochDay: -1,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    houseRef.collection("shoppingItems").doc("shop_1").set({
      houseId: "house_1",
      name: "Passata di Pomodoro",
      quantity: 2,
      unit: "pz",
      category: "Dispensa",
      suggestedSpaceId: "space_fridge",
      checked: false,
      sourceReason: "LOW_STOCK",
      addedByUid: ALICE_UID,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    houseRef.collection("recipes").doc("rec_1").set({
      houseId: "house_1",
      title: "Pizza Margherita Veloce",
      description: "Con mozzarella fresca di casa",
      prepTimeMinutes: 25,
      servings: 2,
      difficulty: "Facile",
      availableIngredients: ["Mozzarella di Bufala", "Farina"],
      missingIngredients: ["Basilico fresco"],
      steps: ["Stendi l'impasto", "Condisci", "Inforna a 250°C"],
      createdByUid: ALICE_UID,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. List queries matching Kotlin repositories succeed for Alice; non-member unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("houses").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("houses").get());
  await assertSucceeds(
    houseRef.collection("items").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("houses").doc("house_1").collection("items").get());

  // 4. houseInvites: get succeeds by code, list is denied
  await assertSucceeds(bobDb.collection("houseInvites").doc("DISP4829").get());
  await assertFails(bobDb.collection("houseInvites").get());

  // 5. Charlie (non-member) cannot read Alice's house or Alice's items
  await assertFails(charlieDb.collection("houses").doc("house_1").get());
  await assertFails(
    charlieDb.collection("houses").doc("house_1").collection("items").doc("item_1").get()
  );
  await assertFails(
    charlieDb.collection("houses").doc("house_1").collection("items").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // 6. Bob joins house_1 via inviteCode in a batch (house update + member create)
  const joinTime = new Date(Date.now() - 2000);
  const bobBatch = bobDb.batch();
  const bobHouseRef = bobDb.collection("houses").doc("house_1");
  bobBatch.update(bobHouseRef, {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: joinTime,
  });
  bobBatch.set(bobHouseRef.collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    displayName: "Bob",
    role: "MEMBER",
    memberUids: [BOB_UID],
    joinedAt: joinTime,
  });
  await assertSucceeds(bobBatch.commit());

  // Bob cannot promote himself to OWNER
  await assertFails(
    bobHouseRef.collection("members").doc(BOB_UID).update({
      role: "OWNER",
    })
  );

  // 7. Alice syncs memberUids on existing spaces/items/shopping/recipes
  const syncTime = new Date(Date.now() - 1000);
  await assertSucceeds(
    houseRef.collection("spaces").doc("space_fridge").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: syncTime,
    })
  );
  await assertSucceeds(
    houseRef.collection("items").doc("item_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: syncTime,
    })
  );

  // Now Bob can list and update shared item_1!
  await assertSucceeds(
    bobHouseRef.collection("items").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobHouseRef.collection("items").doc("item_1").update({
      quantity: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot mutate immutable createdAt or addedByUid
  await assertFails(
    bobHouseRef.collection("items").doc("item_1").update({
      addedByUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
