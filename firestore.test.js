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

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      currency: "SAR",
      darkMode: false,
      notificationsEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, partial update, shadow field rejection, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أمين الدبعي",
      email: "alice@example.com",
      currency: "SAR",
      darkMode: false,
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update currency & darkMode
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currency: "USD",
      darkMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost/shadow field on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currency: "YER",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject Bob reading or updating Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cart, favorites, addresses, orders, and reviews follow ownership & validation rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Cart create & update
  const cartRef = aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p_loverblue_72");
  await assertSucceeds(
    cartRef.set({
      userId: ALICE_UID,
      productId: "p_loverblue_72",
      quantity: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    cartRef.update({
      quantity: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject invalid quantity > 99
  await assertFails(
    cartRef.update({
      quantity: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject @DocumentId 'id' field in write map
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("p_abrad_80").set({
      id: "p_abrad_80",
      userId: ALICE_UID,
      productId: "p_abrad_80",
      quantity: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Favorite create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("p_abrad_80").set({
      userId: ALICE_UID,
      productId: "p_abrad_80",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());

  // Address create & update
  const addrRef = aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1");
  await assertSucceeds(
    addrRef.set({
      userId: ALICE_UID,
      label: "المنزل",
      city: "صنعاء",
      details: "شارع الستين الجنوبي",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Order create (must start as pending) & immutable after creation
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1001");
  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderNumber: "ORD-1001",
      totalFormatted: "136 ر.س",
      totalSar: 136,
      itemCount: 2,
      status: "pending",
      summary: "عطر لوفربلو 72 × 2",
      createdAt: now,
    })
  );
  await assertFails(orderRef.update({ status: "delivered" }));

  // Review create & validation (stars 1..5)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviews").doc("rev_1").set({
      userId: ALICE_UID,
      productId: "p_loverblue_72",
      authorName: "أمين",
      stars: 5,
      comment: "عطر رائع وثبات ممتاز",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviews").doc("rev_2").set({
      userId: ALICE_UID,
      productId: "p_loverblue_72",
      authorName: "أمين",
      stars: 6,
      comment: "خارج النطاق",
      createdAt: now,
    })
  );
});
