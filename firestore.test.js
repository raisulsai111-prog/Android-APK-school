const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "admin@school.com";
const STAFF_UID = "staff_uid_002";
const STAFF_EMAIL = "staff@school.com";
const OUTSIDER_UID = "outsider_uid_003";
const OUTSIDER_EMAIL = "outsider@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function verifiedAuth(uid, email, emailVerified = true) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: emailVerified,
  }).firestore();
}

async function bootstrapAdmin() {
  const adminDb = verifiedAuth(ADMIN_UID, ADMIN_EMAIL);
  const now = new Date(Date.now() - 1000);
  const batch = adminDb.batch();
  batch.set(adminDb.collection("app_settings").doc("access_control"), {
    chiefAdminUid: ADMIN_UID,
    createdAt: now,
  });
  batch.set(adminDb.collection("authorized_users").doc(ADMIN_EMAIL), {
    email: ADMIN_EMAIL,
    displayName: "প্রধান প্রশাসক",
    role: "CHIEF_ADMIN",
    uid: ADMIN_UID,
    addedByUid: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  });
  await batch.commit();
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_settings").doc("access_control").get());
  await assertFails(unauthDb.collection("students").get());
  await assertFails(unauthDb.collection("areas").get());
  await assertFails(unauthDb.collection("authorized_users").doc(ADMIN_EMAIL).get());
});

