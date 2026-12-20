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

test("unauthenticated access denied across Phase 2 and Phase 3 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(unauthDb, "users/alice/agent_sessions/s1")));
  await assertFails(getDoc(doc(unauthDb, "users/alice/pyq_questions/q1")));
  await assertFails(getDoc(doc(unauthDb, "users/alice/current_affairs/c1")));
  await assertFails(getDoc(doc(unauthDb, "users/alice/mock_tests/m1")));
  await assertFails(getDoc(doc(unauthDb, "users/alice/test_attempts/a1")));
  await assertFails(getDoc(doc(unauthDb, "users/alice/performance_reports/p1")));
  await assertFails(getDoc(doc(unauthDb, "users/alice/knowledge_documents/d1")));
  await assertFails(getDocs(collection(unauthDb, "users/alice/knowledge_chunks")));
});

test("Phase 2 sessions & tasks enforce isolation and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  await assertSucceeds(setDoc(doc(aliceDb, "users/alice/agent_sessions/s1"), validSession("alice")));
  await assertFails(getDoc(doc(bobDb, "users/alice/agent_sessions/s1")));

  const taskRef = doc(aliceDb, "users/alice/agent_tasks/t1");
  await assertSucceeds(setDoc(taskRef, validTask("alice")));
  await assertSucceeds(updateDoc(taskRef, { status: "completed", outputSummary: "OK", durationMs: 500, updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(taskRef, { status: "running", updatedAt: serverTimestamp() }));
});

test("PYQ sources & questions enforce originType immutability and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  await assertSucceeds(setDoc(doc(aliceDb, "users/alice/pyq_sources/src1"), {
    userId: "alice",
    title: "GPSC 2023 Prelims Paper",
    examTrack: "gpsc_1_2",
    year: 2023,
    documentId: "doc1",
    sourceRef: "uploaded_pdf:GPSC_2023.pdf",
    questionCount: 1,
    verifiedSource: true,
    createdAt: serverTimestamp(),
  }));
  await assertFails(updateDoc(doc(aliceDb, "users/alice/pyq_sources/src1"), { year: 2024 }));

  const qRef = doc(aliceDb, "users/alice/pyq_questions/q1");
  await assertSucceeds(setDoc(qRef, {
    userId: "alice",
    sourceId: "src1",
    examTrack: "gpsc_1_2",
    year: 2023,
    subject: "Polity",
    topic: "Fundamental Rights",
    questionText: "Which Article guarantees Right to Equality?",
    options: ["Art 12", "Art 14", "Art 19", "Art 21"],
    correctOption: "B",
    explanation: "Article 14.",
    originType: "verified_pyq",
    contentHash: "hash12345678",
    language: "en",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }));
  await assertFails(updateDoc(qRef, { originType: "model_question", updatedAt: serverTimestamp() }));
  await assertFails(getDoc(doc(bobDb, "users/alice/pyq_questions/q1")));
});

test("current_affairs and sources enforce grounded schema and cross-user deny", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  await assertSucceeds(setDoc(doc(aliceDb, "users/alice/current_affairs_sources/cs1"), {
    userId: "alice",
    title: "PIB India",
    url: "https://pib.gov.in/index.aspx",
    domain: "pib.gov.in",
    lastFetchedDate: "2026-12-20",
    itemCount: 1,
    createdAt: serverTimestamp(),
  }));
  const itemRef = doc(aliceDb, "users/alice/current_affairs/ca1");
  await assertSucceeds(setDoc(itemRef, {
    userId: "alice",
    title: "Gujarat Renewable Energy Update",
    summary: "Summary of renewable energy developments relevant to GPSC exam.",
    category: "gujarat",
    region: "Gujarat",
    examTrack: "gpsc_1_2",
    language: "en",
    publishedDate: "2026-12-20",
    sourceUrl: "https://pib.gov.in/example",
    sourceTitle: "PIB India",
    outdated: false,
    staticGkLinks: ["Renewable Energy Mission"],
    contentHash: "cahash123456",
    verifiedGrounded: true,
    createdAt: serverTimestamp(),
  }));
  await assertSucceeds(updateDoc(itemRef, { outdated: true }));
  await assertFails(getDoc(doc(bobDb, "users/alice/current_affairs/ca1")));
});

