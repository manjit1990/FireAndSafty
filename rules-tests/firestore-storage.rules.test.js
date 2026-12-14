import { readFile } from 'node:fs/promises';
import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc, updateDoc } from 'firebase/firestore';
import { ref, getBytes, uploadBytes } from 'firebase/storage';

const PROJECT_ID = 'demo-fire-safety-rules';
const ADMIN = { uid: 'admin-1' };
const TECH = { uid: 'tech-1' };
const OTHER_TECH = { uid: 'tech-2' };

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules: await readFile(new URL('../firestore.rules', import.meta.url), 'utf8') },
    storage: { rules: await readFile(new URL('../webApp/storage.rules', import.meta.url), 'utf8') },
  });
});

after(async () => env?.cleanup());

beforeEach(async () => {
  await env.clearFirestore();
  await env.clearStorage();
  await env.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, 'users/admin-1'), { role: 'ADMIN', isAdmin: true, firstName: 'Dispatch' });
    await setDoc(doc(db, 'users/tech-1'), { role: 'TECHNICIAN', isAdmin: false, firstName: 'Taylor' });
    await setDoc(doc(db, 'users/tech-2'), { role: 'TECHNICIAN', isAdmin: false, firstName: 'Jordan' });
    await setDoc(doc(db, 'work_orders/order-assigned'), {
      id: 'order-assigned', status: 'ASSIGNED', technicianId: TECH.uid,
      assignedTechnicianIds: [TECH.uid], assignedTechnicians: [],
    });
    await setDoc(doc(db, 'work_orders/order-other'), {
      id: 'order-other', status: 'ASSIGNED', technicianId: OTHER_TECH.uid,
      assignedTechnicianIds: [OTHER_TECH.uid], assignedTechnicians: [],
    });
    await setDoc(doc(db, 'messages/direct-tech'), {
      id: 'direct-tech', senderId: ADMIN.uid, senderName: 'Dispatch', recipientId: TECH.uid,
      messageText: 'Assignment update', timestamp: 1, isRead: false,
      mediaUrl: null, mediaType: null, mediaUrls: [], mediaTypes: [],
    });
  });
});

test('work orders are limited to dispatch and assigned technicians', async () => {
  const techDb = env.authenticatedContext(TECH.uid).firestore();
  const otherDb = env.authenticatedContext(OTHER_TECH.uid).firestore();
  const adminDb = env.authenticatedContext(ADMIN.uid).firestore();

  await assertSucceeds(getDoc(doc(techDb, 'work_orders/order-assigned')));
  await assertFails(getDoc(doc(techDb, 'work_orders/order-other')));
  await assertSucceeds(getDoc(doc(adminDb, 'work_orders/order-other')));
  await assertFails(setDoc(doc(techDb, 'work_orders/forged'), { id: 'forged', status: 'NEW' }));
});

test('technician status updates follow allowed visit transitions', async () => {
  const db = env.authenticatedContext(TECH.uid).firestore();
  const order = doc(db, 'work_orders/order-assigned');

  await assertSucceeds(updateDoc(order, { status: 'STARTED', startedAt: '2026-12-08T10:00:00Z' }));
  await assertFails(updateDoc(order, { status: 'CANCELLED' }));
  await assertFails(updateDoc(order, { technicianId: OTHER_TECH.uid }));
});

test('dispatch cannot directly assign or complete a work order', async () => {
  const db = env.authenticatedContext(ADMIN.uid).firestore();
  const order = doc(db, 'work_orders/order-assigned');

  await assertFails(updateDoc(order, { status: 'COMPLETED' }));
  await assertSucceeds(updateDoc(order, { status: 'CANCELLED' }));
  await assertFails(setDoc(doc(db, 'work_orders/forged-assignment'), {
    id: 'forged-assignment', status: 'ASSIGNED', technicianId: TECH.uid,
  }));
});

test('work notes require work order access and preserve authorship', async () => {
  const techDb = env.authenticatedContext(TECH.uid).firestore();
  const otherDb = env.authenticatedContext(OTHER_TECH.uid).firestore();
  const note = doc(techDb, 'work_orders/order-assigned/notes/note-1');
  const noteData = {
    id: 'note-1', authorId: TECH.uid, authorName: 'Taylor', createdAt: '2026-12-08T10:00:00Z',
    text: 'Checked the panel', photos: [], videos: [],
  };

  await assertSucceeds(setDoc(note, noteData));
  await assertSucceeds(updateDoc(note, { text: 'Updated observation' }));
  await assertFails(updateDoc(note, { authorId: OTHER_TECH.uid }));
  await assertFails(getDoc(doc(otherDb, 'work_orders/order-assigned/notes/note-1')));
});

