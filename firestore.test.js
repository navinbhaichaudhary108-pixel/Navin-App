import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import { test, before, after, beforeEach } from "node:test";

const require = createRequire(import.meta.url);

function loadRulesTesting() {
  try {
    return require("@firebase/rules-unit-testing");
  } catch {
    return require("/usr/local/lib/node_modules/@firebase/rules-unit-testing");
  }
}

function loadFirestore() {
  try {
    return require("firebase/firestore");
  } catch {
    return require("/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/firestore");
  }
}

const { initializeTestEnvironment, assertSucceeds, assertFails } = loadRulesTesting();
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  getDocs,
  serverTimestamp,
} = loadFirestore();

const PROJECT_ID = "gen-lang-client-0723610240";
const DATABASE_ID = "ai-studio-android-navinapp-d4c0d175-ed2f-4dc8-9ea5-628d20027f86";

let testEnv;

before(async () => {
  const rules = readFileSync("firestore.rules", "utf8");
  const hostPort = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      host: hostPort[0],
      port: Number(hostPort[1] || 8085),
      rules,
    },
  });
});

after(async () => {
  await testEnv?.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function validSession(userId, overrides = {}) {
  return {
    userId,
    title: "Indian Constitution Session",
    examTrack: "gpsc_1_2",
    preferredLanguage: "gu",
    status: "active",
    messageCount: 1,
    lastMessagePreview: "Explain Indian Constitution",
    messages: ['{"role":"user","text":"Explain Indian Constitution"}'],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function validTask(userId, overrides = {}) {
  return {
    userId,
    sessionId: "sess_001",
    agentId: "tutor_agent",
    status: "queued",
    executionMode: "parallel",
    intent: "explain_concept",
    inputSummary: "Explain Indian Constitution",
    outputSummary: "",
    errorMessage: "",
    retryCount: 0,
    durationMs: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function validMemory(userId, overrides = {}) {
  return {
    userId,
    memoryType: "recent_topic",
    key: "polity_constitution",
    value: "Studying Fundamental Rights and DPSP",
    examTrack: "gpsc_1_2",
    language: "gu",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function validLog(userId, overrides = {}) {
  return {
    userId,
    sessionId: "sess_001",
    intent: "explain_concept",
    selectedAgents: ["tutor_agent", "research_agent"],
    detectedLanguage: "en",
    responseLanguage: "gu",
    modelUsed: "gemini-4-hydrogen",
    fallbackUsed: false,
    verificationPassed: true,
    verificationWarnings: [],
    totalDurationMs: 1240,
    status: "success",
    errorSummary: "",
    createdAt: serverTimestamp(),
    ...overrides,
  };
}

test("unauthenticated access is denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(unauthDb, "users/alice/agent_sessions/s1")));
  await assertFails(setDoc(doc(unauthDb, "users/alice/agent_sessions/s1"), validSession("alice")));
  await assertFails(getDocs(collection(unauthDb, "users/alice/student_memory")));
  await assertFails(getDoc(doc(unauthDb, "public/test")));
});

test("owner can CRUD own agent_sessions; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  const ref = doc(aliceDb, "users/alice/agent_sessions/sess_001");

  await assertSucceeds(setDoc(ref, validSession("alice")));
  await assertSucceeds(getDoc(ref));
  await assertSucceeds(
    updateDoc(ref, {
      title: "Updated Polity Session",
      messageCount: 2,
      lastMessagePreview: "Follow-up",
      updatedAt: serverTimestamp(),
    })
  );

  // Cross-user isolation
  const bobRef = doc(bobDb, "users/alice/agent_sessions/sess_001");
  await assertFails(getDoc(bobRef));
  await assertFails(updateDoc(bobRef, { title: "Hacked", updatedAt: serverTimestamp() }));
  await assertFails(deleteDoc(bobRef));
  await assertFails(setDoc(doc(bobDb, "users/alice/agent_sessions/sess_evil"), validSession("alice")));

  // Invalid update changing immutable userId
  await assertFails(updateDoc(ref, { userId: "bob", updatedAt: serverTimestamp() }));
  // Invalid extra field
  await assertFails(setDoc(doc(aliceDb, "users/alice/agent_sessions/sess_bad"), validSession("alice", { extra: 1 })));
  await assertSucceeds(deleteDoc(ref));
});

test("agent_tasks enforces valid specialist IDs and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const taskRef = doc(aliceDb, "users/alice/agent_tasks/task_001");

  await assertFails(setDoc(doc(aliceDb, "users/alice/agent_tasks/bad_agent"), validTask("alice", { agentId: "fake_agent" })));
  await assertSucceeds(setDoc(taskRef, validTask("alice")));
  await assertSucceeds(
    updateDoc(taskRef, {
      status: "completed",
      outputSummary: "Explained core articles.",
      durationMs: 950,
      updatedAt: serverTimestamp(),
    })
  );
  // Terminal status locked
  await assertFails(
    updateDoc(taskRef, {
      status: "running",
      outputSummary: "Overwrite attempt",
      updatedAt: serverTimestamp(),
    })
  );
});

test("student_memory isolates users and preserves immutable key/memoryType", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  const memRef = doc(aliceDb, "users/alice/student_memory/mem_001");

  await assertSucceeds(setDoc(memRef, validMemory("alice")));
  await assertSucceeds(
    updateDoc(memRef, {
      value: "Revised DPSP Articles 36-51",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(updateDoc(memRef, { key: "changed_key", updatedAt: serverTimestamp() }));
  await assertFails(getDoc(doc(bobDb, "users/alice/student_memory/mem_001")));
});

test("agent_execution_logs are append-only and isolated per user", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  const logRef = doc(aliceDb, "users/alice/agent_execution_logs/log_001");

  await assertSucceeds(setDoc(logRef, validLog("alice")));
  await assertFails(updateDoc(logRef, { status: "failed" }));
  await assertFails(getDoc(doc(bobDb, "users/alice/agent_execution_logs/log_001")));
  await assertFails(setDoc(doc(aliceDb, "users/alice/agent_execution_logs/log_bad"), validLog("alice", { status: "bogus" })));
  await assertSucceeds(deleteDoc(logRef));
});