test("mock_tests, test_attempts (terminal lock), test_answers, performance_reports", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();

  await assertSucceeds(setDoc(doc(aliceDb, "users/alice/mock_tests/mt1"), {
    userId: "alice",
    title: "GPSC 25-Q Mock",
    examTrack: "gpsc_1_2",
    questionCount: 25,
    difficulty: "medium",
    durationMinutes: 30,
    positiveMarks: 1,
    negativeMarks: 0.3,
    language: "en",
    questions: ['{"q":"Sample?"}'],
    status: "ready",
    createdAt: serverTimestamp(),
  }));

  const attRef = doc(aliceDb, "users/alice/test_attempts/att1");
  await assertSucceeds(setDoc(attRef, {
    userId: "alice",
    testId: "mt1",
    testTitle: "GPSC 25-Q Mock",
    examTrack: "gpsc_1_2",
    status: "in_progress",
    totalQuestions: 25,
    answeredCount: 0,
    correctCount: 0,
    wrongCount: 0,
    skippedCount: 25,
    rawScore: 0,
    maxScore: 25,
    accuracyPercent: 0,
    totalTimeSeconds: 0,
    startedAtMs: 1700000000000,
    completedAtMs: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }));
  await assertSucceeds(updateDoc(attRef, {
    status: "submitted",
    answeredCount: 20,
    correctCount: 15,
    wrongCount: 5,
    skippedCount: 5,
    rawScore: 13.5,
    accuracyPercent: 75,
    totalTimeSeconds: 1200,
    completedAtMs: 1700001200000,
    updatedAt: serverTimestamp(),
  }));
  // Terminal lock after submitted
  await assertFails(updateDoc(attRef, { rawScore: 25, updatedAt: serverTimestamp() }));

  await assertSucceeds(setDoc(doc(aliceDb, "users/alice/test_answers/ans1"), {
    userId: "alice",
    attemptId: "att1",
    testId: "mt1",
    questionIndex: 0,
    subject: "Polity",
    topic: "Articles",
    selectedOption: "B",
    correctOption: "B",
    resultStatus: "correct",
    timeSpentSeconds: 32,
    markedForReview: false,
    createdAt: serverTimestamp(),
  }));

  const repRef = doc(aliceDb, "users/alice/performance_reports/rep1");
  await assertSucceeds(setDoc(repRef, {
    userId: "alice",
    periodType: "overall",
    examTrack: "gpsc_1_2",
    attemptsAnalyzed: 1,
    overallAccuracy: 75,
    avgSecondsPerQuestion: 60,
    weakTopics: ["Economy"],
    strongTopics: ["Polity"],
    recommendedRevision: ["Revise Monetary Policy"],
    subjectBreakdown: ['{"subject":"Polity","accuracy":80}'],
    createdAt: serverTimestamp(),
  }));
  await assertFails(updateDoc(repRef, { overallAccuracy: 100 }));
  await assertFails(getDoc(doc(bobDb, "users/alice/performance_reports/rep1")));
});

test("knowledge_documents, chunks, and queries enforce isolation and append-only chunks/queries", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  const docRef = doc(aliceDb, "users/alice/knowledge_documents/doc1");
  await assertSucceeds(setDoc(docRef, {
    userId: "alice",
    title: "Laxmikanth Notes",
    fileName: "polity.pdf",
    subject: "Polity",
    topic: "Constitution",
    pageCount: 2,
    chunkCount: 2,
    fileSizeBytes: 51200,
    language: "en",
    processingStatus: "processing",
    errorMessage: "",
    contentHash: "pdfhash12345",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }));
  await assertSucceeds(updateDoc(docRef, { processingStatus: "processed", updatedAt: serverTimestamp() }));

  const chunkRef = doc(aliceDb, "users/alice/knowledge_chunks/ch1");
  await assertSucceeds(setDoc(chunkRef, {
    userId: "alice",
    documentId: "doc1",
    subject: "Polity",
    topic: "Constitution",
    pageNumber: 1,
    chunkIndex: 0,
    text: "Article 14 guarantees equality before the law.",
    language: "en",
    tokenEstimate: 8,
    createdAt: serverTimestamp(),
  }));
  await assertFails(updateDoc(chunkRef, { text: "Tampered" }));
  await assertFails(getDoc(doc(bobDb, "users/alice/knowledge_chunks/ch1")));

  const qryRef = doc(aliceDb, "users/alice/knowledge_queries/q1");
  await assertSucceeds(setDoc(qryRef, {
    userId: "alice",
    documentId: "doc1",
    query: "What is Article 14?",
    answer: "Equality before the law (Page 1).",
    citations: ["polity.pdf • p.1"],
    infoAvailable: true,
    language: "en",
    createdAt: serverTimestamp(),
  }));
  await assertFails(updateDoc(qryRef, { infoAvailable: false }));
  await assertSucceeds(deleteDoc(docRef));
});
