const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "super_admin_01";
const ADMIN_EMAIL = "arbazkhan727x@gmail.com";
const STAFF_UID = "user_staff_01";
const OTHER_UID = "user_other_02";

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

test("Unauthenticated users cannot access Phase 3 RBAC collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(STAFF_UID).get());
  await assertFails(unauthDb.collection("roles").where("active", "==", true).get());
  await assertFails(unauthDb.collection("permissions").where("active", "==", true).get());
});

test("Super Admin can pre-provision user accounts, manage roles, and deactivate users", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const staffDb = testEnv
    .authenticatedContext(STAFF_UID, { email: "faculty@nexora.edu", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Super Admin creates role definition
  await assertSucceeds(
    adminDb.collection("roles").doc("faculty").set({
      roleCode: "FACULTY",
      displayName: "Faculty",
      description: "Attendance, clinical postings, practicals, and notices",
      defaultPermissions: ["ATTENDANCE", "CLINICAL", "STUDENTS", "NOTICES"],
      active: true,
      displayOrder: 5,
      updatedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin cannot modify roles
  await assertFails(
    staffDb.collection("roles").doc("faculty").update({
      defaultPermissions: ["USERS_RBAC"],
      updatedByUid: STAFF_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Super Admin pre-provisions account (never stores plaintext password)
  await assertSucceeds(
    adminDb.collection("users").doc("prov_nx_fac_001").set({
      userId: "prov_nx_fac_001",
      loginId: "NX-FAC-001",
      email: "faculty@nexora.edu",
      displayName: "Dr. Meera Nair",
      department: "Medical-Surgical Nursing",
      role: "FACULTY",
      status: "ACTIVE",
      permissions: ["ATTENDANCE", "CLINICAL"],
      preProvisioned: true,
      roleAssignedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
      lastLoginAt: now,
    })
  );

  // Super Admin deactivates account
  await assertSucceeds(
    adminDb.collection("users").doc("prov_nx_fac_001").update({
      status: "DEACTIVATED",
      roleAssignedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete is strictly prohibited
  await assertFails(adminDb.collection("users").doc("prov_nx_fac_001").delete());
});

test("Non-admin cannot self-assign roles, list other users, or spoof preProvisioned", async () => {
  const staffDb = testEnv
    .authenticatedContext(STAFF_UID, { email: "staff@nexora.edu", email_verified: true })
    .firestore();
  const otherDb = testEnv
    .authenticatedContext(OTHER_UID, { email: "other@nexora.edu", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Spoofed preProvisioned denied
  await assertFails(
    staffDb.collection("users").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@nexora.edu",
      displayName: "New User",
      role: "PENDING",
      status: "PENDING_APPROVAL",
      permissions: [],
      preProvisioned: true,
      createdAt: now,
      updatedAt: now,
      lastLoginAt: now,
    })
  );

  // Valid pending registration succeeds
  await assertSucceeds(
    staffDb.collection("users").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@nexora.edu",
      displayName: "New User",
      role: "PENDING",
      status: "PENDING_APPROVAL",
      permissions: [],
      preProvisioned: false,
      createdAt: now,
      updatedAt: now,
      lastLoginAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(otherDb.collection("users").doc(STAFF_UID).get());
  await assertFails(otherDb.collection("users").get());

  // Role escalation update denied
  await assertFails(
    staffDb.collection("users").doc(STAFF_UID).update({
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      permissions: ["USERS_RBAC"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Active-only catalog queries succeed while unfiltered non-admin queries fail", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const staffDb = testEnv
    .authenticatedContext(STAFF_UID, { email: "staff@nexora.edu", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("permissions").doc("users_rbac").set({
      code: "USERS_RBAC",
      displayName: "Users & RBAC",
      description: "Account approval and role permissions",
      category: "Security",
      phaseNumber: 3,
      active: true,
      updatedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(staffDb.collection("permissions").where("active", "==", true).get());
  await assertFails(staffDb.collection("permissions").get());
  await assertFails(staffDb.collection("roles").get());
});
