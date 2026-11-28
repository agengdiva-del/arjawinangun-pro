const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mandor_01";
const BOB_UID = "bob_mandor_02";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/workers`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/schedules`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/progress_logs`).get());

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/projects`).doc("proj_1").set({
      userId: ALICE_UID,
      name: "Renovasi Toko",
      status: "ACTIVE",
      progressPercent: 10,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/projects/proj_1`).set({
      userId: ALICE_UID,
      name: "Rumah Arjawinangun",
      status: "ACTIVE",
      progressPercent: 25,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
    await db.doc(`users/${ALICE_UID}/workers/work_1`).set({
      userId: ALICE_UID,
      name: "Kang Tarjo",
      specialty: "TUKANG_BATU",
      dailyWage: 150000,
      workerStatus: "ON_SITE",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/projects/proj_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      progressPercent: 90,
      status: "ACTIVE",
      updatedAt: pastDate(),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/workers/work_1`).delete());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_2`).set({
      userId: ALICE_UID,
      name: "Spoofed",
      status: "ACTIVE",
      progressPercent: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Project create, partial update, terminal state locking, and validation guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projRef = aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`);

  // Valid create matching Kotlin map
  await assertSucceeds(
    projRef.set({
      userId: ALICE_UID,
      name: "Ruko Jl. Pahlawan",
      location: "Arjawinangun, Cirebon",
      clientName: "H. Syarif",
      status: "ACTIVE",
      progressPercent: 15,
      targetDate: "2026-12-30",
      notes: "Tahap pondasi dan sloof",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Valid partial progress update
  await assertSucceeds(
    projRef.update({
      progressPercent: 45,
      status: "ACTIVE",
      updatedAt: pastDate(3000),
    })
  );

  // Reject ghost field
  await assertFails(
    projRef.update({
      progressPercent: 50,
      status: "ACTIVE",
      isVerified: true,
      updatedAt: pastDate(2000),
    })
  );

  // Reject @DocumentId "id" key in create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_bad`).set({
      id: "proj_bad",
      userId: ALICE_UID,
      name: "Proyek Bad",
      status: "ACTIVE",
      progressPercent: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Reject out-of-range progress and future timestamp
  await assertFails(
    projRef.update({
      progressPercent: 105,
      status: "ACTIVE",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_future`).set({
      userId: ALICE_UID,
      name: "Future",
      status: "PLANNING",
      progressPercent: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject createdAt tampering
  await assertFails(
    projRef.update({
      progressPercent: 60,
      status: "ACTIVE",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Mark COMPLETED -> succeeds, then subsequent update fails (Terminal State Locking)
  await assertSucceeds(
    projRef.update({
      progressPercent: 100,
      status: "COMPLETED",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    projRef.update({
      progressPercent: 80,
      status: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );
});

test("Worker CRUD and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const workerRef = aliceDb.doc(`users/${ALICE_UID}/workers/worker_1`);

  await assertSucceeds(
    workerRef.set({
      userId: ALICE_UID,
      name: "Mang Udin",
      specialty: "TUKANG_BATU",
      phone: "08123456789",
      dailyWage: 165000,
      workerStatus: "AVAILABLE",
      assignedProjectId: "",
      assignedProjectName: "",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  await assertSucceeds(
    workerRef.update({
      workerStatus: "ON_SITE",
      assignedProjectId: "proj_1",
      assignedProjectName: "Ruko Jl. Pahlawan",
      updatedAt: pastDate(2000),
    })
  );

  // Invalid specialty rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/workers/worker_2`).set({
      userId: ALICE_UID,
      name: "Invalid",
      specialty: "ARCHITECT",
      dailyWage: 150000,
      workerStatus: "AVAILABLE",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // List query matching Kotlin repository succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/workers`).get());
});

test("Schedule requires existing project & worker, supports attendance updates, locks SELESAI", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Orphan schedule without project/worker must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/schedules/sched_orphan`).set({
      userId: ALICE_UID,
      projectId: "missing_proj",
      projectName: "Missing",
      workerId: "missing_worker",
      workerName: "Missing",
      workerSpecialty: "KENEK",
      workDate: "2026-11-28",
      shiftLabel: "PAGI_SORE",
      taskTitle: "Pasang Bata",
      attendanceStatus: "SCHEDULED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Create valid project & worker first
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_a`).set({
      userId: ALICE_UID,
      name: "Gudang Arjawinangun",
      status: "ACTIVE",
      progressPercent: 20,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/workers/worker_a`).set({
      userId: ALICE_UID,
      name: "Kang Dedi",
      specialty: "TUKANG_BESI",
      dailyWage: 175000,
      workerStatus: "ON_SITE",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  const schedRef = aliceDb.doc(`users/${ALICE_UID}/schedules/sched_1`);
  await assertSucceeds(
    schedRef.set({
      userId: ALICE_UID,
      projectId: "proj_a",
      projectName: "Gudang Arjawinangun",
      workerId: "worker_a",
      workerName: "Kang Dedi",
      workerSpecialty: "TUKANG_BESI",
      workDate: "2026-11-28",
      shiftLabel: "PAGI_SORE",
      taskTitle: "Rangkai Besi Kolom Utama",
      attendanceStatus: "SCHEDULED",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Invalid date format rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/schedules/sched_bad_date`).set({
      userId: ALICE_UID,
      projectId: "proj_a",
      projectName: "Gudang Arjawinangun",
      workerId: "worker_a",
      workerName: "Kang Dedi",
      workerSpecialty: "TUKANG_BESI",
      workDate: "28-11-2026",
      shiftLabel: "PAGI_SORE",
      taskTitle: "Bad date",
      attendanceStatus: "SCHEDULED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Attendance transition SCHEDULED -> HADIR -> SELESAI
  await assertSucceeds(
    schedRef.update({
      attendanceStatus: "HADIR",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    schedRef.update({
      attendanceStatus: "SELESAI",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state locking prevents updating after SELESAI
  await assertFails(
    schedRef.update({
      attendanceStatus: "HADIR",
      updatedAt: pastDate(500),
    })
  );
});

test("ProgressLog creation checks project existence and atomic batch updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Orphan log fails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/progress_logs/log_orphan`).set({
      userId: ALICE_UID,
      projectId: "nonexistent",
      projectName: "None",
      title: "Cor Dak",
      description: "Selesai",
      authorName: "Mandor",
      progressAfter: 40,
      workerCount: 5,
      milestoneTag: "STRUKTUR",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_b`).set({
      userId: ALICE_UID,
      name: "Klinik Arjawinangun",
      status: "ACTIVE",
      progressPercent: 30,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  const batch = aliceDb.batch();
  batch.set(aliceDb.doc(`users/${ALICE_UID}/progress_logs/log_1`), {
    userId: ALICE_UID,
    projectId: "proj_b",
    projectName: "Klinik Arjawinangun",
    title: "Pengecoran Balok Lantai 2",
    description: "Sudah selesai 100% bagian depan",
    authorName: "Mandor Budi",
    progressAfter: 55,
    workerCount: 6,
    milestoneTag: "STRUKTUR",
    createdAt: pastDate(2000),
    updatedAt: pastDate(2000),
  });
  batch.update(aliceDb.doc(`users/${ALICE_UID}/projects/proj_b`), {
    progressPercent: 55,
    status: "ACTIVE",
    updatedAt: pastDate(2000),
  });
  await assertSucceeds(batch.commit());

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/progress_logs`).get());
});
