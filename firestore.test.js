const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_customer_2";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "kofiloddin10@gmail.com";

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("menu_items")
      .where("category", "in", ["CHA", "NASTA", "SPECIAL"])
      .get()
  );
  await assertFails(
    unauthDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
});

test("Customer profile: owner create, partial update, and strict cross-user PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Create valid profile (matching Kotlin toCreateMap without @DocumentId or null fields)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "রাফি আহমেদ",
      phoneNumber: "01711223344",
      phoneVerified: true,
      district: "ঢাকা",
      upazila: "ধানমন্ডি",
      area: "জিগাতলা",
      addressDetails: "বাড়ি ১২, রোড ৪",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or modify Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listing /users is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Ghost field / privilege escalation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      area: "শংকর",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Menu items: admin creates/updates; spoofed or regular customer cannot mutate; category query succeeds", async () => {
  const adminDb = adminContext().firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Admin creates menu item
  await assertSucceeds(
    adminDb.collection("menu_items").doc("malai_cha").set({
      nameBn: "স্পেশাল মালাই চা",
      nameEn: "Special Malai Cha",
      category: "CHA",
      description: "খাঁটি দুধের সর ও এলাচের ঘ্রাণে তৈরি বাঁশের বাড়ির স্পেশাল মালাই চা।",
      priceBdt: 60,
      imageKey: "img_malai_cha",
      available: true,
      popular: true,
      prepMinutes: 10,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed email (email_verified: false) cannot write menu_items
  await assertFails(
    spoofDb.collection("menu_items").doc("dudh_cha").set({
      nameBn: "দুধ চা",
      nameEn: "Dudh Cha",
      category: "CHA",
      description: "খাঁটি দুধ চা",
      priceBdt: 35,
      imageKey: "img_dudh_cha",
      available: true,
      popular: true,
      prepMinutes: 8,
      updatedBy: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular customer cannot create or update menu item
  await assertFails(
    aliceDb.collection("menu_items").doc("malai_cha").update({
      priceBdt: 1,
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Aligned category query succeeds for customer
  await assertSucceeds(
    aliceDb
      .collection("menu_items")
      .where("category", "in", ["CHA", "NASTA", "SPECIAL"])
      .get()
  );

  // Unfiltered menu query fails
  await assertFails(aliceDb.collection("menu_items").get());

  // Admin partial update succeeds
  await assertSucceeds(
    adminDb.collection("menu_items").doc("malai_cha").update({
      priceBdt: 65,
      available: false,
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Orders: customer creates PLACED order, lists own orders, cancels PLACED; admin advances status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  const validOrder = {
    userId: ALICE_UID,
    customerName: "রাফি আহমেদ",
    customerPhone: "01711223344",
    district: "ঢাকা",
    upazila: "ধানমন্ডি",
    area: "জিগাতলা",
    addressDetails: "বাড়ি ১২",
    items: [
      {
        itemId: "malai_cha",
        nameBn: "স্পেশাল মালাই চা",
        priceBdt: 60,
        quantity: 2,
        imageKey: "img_malai_cha",
      },
    ],
    subtotalBdt: 120,
    deliveryFeeBdt: 30,
    totalBdt: 150,
    paymentMethod: "BKASH",
    paymentStatus: "PAID",
    paymentTxnId: "TXN-BB-100201",
    status: "PLACED",
    orderNote: "চিনি কম",
    estimatedMinutes: 25,
    createdAt: now,
    updatedAt: now,
  };

  // Customer creates valid order
  await assertSucceeds(aliceDb.collection("orders").doc("ord_101").set(validOrder));

  // Cannot create order with pre-forged DELIVERED status
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_102")
      .set({ ...validOrder, status: "DELIVERED" })
  );

  // Cannot tamper totalBdt mismatch
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_103")
      .set({ ...validOrder, totalBdt: 10 })
  );

  // Cannot include @DocumentId `id` field
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_104")
      .set({ ...validOrder, id: "ord_104" })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_105")
      .set({
        ...validOrder,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Scoped order history query succeeds for Alice; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("orders").get());

  // Bob cannot read or cancel Alice's order
  await assertFails(bobDb.collection("orders").doc("ord_101").get());
  await assertFails(
    bobDb.collection("orders").doc("ord_101").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot set her own order to DELIVERED
  await assertFails(
    aliceDb.collection("orders").doc("ord_101").update({
      status: "DELIVERED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can list all orders and advance status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_101").update({
      status: "PREPARING",
      estimatedMinutes: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once PREPARING, Alice can no longer cancel
  await assertFails(
    aliceDb.collection("orders").doc("ord_101").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin settings: admin creates and updates mobile number & password hash; non-admins denied", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 2000);
  const validHash = "a".repeat(64);
  const updatedHash = "b".repeat(64);

  // Regular user and spoofed admin cannot create or read admin_settings
  await assertFails(
    aliceDb.collection("admin_settings").doc("primary").set({
      adminPhone: "01726054249",
      passwordHash: validHash,
      customPasswordSet: false,
      updatedBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("admin_settings").doc("primary").get());

  // Verified admin creates primary settings
  await assertSucceeds(
    adminDb.collection("admin_settings").doc("primary").set({
      adminPhone: "01726054249",
      passwordHash: validHash,
      customPasswordSet: false,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot read admin_settings
  await assertFails(aliceDb.collection("admin_settings").doc("primary").get());

  // Invalid short hash rejected
  await assertFails(
    adminDb.collection("admin_settings").doc("primary").update({
      passwordHash: "short",
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin updates phone & password hash
  await assertSucceeds(
    adminDb.collection("admin_settings").doc("primary").update({
      adminPhone: "01711002233",
      passwordHash: updatedHash,
      customPasswordSet: true,
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
