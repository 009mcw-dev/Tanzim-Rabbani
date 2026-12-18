const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_74njim";
const ADMIN_EMAIL = "74njimrabbany@gmail.com";
const ALICE_UID = "alice_member_1";
const BOB_UID = "bob_member_2";
const CHARLIE_UID = "charlie_pending_3";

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

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedAdminDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

async function seedApprovedMember(uid, fullName, area) {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(uid).set({
      userId: uid,
      fullName,
      email: `${uid}@example.com`,
      phone: "01711000000",
      wardOrArea: area,
      bloodGroup: "O+",
      role: "MEMBER",
      approvalStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members_directory").doc(uid).set({
      userId: uid,
      fullName,
      wardOrArea: area,
      bloodGroup: "O+",
      role: "MEMBER",
      approvalStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("members_directory").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(unauth.collection("sos_alerts").where("senderId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("emergency_reports").where("reporterId", "==", ALICE_UID).get());
});

test("Email spoofing attack without email_verified=true is rejected", async () => {
  await seedApprovedMember(ALICE_UID, "আলিফ রহমান", "দমদমা, পাঁচবিবি");
  const spoofed = spoofedAdminDb();
  await assertFails(spoofed.collection("users").doc(ALICE_UID).get());
  await assertFails(
    spoofed.collection("members_directory").doc(ALICE_UID).update({
      approvalStatus: "REJECTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Member registration enforces PENDING role=MEMBER and blocks self-approval or admin escalation", async () => {
  const now = new Date(Date.now() - 2000);
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Self-escalation to APPROVED or ADMIN must fail
  await assertFails(
    charlieDb.collection("members_directory").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      fullName: "চার্লি হাসান",
      wardOrArea: "বালিঘাটা, পাঁচবিবি",
      bloodGroup: "A+",
      role: "MEMBER",
      approvalStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      fullName: "চার্লি হাসান",
      email: "charlie@example.com",
      phone: "01712345678",
      wardOrArea: "বালিঘাটা, পাঁচবিবি",
      bloodGroup: "A+",
      role: "ADMIN",
      approvalStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid PENDING MEMBER registration succeeds on both split collections
  await assertSucceeds(
    charlieDb.collection("users").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      fullName: "চার্লি হাসান",
      email: "charlie@example.com",
      phone: "01712345678",
      wardOrArea: "বালিঘাটা, পাঁচবিবি",
      bloodGroup: "A+",
      role: "MEMBER",
      approvalStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    charlieDb.collection("members_directory").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      fullName: "চার্লি হাসান",
      wardOrArea: "বালিঘাটা, পাঁচবিবি",
      bloodGroup: "A+",
      role: "MEMBER",
      approvalStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pending member cannot approve themselves via update
  await assertFails(
    charlieDb.collection("members_directory").doc(CHARLIE_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified Admin can approve member
  const admin = adminDb();
  await assertSucceeds(
    admin.collection("members_directory").doc(CHARLIE_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    admin.collection("users").doc(CHARLIE_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("PII isolation: non-owner cannot read another user's private /users doc, but can list approved /members_directory", async () => {
  await seedApprovedMember(ALICE_UID, "রফিকুল ইসলাম", "পাঁচবিবি বাজার");
  await seedApprovedMember(BOB_UID, "তানজিনা আক্তার", "আয়মা রসুলপুর");

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Approved members query matches rule
  await assertSucceeds(
    aliceDb.collection("members_directory").where("approvalStatus", "==", "APPROVED").get()
  );
  // Unfiltered directory list rejected for non-admin
  await assertFails(aliceDb.collection("members_directory").get());
});

test("SOS alert creation, atomic recipient acknowledgment, and resolution", async () => {
  await seedApprovedMember(ALICE_UID, "রফিকুল ইসলাম", "পাঁচবিবি বাজার");
  await seedApprovedMember(BOB_UID, "তানজিনা আক্তার", "আয়মা রসুলপুর");

  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Pending user cannot create SOS alert
  const pendingDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertFails(
    pendingDb.collection("sos_alerts").doc("sos_unapproved").set({
      senderId: CHARLIE_UID,
      senderName: "চার্লি",
      senderArea: "পাঁচবিবি",
      message: "জরুরি সাহায্য প্রয়োজন",
      status: "ACTIVE",
      targetMemberIds: [BOB_UID],
      targetMemberNames: ["তানজিনা আক্তার"],
      recipientCount: 1,
      acknowledgedCount: 0,
      pushDispatchStatus: "FIRESTORE_ACTIVE_FCM_REQUIRES_SETUP",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Approved member Alice creates SOS alert targeting Bob
  await assertSucceeds(
    aliceDb.collection("sos_alerts").doc("sos_1").set({
      senderId: ALICE_UID,
      senderName: "রফিকুল ইসলাম",
      senderArea: "পাঁচবিবি বাজার",
      message: "দ্রুত জরুরি সাহায্য প্রয়োজন!",
      status: "ACTIVE",
      targetMemberIds: [BOB_UID],
      targetMemberNames: ["তানজিনা আক্তার"],
      recipientCount: 1,
      acknowledgedCount: 0,
      pushDispatchStatus: "FIRESTORE_ACTIVE_FCM_REQUIRES_SETUP",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob queries incoming alerts using array-contains
  await assertSucceeds(
    bobDb.collection("sos_alerts").where("targetMemberIds", "array-contains", BOB_UID).get()
  );

  // Bob acknowledges atomically with WriteBatch (receipt + increment count)
  const batch = bobDb.batch();
  const ackTime = new Date(Date.now() - 1000);
  batch.set(
    bobDb.collection("sos_alerts").doc("sos_1").collection("acknowledgments").doc(BOB_UID),
    {
      alertId: "sos_1",
      senderId: ALICE_UID,
      memberId: BOB_UID,
      memberName: "তানজিনা আক্তার",
      memberArea: "আয়মা রসুলপুর",
      acknowledgedAt: ackTime,
    }
  );
  batch.update(bobDb.collection("sos_alerts").doc("sos_1"), {
    acknowledgedCount: 1,
    updatedAt: ackTime,
  });
  await assertSucceeds(batch.commit());

  // Alice (sender) resolves alert
  await assertSucceeds(
    aliceDb.collection("sos_alerts").doc("sos_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot re-acknowledge a RESOLVED alert
  await assertFails(
    bobDb.collection("sos_alerts").doc("sos_1").update({
      acknowledgedCount: 2,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Emergency reports: approved member creates PENDING report, Admin lists and updates status", async () => {
  await seedApprovedMember(ALICE_UID, "রফিকুল ইসলাম", "পাঁচবিবি বাজার");
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = adminDb();

  await assertSucceeds(
    aliceDb.collection("emergency_reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      reporterName: "রফিকুল ইসলাম",
      reporterArea: "পাঁচবিবি বাজার",
      category: "BLOOD_NEED",
      title: "জরুরি AB+ রক্তের প্রয়োজন",
      description: "পাঁচবিবি স্বাস্থ্য কমপ্লেক্সে রোগীর জন্য ২ ব্যাগ রক্ত প্রয়োজন।",
      contactPhone: "01711000000",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot read Bob's reports or unfiltered reports
  await assertFails(aliceDb.collection("emergency_reports").get());
  await assertSucceeds(
    aliceDb.collection("emergency_reports").where("reporterId", "==", ALICE_UID).get()
  );

  // Bob cannot update Alice's report
  await assertFails(
    bobDb.collection("emergency_reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can list all reports and update status + adminNote
  await assertSucceeds(admin.collection("emergency_reports").get());
  await assertSucceeds(
    admin.collection("emergency_reports").doc("rep_1").update({
      status: "IN_REVIEW",
      adminNote: "স্বেচ্ছাসেবক দল পাঠানো হয়েছে",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