test("First verified user can atomically claim Chief Admin; second user cannot hijack it", async () => {
  const adminDb = verifiedAuth(ADMIN_UID, ADMIN_EMAIL);
  const now = new Date(Date.now() - 1000);

  // Batch bootstrap succeeds
  const batch = adminDb.batch();
  batch.set(adminDb.collection("app_settings").doc("access_control"), {
    chiefAdminUid: ADMIN_UID,
    createdAt: now,
  });
  batch.set(adminDb.collection("authorized_users").doc(ADMIN_EMAIL), {
    email: ADMIN_EMAIL,
    displayName: "প্রধান প্রশাসক",
    role: "CHIEF_ADMIN",
    uid: ADMIN_UID,
    addedByUid: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Outsider cannot overwrite access_control or create CHIEF_ADMIN
  const outsiderDb = verifiedAuth(OUTSIDER_UID, OUTSIDER_EMAIL);
  await assertFails(
    outsiderDb.collection("app_settings").doc("access_control").set({
      chiefAdminUid: OUTSIDER_UID,
      createdAt: now,
    })
  );
  await assertFails(
    outsiderDb.collection("authorized_users").doc(OUTSIDER_EMAIL).set({
      email: OUTSIDER_EMAIL,
      displayName: "Hacker",
      role: "CHIEF_ADMIN",
      uid: OUTSIDER_UID,
      addedByUid: OUTSIDER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Spoofed unverified email is denied even if email matches authorized user", async () => {
  await bootstrapAdmin();
  const spoofedDb = verifiedAuth(OUTSIDER_UID, ADMIN_EMAIL, false);
  await assertFails(spoofedDb.collection("students").get());
  await assertFails(spoofedDb.collection("authorized_users").doc(ADMIN_EMAIL).get());
});

test("Unauthorized signed-in Google user cannot read or write students, areas, or authorized_users list", async () => {
  await bootstrapAdmin();
  const outsiderDb = verifiedAuth(OUTSIDER_UID, OUTSIDER_EMAIL);
  const now = new Date(Date.now() - 1000);

  // Outsider can check only their own authorized_users doc (returns non-existent)
  await assertSucceeds(outsiderDb.collection("authorized_users").doc(OUTSIDER_EMAIL).get());
  // Outsider cannot list authorized_users or get admin's doc
  await assertFails(outsiderDb.collection("authorized_users").get());
  await assertFails(outsiderDb.collection("authorized_users").doc(ADMIN_EMAIL).get());

  // Outsider cannot read/write areas or students
  await assertFails(outsiderDb.collection("areas").get());
  await assertFails(outsiderDb.collection("students").get());
  await assertFails(
    outsiderDb.collection("areas").doc("area_1").set({
      name: "বাজার পাড়া",
      normalizedName: "বাজার পাড়া",
      createdByUid: OUTSIDER_UID,
      updatedByUid: OUTSIDER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Chief Admin can add/remove staff; Staff can manage students & areas but cannot escalate role or manage users", async () => {
  await bootstrapAdmin();
  const adminDb = verifiedAuth(ADMIN_UID, ADMIN_EMAIL);
  const staffDb = verifiedAuth(STAFF_UID, STAFF_EMAIL);
  const now = new Date(Date.now() - 2000);

  // Admin adds staff
  await assertSucceeds(
    adminDb.collection("authorized_users").doc(STAFF_EMAIL).set({
      email: STAFF_EMAIL,
      displayName: "ভর্তি কর্মকর্তা",
      role: "STAFF",
      uid: "",
      addedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Staff links their UID on sign-in
  await assertSucceeds(
    staffDb.collection("authorized_users").doc(STAFF_EMAIL).update({
      uid: STAFF_UID,
      displayName: "ভর্তি কর্মকর্তা",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Staff cannot escalate role or list all users or delete admin
  await assertFails(
    staffDb.collection("authorized_users").doc(STAFF_EMAIL).update({
      role: "CHIEF_ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(staffDb.collection("authorized_users").get());
  await assertFails(staffDb.collection("authorized_users").doc(ADMIN_EMAIL).delete());

  // Staff creates and updates an area (no @DocumentId 'id' field)
  await assertSucceeds(
    staffDb.collection("areas").doc("area_bazar").set({
      name: "বাজার পাড়া",
      normalizedName: "বাজার পাড়া",
      createdByUid: STAFF_UID,
      updatedByUid: STAFF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost 'id' field
  await assertFails(
    staffDb.collection("areas").doc("area_ghost").set({
      id: "area_ghost",
      name: "স্কুল পাড়া",
      normalizedName: "স্কুল পাড়া",
      createdByUid: STAFF_UID,
      updatedByUid: STAFF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Staff creates, lists, updates, and deletes a student (including studentClass)
  await assertSucceeds(
    staffDb.collection("students").doc("student_1").set({
      studentName: "তানভীর আহমেদ",
      studentClass: "পঞ্চম শ্রেণী",
      fatherName: "রফিকুল ইসলাম",
      motherName: "সালমা বেগম",
      areaId: "area_bazar",
      areaName: "বাজার পাড়া",
      mobileNumber: "01711223344",
      admissionChance: "CONFIRMED",
      createdByUid: STAFF_UID,
      updatedByUid: STAFF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject missing or blank studentClass
  await assertFails(
    staffDb.collection("students").doc("student_missing_class").set({
      studentName: "অন্য শিক্ষার্থী",
      studentClass: "",
      fatherName: "করিম উদ্দিন",
      motherName: "রহিমা বেগম",
      areaId: "area_bazar",
      areaName: "বাজার পাড়া",
      mobileNumber: "01711223355",
      admissionChance: "CONFIRMED",
      createdByUid: STAFF_UID,
      updatedByUid: STAFF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(staffDb.collection("students").get());
  await assertSucceeds(
    staffDb.collection("students").where("createdAt", ">", new Date(Date.now() - 60000)).get()
  );

  // Partial update preserving createdAt/createdByUid (updating class & chance)
  await assertSucceeds(
    staffDb.collection("students").doc("student_1").update({
      studentClass: "ষষ্ঠ শ্রেণী",
      admissionChance: "CONSIDERING",
      updatedByUid: STAFF_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Another student can share the exact same mobileNumber (e.g., siblings)
  await assertSucceeds(
    staffDb.collection("students").doc("student_sibling").set({
      studentName: "তাসনিম আহমেদ",
      studentClass: "তৃতীয় শ্রেণী",
      fatherName: "রফিকুল ইসলাম",
      motherName: "সালমা বেগম",
      areaId: "area_bazar",
      areaName: "বাজার পাড়া",
      mobileNumber: "01711223344",
      admissionChance: "CONFIRMED",
      createdByUid: STAFF_UID,
      updatedByUid: STAFF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student can be created and updated without a mobileNumber (empty string)
  await assertSucceeds(
    staffDb.collection("students").doc("student_no_phone").set({
      studentName: "মাহমুদুল হাসান",
      studentClass: "চতুর্থ শ্রেণী",
      fatherName: "আব্দুল করিম",
      motherName: "নাজমা বেগম",
      areaId: "area_bazar",
      areaName: "বাজার পাড়া",
      mobileNumber: "",
      admissionChance: "NOT_SURE",
      createdByUid: STAFF_UID,
      updatedByUid: STAFF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    staffDb.collection("students").doc("student_1").update({
      mobileNumber: "",
      updatedByUid: STAFF_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject short non-empty mobileNumber (1..5 chars)
  await assertFails(
    staffDb.collection("students").doc("student_bad_phone").set({
      studentName: "অন্য শিক্ষার্থী",
      studentClass: "পঞ্চম শ্রেণী",
      fatherName: "করিম উদ্দিন",
      motherName: "রহিমা বেগম",
      areaId: "area_bazar",
      areaName: "বাজার পাড়া",
      mobileNumber: "123",
      admissionChance: "CONFIRMED",
      createdByUid: STAFF_UID,
      updatedByUid: STAFF_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject immutable createdAt tamper or future timestamp
  await assertFails(
    staffDb.collection("students").doc("student_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedByUid: STAFF_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    staffDb.collection("students").doc("student_1").update({
      admissionChance: "INVALID_STATUS",
      updatedByUid: STAFF_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Chief Admin removes staff, and cannot delete themselves
  await assertFails(adminDb.collection("authorized_users").doc(ADMIN_EMAIL).delete());
  await assertSucceeds(adminDb.collection("authorized_users").doc(STAFF_EMAIL).delete());

  // Chief Admin can also remove a mixed-case manual entry
  await adminDb.collection("authorized_users").doc("LegacyUser@Gmail.com").set({
    email: "LegacyUser@Gmail.com",
    displayName: "Legacy",
    role: "STAFF",
    uid: "",
    addedByUid: ADMIN_UID,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }).catch(() => {});
  await assertSucceeds(
    testEnv.withSecurityRulesDisabled(async (ctx) => {
      await ctx.firestore().collection("authorized_users").doc("LegacyUser@Gmail.com").set({
        email: "LegacyUser@Gmail.com",
        displayName: "Legacy",
      });
    })
  );
  await assertSucceeds(adminDb.collection("authorized_users").doc("LegacyUser@Gmail.com").delete());

  // Removed staff immediately loses access
  await assertFails(staffDb.collection("students").get());
});
