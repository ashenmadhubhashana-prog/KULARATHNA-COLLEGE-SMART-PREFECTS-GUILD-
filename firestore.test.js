const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "ashenmadhubhashana@gmail.com";
const ADMIN_UID = "admin_uid_001";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const SCHOOL_SCOPE = "KCSPB_AMBALANGODA";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 2000);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("prefects").where("schoolScope", "==", SCHOOL_SCOPE).get());
  await assertFails(db.collection("complaints").get());
  await assertFails(
    db.collection("auditLogs").doc("log_1").set({
      actorUid: ALICE_UID,
      action: "TEST",
      targetPath: "/x",
      details: "No auth",
      createdAt: nowPast(),
    })
  );
});

test("Role escalation blocked: non-admin cannot create SUPER_ADMIN or spoof unverified email", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const ts = nowPast();

  // Unverified spoofed email must NOT pass isBootstrapAdmin()
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Spoofer",
      email: ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      requestedPortal: "ADMIN_PORTAL",
      accountStatus: "ACTIVE",
      verified: true,
      language: "en",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Legitimate default student profile creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Kavindu Perera",
      role: "GENERAL_STUDENT",
      requestedPortal: "PREFECT_PORTAL",
      accountStatus: "PENDING_VERIFICATION",
      verified: false,
      language: "si",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-promotion via update must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMINISTRATOR",
      verified: true,
      updatedAt: nowPast(),
    })
  );

  // Safe preference update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      updatedAt: nowPast(),
    })
  );
});

