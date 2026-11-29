const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("players").doc(ALICE_UID).get());
  await assertFails(db.collection("groups").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("friends").get());
});

test("Player directory and lookups enforce ownership and block unfiltered list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Niko",
      friendCode: "FC1001",
      trophies: 0,
      masterLevel: 1,
      heroId: "NIKO",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("playerLookups").doc("code_FC1001").set({
      ownerUid: ALICE_UID,
      displayName: "Niko",
      friendCode: "FC1001",
      trophies: 0,
      masterLevel: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can get Alice's lookup doc by exact ID, but cannot list all lookups or mutate Alice's docs
  await assertSucceeds(bobDb.collection("playerLookups").doc("code_FC1001").get());
  await assertFails(bobDb.collection("playerLookups").get());
  await assertFails(bobDb.collection("players").get());
  await assertFails(bobDb.collection("players").doc(ALICE_UID).update({ trophies: 9999 }));
});

test("Friends and friendRequests enforce user isolation and valid status transitions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice sends friend request to Bob
  await assertSucceeds(
    aliceDb.collection("friendRequests").doc("req_1").set({
      fromUid: ALICE_UID,
      fromName: "Niko",
      fromFriendCode: "FC1001",
      fromTrophies: 0,
      toUid: BOB_UID,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot accept her own sent request; Bob can accept it
  await assertFails(
    aliceDb.collection("friendRequests").doc("req_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("friendRequests").doc("req_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered queries succeed, unfiltered list fails
  await assertSucceeds(bobDb.collection("friendRequests").where("toUid", "==", BOB_UID).get());
  await assertFails(bobDb.collection("friendRequests").get());

  // User-scoped friends list works only for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      friendUid: BOB_UID,
      displayName: "Bob",
      friendCode: "FC2002",
      connectionType: "LAN",
      trophies: 0,
      masterLevel: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("friends").get());
});

test("Groups and messages allow creation, join, and member chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("GRP001").set({
      name: "Tecnici TLC",
      groupCode: "GRP001",
      ownerUid: ALICE_UID,
      memberUids: [ALICE_UID],
      memberEntries: [`${ALICE_UID}|Niko|Глава|0`],
      memberCount: 1,
      warMedals: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered list fails, member-scoped list succeeds
  await assertFails(bobDb.collection("groups").get());
  await assertSucceeds(aliceDb.collection("groups").where("memberUids", "array-contains", ALICE_UID).get());

  // Bob joins by exact code
  await assertSucceeds(
    bobDb.collection("groups").doc("GRP001").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberEntries: [`${ALICE_UID}|Niko|Глава|0`, `${BOB_UID}|Bob|Участник|0`],
      memberCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob sends group message
  await assertSucceeds(
    bobDb.collection("groups").doc("GRP001").collection("messages").doc("msg_1").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      text: "Привет группе!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(
    aliceDb.collection("groups").doc("GRP001").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
});

test("Mission lobbies support co-op creation, waiting list query, join, and raid wave + ally sync", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("missionLobbies").doc("SIRTI1").set({
      lobbyCode: "SIRTI1",
      missionId: "ASSAULT_SIRTI",
      missionTitle: "Захват Сирти",
      hostUid: ALICE_UID,
      memberUids: [ALICE_UID],
      memberEntries: [`${ALICE_UID}|Niko|NIKO|1`],
      memberCount: 1,
      status: "WAITING",
      waveIndex: 0,
      bossHp: 6000,
      lastEvent: "Лобби создано",
      allyActionSeq: 0,
      allyLastAction: "",
      botActionSeq: 0,
      botLastAction: "",
      towersHp: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("missionLobbies").where("status", "==", "WAITING").get());
  await assertFails(bobDb.collection("missionLobbies").get());

  await assertSucceeds(
    bobDb.collection("missionLobbies").doc("SIRTI1").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberEntries: [`${ALICE_UID}|Niko|NIKO|1`, `${BOB_UID}|Bob|MARCO|1`],
      memberCount: 2,
      lastEvent: "Bob подключился к штурму!",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("missionLobbies").doc("SIRTI1").update({
      status: "IN_PROGRESS",
      waveIndex: 2,
      bossHp: 4200,
      lastEvent: "Прорвали Cantiere Nero!",
      botActionSeq: 1,
      botLastAction: "CABLE_SWARM|6.0|5.0|1",
      towersHp: "1400,1400,2400,1400,1400,2400",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(
    bobDb.collection("missionLobbies").doc("SIRTI1").update({
      allyActionSeq: 1,
      allyLastAction: `${BOB_UID}|Bob|BRUCE|5.5|20.0`,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Friend duels support 1v1 duels and 2v2 co-op invites, move/bot sync, and participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext("carol_uid_3").firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("friendDuels").doc("DUEL_1").set({
      duelCode: "DUEL01",
      matchKind: "COOP_2V2",
      hostUid: ALICE_UID,
      hostName: "Niko",
      hostHero: "NIKO",
      hostLevel: 3,
      guestUid: BOB_UID,
      guestName: "Bob",
      guestHero: "MARCO",
      guestLevel: 2,
      participantUids: [ALICE_UID, BOB_UID],
      status: "WAITING",
      hostLastMove: "",
      hostMoveSeq: 0,
      guestLastMove: "",
      guestMoveSeq: 0,
      botLastMove: "",
      botMoveSeq: 0,
      towersHp: "",
      hostCrowns: 0,
      guestCrowns: 0,
      winnerUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider Carol cannot read or list
  await assertFails(carolDb.collection("friendDuels").doc("DUEL_1").get());
  await assertFails(carolDb.collection("friendDuels").get());

  // Host cannot accept on behalf of guest
  await assertFails(
    aliceDb.collection("friendDuels").doc("DUEL_1").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Guest accepts invite
  await assertSucceeds(
    bobDb.collection("friendDuels").doc("DUEL_1").update({
      status: "ACTIVE",
      guestHero: "MARCO",
      guestLevel: 2,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Host publishes ally card + host bot drop + tower HP snapshot
  await assertSucceeds(
    aliceDb.collection("friendDuels").doc("DUEL_1").update({
      hostLastMove: "BRUCE|0.33|0.72",
      hostMoveSeq: 1,
      botLastMove: "SHOVEL_KNIGHT|12.0|7.0|2",
      botMoveSeq: 1,
      towersHp: "1500,1500,2600,1500,1500,2600",
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Guest publishes ally card drop
  await assertSucceeds(
    bobDb.collection("friendDuels").doc("DUEL_1").update({
      guestLastMove: "PNEUMATIC_PRINCE|0.65|0.70",
      guestMoveSeq: 1,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

