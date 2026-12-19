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

const past = () => new Date(Date.now() - 5000);
const recent = () => new Date(Date.now() - 1000);
const future = () => new Date(Date.now() + 60000);

function validProfile(uid) {
  const ts = past();
  return {
    userId: uid,
    displayName: "Operator One",
    email: "operator@example.com",
    role: "operator",
    selectedModel: "gemini-4-hydrogen",
    safetyLevel: "BALANCED",
    emergencyStop: false,
    rateLimitPerMin: 20,
    darkAccent: "CYAN",
    notificationsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTask(uid, status = "PENDING") {
  const ts = past();
  return {
    userId: uid,
    command: "Audit API latency across edge nodes",
    title: "Edge Latency Audit",
    agentName: "SENTINEL",
    agentId: "agent_1",
    status,
    riskLevel: "LOW",
    progress: 0,
    planSteps: ["Collect telemetry", "Summarize anomalies"],
    logs: ["[INIT] Task queued"],
    resultSummary: "",
    modelUsed: "gemini-4-hydrogen",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("agents").doc("a1").get()
  );
});

test("User profile enforces owner isolation, role lock, and valid partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Cannot self-assign admin role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile(ALICE_UID),
      role: "admin",
    })
  );

  // Valid create
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  // Bob cannot read or update Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      emergencyStop: true,
      updatedAt: recent(),
    })
  );

  // Cannot escalate role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: recent(),
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      safetyLevel: "STRICT",
      emergencyStop: true,
      updatedAt: recent(),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      emergencyStop: false,
      updatedAt: future(),
    })
  );
});

test("Tasks support owner CRUD, reject @DocumentId field, and block cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set(validTask(ALICE_UID))
  );

  // Reject ghost/id field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_2").set({
      ...validTask(ALICE_UID),
      id: "task_2",
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      status: "RUNNING",
      progress: 45,
      logs: ["[INIT] Task queued", "[STEP 1] Collecting telemetry"],
      updatedAt: recent(),
    })
  );

  // Immutable createdAt cannot be altered
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      createdAt: recent(),
      updatedAt: recent(),
    })
  );

  // Owner list succeeds on empty and populated subcollection
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").get());
});

test("Approvals enforce terminal state locking once APPROVED or REJECTED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("approvals").doc("appr_1").set({
      userId: ALICE_UID,
      taskId: "task_1",
      taskTitle: "Prod Config Rollout",
      actionDescription: "Apply zero-downtime edge policy",
      agentName: "APEX",
      riskLevel: "HIGH",
      scopeRequested: "deploy:edge-config",
      status: "PENDING",
      decisionNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Transition PENDING -> APPROVED succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("approvals").doc("appr_1").update({
      status: "APPROVED",
      decisionNote: "Verified rollback plan",
      updatedAt: recent(),
    })
  );

  // Terminal state lock: APPROVED -> REJECTED must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("approvals").doc("appr_1").update({
      status: "REJECTED",
      decisionNote: "Changed mind",
      updatedAt: recent(),
    })
  );
});

test("Audit logs are append-only (no client updates)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("log_1").set({
      userId: ALICE_UID,
      actor: "Operator",
      action: "EMERGENCY_STOP",
      target: "global",
      detail: "Paused active agents",
      createdAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("log_1").update({
      action: "TAMPERED",
    })
  );
});
