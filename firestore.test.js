const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer";
const SELLER_UID = "seller_tokoin";
const INSTALLER_UID = "installer_kossi";
const ADMIN_UID = "admin_sylvain";
const ADMIN_EMAIL = "sylvainkpete608@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const pastDate = () => new Date(Date.now() - 5000);
const futureDate = () => new Date(Date.now() + 60000);

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("products").get());
  await assertFails(unauth.collection("sellers").get());
  await assertFails(unauth.collection("installers").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("orders").where("customerId", "==", ALICE_UID).get());
});

test("User profile: owner CRUD, PII isolation, and no future timestamp or suspended escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Koffi",
      email: "alice@example.com",
      phone: "+228 90 00 11 22",
      district: "Tokoin",
      address: "Carrefour Limousine",
      accountType: "client",
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update allowed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "+228 91 22 33 44",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read denied
  await assertFails(sellerDb.collection("users").doc(ALICE_UID).get());
  // Non-admin list users denied
  await assertFails(aliceDb.collection("users").get());
  // Owner cannot self-suspend or assign admin role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountType: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice Future",
      updatedAt: futureDate(),
    })
  );
});

test("Cart: owner isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("prod_1").set({
      productId: "prod_1",
      productName: "Ciment CIMTOGO CPJ 45",
      category: "ciment",
      sellerId: SELLER_UID,
      sellerName: "Dépôt Tokoin",
      unit: "Sac 50 kg",
      unitPriceFcfa: 4600,
      quantity: 10,
      imageKey: "ciment",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(sellerDb.collection("users").doc(ALICE_UID).collection("cart").get());
});

test("Products: seller owns CRUD; non-owner blocked", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    sellerDb.collection("products").doc("prod_cement").set({
      sellerId: SELLER_UID,
      sellerName: "Dépôt Tokoin",
      sellerDistrict: "Tokoin",
      name: "Ciment WACEM",
      category: "ciment",
      priceFcfa: 4350,
      unit: "Sac 50 kg",
      stockQty: 500,
      description: "Ciment de maçonnerie",
      imageKey: "ciment",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can read but cannot update or delete
  await assertSucceeds(aliceDb.collection("products").get());
  await assertFails(aliceDb.collection("products").doc("prod_cement").update({ priceFcfa: 100 }));
  await assertFails(aliceDb.collection("products").doc("prod_cement").delete());

  // Seller cannot include @DocumentId `id` field
  await assertFails(
    sellerDb.collection("products").doc("prod_bad").set({
      id: "prod_bad",
      sellerId: SELLER_UID,
      sellerName: "Dépôt Tokoin",
      sellerDistrict: "Tokoin",
      name: "Fer HA 12",
      category: "fer",
      priceFcfa: 5800,
      unit: "Barre 12m",
      stockQty: 20,
      description: "Acier",
      imageKey: "fer",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Orders: customer creates, seller advances status, third party blocked, unfiltered list denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const otherDb = testEnv.authenticatedContext("stranger_99").firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      customerId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "+228 90 11 22 33",
      sellerId: SELLER_UID,
      sellerName: "Dépôt Tokoin",
      itemSummary: "10× Ciment CIMTOGO",
      itemCount: 10,
      subtotalFcfa: 46000,
      deliveryFeeFcfa: 3500,
      commissionFcfa: 2300,
      totalFcfa: 49500,
      deliveryDistrict: "Tokoin",
      deliveryAddress: "Rue 12",
      paymentMethod: "tmoney",
      notes: "",
      status: "en_attente",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Scoped queries succeed; unfiltered fails
  await assertSucceeds(aliceDb.collection("orders").where("customerId", "==", ALICE_UID).get());
  await assertSucceeds(sellerDb.collection("orders").where("sellerId", "==", SELLER_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(otherDb.collection("orders").doc("ord_1").get());

  // Seller can advance order to confirmee -> livree
  await assertSucceeds(
    sellerDb.collection("orders").doc("ord_1").update({
      status: "confirmee",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    sellerDb.collection("orders").doc("ord_1").update({
      status: "livree",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state locked for non-admin
  await assertFails(
    sellerDb.collection("orders").doc("ord_1").update({
      status: "en_attente",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Service requests & quotations: customer/installer workflow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const proDb = testEnv.authenticatedContext(INSTALLER_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("service_requests").doc("sr_1").set({
      customerId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "+228 90 11 22 33",
      installerId: INSTALLER_UID,
      installerName: "Kossi Plombier",
      specialty: "plomberie",
      title: "Fuite salle de bain",
      description: "Remplacer robinetterie et siphon lavabo",
      district: "Tokoin",
      address: "Villa 42",
      preferredDate: "Demain",
      status: "demandee",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Installer sends quote
  await assertSucceeds(
    proDb.collection("service_requests").doc("sr_1").update({
      status: "devis_envoye",
      quoteAmountFcfa: 25000,
      quoteNote: "Main d'œuvre incluse",
      commissionFcfa: 2000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer accepts quote
  await assertSucceeds(
    aliceDb.collection("service_requests").doc("sr_1").update({
      status: "acceptee",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin: email_verified required for admin privileges & commission settings", async () => {
  const spoofAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Spoofed unverified email rejected
  await assertFails(
    spoofAdmin.collection("platform_settings").doc("commissions").set({
      materialCommissionPct: 5,
      serviceCommissionPct: 8,
      baseDeliveryFeeFcfa: 3500,
      updatedAt: pastDate(),
    })
  );

  // Verified admin succeeds
  await assertSucceeds(
    realAdmin.collection("platform_settings").doc("commissions").set({
      materialCommissionPct: 5,
      serviceCommissionPct: 8,
      baseDeliveryFeeFcfa: 3500,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(realAdmin.collection("users").get());
  await assertSucceeds(realAdmin.collection("orders").get());
});