test("Verified bootstrap admin can create SUPER_ADMIN profile and review approvals", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "School Admin",
      email: ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      requestedPortal: "ADMIN_PORTAL",
      accountStatus: "ACTIVE",
      verified: true,
      language: "en",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice prepares an advisory AI approval request (must start PENDING)
  await assertSucceeds(
    aliceDb.collection("approvalRequests").doc("apr_1").set({
      requesterUid: ALICE_UID,
      source: "KC_SMART_AI",
      category: "MERIT_PROPOSAL",
      summary: "Suggest +5 merit for duty",
      details: "Prepared by KC Smart AI for human admin review.",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot self-approve
  await assertFails(
    aliceDb.collection("approvalRequests").doc("apr_1").update({
      status: "APPROVED",
      updatedAt: nowPast(),
    })
  );

  // Admin can approve
  await assertSucceeds(
    adminDb.collection("approvalRequests").doc("apr_1").update({
      status: "APPROVED",
      reviewerUid: ADMIN_UID,
      decisionReason: "Verified by duty teacher",
      updatedAt: nowPast(),
    })
  );
});

test("Prefect, attendance, and merit payloads match Kotlin maps & enforce bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  // Valid prefect creation (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("prefects").doc("pref_001").set({
      ownerUid: ALICE_UID,
      schoolScope: SCHOOL_SCOPE,
      fullName: "Nethmi Silva",
      admissionNumber: "KC2024-01",
      gradeClass: "13-A",
      positionEn: "Head Prefect",
      positionSi: "ප්‍රධාන ශිෂ්‍ය නායක",
      term: "2026",
      activeState: "ACTIVE",
      opaqueQrToken: "kcspb_pref_001_token",
      nfcTagId: "04A2B1C9",
      meritTotal: 0,
      demeritTotal: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost/extra `id` key
  await assertFails(
    aliceDb.collection("prefects").doc("pref_002").set({
      id: "pref_002",
      ownerUid: ALICE_UID,
      schoolScope: SCHOOL_SCOPE,
      fullName: "Ghost Field",
      admissionNumber: "KC2024-02",
      gradeClass: "12-B",
      positionEn: "Senior Prefect",
      positionSi: "ජ්‍යෙෂ්ඨ ශිෂ්‍ය නායක",
      term: "2026",
      activeState: "ACTIVE",
      opaqueQrToken: "kcspb_pref_002_token",
      meritTotal: 0,
      demeritTotal: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered school-scope query succeeds; unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("prefects").where("schoolScope", "==", SCHOOL_SCOPE).get()
  );
  await assertFails(aliceDb.collection("prefects").get());

  // Valid attendance via NFC
  await assertSucceeds(
    aliceDb.collection("attendance").doc("2026-12-29_pref_001_PREFECT").set({
      recordedBy: ALICE_UID,
      schoolScope: SCHOOL_SCOPE,
      targetId: "pref_001",
      targetName: "Nethmi Silva",
      targetType: "PREFECT",
      mode: "PREFECT",
      method: "NFC",
      status: "PRESENT",
      dateKey: "2026-12-29",
      timeLabel: "07:15 AM",
      syncSource: "ONLINE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("meritRecords").doc("mer_future").set({
      awardingOfficerUid: ALICE_UID,
      schoolScope: SCHOOL_SCOPE,
      targetId: "pref_001",
      targetName: "Nethmi Silva",
      kind: "MERIT",
      points: 5,
      reason: "Morning gate leadership",
      status: "PENDING",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Complaints strictly isolated to reporter and verified admin; audit logs immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("complaints").doc("cmp_1").set({
      reporterUid: ALICE_UID,
      category: "Welfare",
      subject: "Canteen queue safety",
      details: "Need extra prefect supervision during interval.",
      confidential: true,
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's confidential complaint
  await assertFails(bobDb.collection("complaints").doc("cmp_1").get());
  await assertFails(bobDb.collection("complaints").get());

  // Reporter and admin can read
  await assertSucceeds(aliceDb.collection("complaints").where("reporterUid", "==", ALICE_UID).get());
  await assertSucceeds(adminDb.collection("complaints").doc("cmp_1").get());

  // Audit log append succeeds; update & delete strictly forbidden even for admin
  await assertSucceeds(
    aliceDb.collection("auditLogs").doc("aud_1").set({
      actorUid: ALICE_UID,
      action: "COMPLAINT_SUBMITTED",
      targetPath: "complaints/cmp_1",
      details: "Confidential welfare item opened.",
      createdAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("auditLogs").doc("aud_1").update({ details: "tampered" })
  );
  await assertFails(adminDb.collection("auditLogs").doc("aud_1").delete());
});

test("School Information box enforces verification gating; AI requests & feedback enforce admin approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = nowPast();

  // Non-admin cannot self-mark school info as VERIFIED
  await assertFails(
    aliceDb.collection("schoolInformation").doc("info_1").set({
      authorUid: ALICE_UID,
      schoolScope: SCHOOL_SCOPE,
      category: "History",
      titleEn: "College History",
      contentEn: "Founded in Ambalangoda.",
      verificationStatus: "VERIFIED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-admin submits UNVERIFIED school info; Admin can submit VERIFIED
  await assertSucceeds(
    aliceDb.collection("schoolInformation").doc("info_1").set({
      authorUid: ALICE_UID,
      schoolScope: SCHOOL_SCOPE,
      category: "History",
      titleEn: "College History",
      titleSi: "විද්‍යාලයේ ඉතිහාසය",
      contentEn: "G/P.DE S. Kularathna College, Ambalangoda.",
      contentSi: "ගා/පී. ද. එස්. කුලරත්න විද්‍යාලය, අම්බලන්ගොඩ.",
      verificationStatus: "UNVERIFIED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("schoolInformation").where("schoolScope", "==", SCHOOL_SCOPE).get()
  );

  // Teacher AI service request must start PENDING & DISABLED
  await assertFails(
    aliceDb.collection("aiServiceRequests").doc("sr_bad").set({
      requesterUid: ALICE_UID,
      requesterName: "Teacher A",
      serviceName: "Auto Grading",
      description: "Grade essays automatically.",
      approvalStatus: "APPROVED",
      activationStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("aiServiceRequests").doc("sr_1").set({
      requesterUid: ALICE_UID,
      requesterName: "Teacher A",
      serviceName: "Assembly Draft Helper",
      description: "Helps draft weekly bilingual assembly announcements.",
      approvalStatus: "PENDING",
      activationStatus: "DISABLED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can approve and activate
  await assertSucceeds(
    adminDb.collection("aiServiceRequests").doc("sr_1").update({
      approvalStatus: "APPROVED",
      activationStatus: "ACTIVE",
      reviewerUid: ADMIN_UID,
      updatedAt: nowPast(),
    })
  );

  // AI Feedback isolated to reporter & admin
  await assertSucceeds(
    aliceDb.collection("aiFeedback").doc("fb_1").set({
      reporterUid: ALICE_UID,
      aiAnswerSnippet: "Wrong holiday date shown",
      issueNote: "Please update term calendar",
      sourceCategory: "UNVERIFIED",
      reviewStatus: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("aiFeedback").doc("fb_1").get());
  await assertSucceeds(adminDb.collection("aiFeedback").doc("fb_1").get());
});