test('timesheets are private to their owner unless viewed by dispatch', async () => {
  const techDb = env.authenticatedContext(TECH.uid).firestore();
  const otherDb = env.authenticatedContext(OTHER_TECH.uid).firestore();
  const adminDb = env.authenticatedContext(ADMIN.uid).firestore();
  const entry = {
    id: 'entry-1', userId: TECH.uid, clockInTime: 10, clockOutTime: null,
    type: 'GENERAL', workOrderId: null, workOrderTitle: null, notes: null, date: '2026-12-08',
  };

  await assertSucceeds(setDoc(doc(techDb, 'time_entries/entry-1'), entry));
  await assertFails(getDoc(doc(otherDb, 'time_entries/entry-1')));
  await assertSucceeds(getDoc(doc(adminDb, 'time_entries/entry-1')));
  await assertFails(setDoc(doc(otherDb, 'time_entries/forged'), { ...entry, id: 'forged' }));
});

test('messages validate the sender and limit reads to participants or dispatch', async () => {
  const techDb = env.authenticatedContext(TECH.uid).firestore();
  const otherDb = env.authenticatedContext(OTHER_TECH.uid).firestore();
  const adminDb = env.authenticatedContext(ADMIN.uid).firestore();

  await assertSucceeds(getDoc(doc(techDb, 'messages/direct-tech')));
  await assertFails(getDoc(doc(otherDb, 'messages/direct-tech')));
  await assertSucceeds(getDoc(doc(adminDb, 'messages/direct-tech')));
  await assertSucceeds(setDoc(doc(techDb, 'messages/valid'), {
    id: 'valid', senderId: TECH.uid, senderName: 'Taylor', recipientId: ADMIN.uid,
    messageText: 'On my way', timestamp: 2, isRead: false,
    mediaUrl: null, mediaType: null, mediaUrls: [], mediaTypes: [],
  }));
  await assertFails(setDoc(doc(techDb, 'messages/spoofed'), {
    id: 'spoofed', senderId: OTHER_TECH.uid, senderName: 'Jordan', recipientId: ADMIN.uid,
    messageText: 'Spoofed sender', timestamp: 3, isRead: false,
    mediaUrl: null, mediaType: null, mediaUrls: [], mediaTypes: [],
  }));
});

test('media objects are private to the uploader and dispatch', async () => {
  const techStorage = env.authenticatedContext(TECH.uid).storage();
  const otherStorage = env.authenticatedContext(OTHER_TECH.uid).storage();
  const adminStorage = env.authenticatedContext(ADMIN.uid).storage();
  const image = new Uint8Array([137, 80, 78, 71]);

  await assertSucceeds(uploadBytes(ref(techStorage, 'completionMedia/tech-1/note-image.png'), image, { contentType: 'image/png' }));
  await assertSucceeds(getBytes(ref(techStorage, 'completionMedia/tech-1/note-image.png')));
  await assertFails(getBytes(ref(otherStorage, 'completionMedia/tech-1/note-image.png')));
  await assertSucceeds(getBytes(ref(adminStorage, 'completionMedia/tech-1/note-image.png')));
  await assertFails(uploadBytes(ref(techStorage, 'completionMedia/tech-1/not-an-image.bin'), image, { contentType: 'application/octet-stream' }));

  await assertSucceeds(uploadBytes(ref(techStorage, 'workOrderMedia/order-assigned/tech-1/site-photo.png'), image, { contentType: 'image/png' }));
  await assertSucceeds(getBytes(ref(techStorage, 'workOrderMedia/order-assigned/tech-1/site-photo.png')));
  await assertFails(getBytes(ref(otherStorage, 'workOrderMedia/order-assigned/tech-1/site-photo.png')));

  await assertSucceeds(uploadBytes(ref(adminStorage, 'messageMedia/direct-tech/admin-1/chat-photo.png'), image, { contentType: 'image/png' }));
  await assertSucceeds(getBytes(ref(techStorage, 'messageMedia/direct-tech/admin-1/chat-photo.png')));
  await assertFails(getBytes(ref(otherStorage, 'messageMedia/direct-tech/admin-1/chat-photo.png')));
});
