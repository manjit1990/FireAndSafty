import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { DocumentData, DocumentReference, FieldValue, getFirestore } from "firebase-admin/firestore";
import { onRequest } from "firebase-functions/v2/https";

initializeApp();
const db = getFirestore();
const dispatchRoles = new Set(["SUPERADMIN", "SUPER_ADMIN", "ADMIN", "SUBADMIN", "SUB_ADMIN", "DISPATCHER"]);
const inactiveStatuses = new Set(["COMPLETED", "CANCELLED"]);

interface AssignmentRequest {
  workOrderId: string;
  technicianId: string;
  technicianName: string;
  technicianPhoneNumber?: string | null;
  scheduledAt: string;
  scheduledEnd: string;
  assignedAt: string;
  assignedById?: string | null;
  assignedByName?: string | null;
  emergencyContacts?: Array<{ name: string; phoneNumber: string }>;
  assignedTechnicians?: Array<{ id: string; name: string; phoneNumber: string }>;
  scheduledStartEpochMs: number;
  scheduledEndEpochMs: number;
  scheduledTimeZone?: string | null;
}

interface Reservation {
  workOrderId: string;
  startMs: number;
  endMs: number;
  travelBufferMinutes: number;
  status: string;
}

class HttpError extends Error {
  constructor(readonly status: number, message: string) {
    super(message);
  }
}

function toLocalParts(epochMs: number, timeZone: string) {
  const formatter = new Intl.DateTimeFormat("en-CA", {
    timeZone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
    weekday: "short",
  });
  const parts = Object.fromEntries(formatter.formatToParts(new Date(epochMs)).map((part) => [part.type, part.value]));
  const weekday = ({ Mon: 1, Tue: 2, Wed: 3, Thu: 4, Fri: 5, Sat: 6, Sun: 7 } as Record<string, number>)[parts.weekday];
  return {
    date: parts.year + "-" + parts.month + "-" + parts.day,
    time: parts.hour + ":" + parts.minute,
    weekday,
  };
}

function parseWorkOrderTime(value: unknown, epoch: unknown, timeZone: string): number | null {
  if (typeof epoch === "number" && Number.isFinite(epoch)) return epoch;
  if (typeof value !== "string") return null;
  if (/(Z|[+-]\d{2}:?\d{2})$/i.test(value)) {
    const parsed = Date.parse(value);
    return Number.isFinite(parsed) ? parsed : null;
  }

  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?$/.exec(value);
  if (!match) return null;
  const [, year, month, day, hour, minute, second = "0"] = match;
  const expected = Date.UTC(+year, +month - 1, +day, +hour, +minute, +second);
  let candidate = expected;
  for (let attempt = 0; attempt < 4; attempt += 1) {
    const local = toLocalParts(candidate, timeZone);
    const actual = Date.UTC(+local.date.slice(0, 4), +local.date.slice(5, 7) - 1, +local.date.slice(8, 10), +local.time.slice(0, 2), +local.time.slice(3, 5));
    const correction = expected - actual;
    candidate += correction;
    if (correction === 0) break;
  }
  return candidate;
}

function assertTechnicianAvailability(profile: DocumentData, startMs: number, endMs: number, schedulingTimeZone: string) {
  const timeZone = String(profile.availabilityTimeZone ?? schedulingTimeZone);
  const start = toLocalParts(startMs, timeZone);
  const end = toLocalParts(endMs, timeZone);
  const unavailable = Array.isArray(profile.unavailableDates) ? profile.unavailableDates : [];
  if (unavailable.includes(start.date) || unavailable.includes(end.date)) {
    throw new HttpError(409, "Technician is marked unavailable on " + start.date + ".");
  }
  const days = Array.isArray(profile.availabilityDays) ? profile.availabilityDays : [];
  if (days.length > 0 && (!days.includes(start.weekday) || !days.includes(end.weekday))) {
    throw new HttpError(409, "The scheduled visit falls outside this technician's available days.");
  }
  const shiftStart = profile.availabilityStart;
  const shiftEnd = profile.availabilityEnd;
  if ((typeof shiftStart === "string") !== (typeof shiftEnd === "string")) {
    throw new HttpError(409, "Technician availability needs both a start and end time.");
  }
  if (typeof shiftStart === "string" && typeof shiftEnd === "string" &&
      (start.time < shiftStart || end.time > shiftEnd)) {
    throw new HttpError(409, "The visit is outside this technician's available hours (" + shiftStart + "–" + shiftEnd + ").");
  }
}

function overlaps(startMs: number, endMs: number, bufferMinutes: number, existing: Reservation) {
  const bufferMs = Math.max(bufferMinutes, existing.travelBufferMinutes) * 60_000;
  return startMs < existing.endMs + bufferMs && existing.startMs < endMs + bufferMs;
}

function assignedIds(order: DocumentData): string[] {
  return [...new Set([
    String(order.technicianId ?? ""),
    ...(Array.isArray(order.assignedTechnicianIds) ? order.assignedTechnicianIds.map(String) : []),
    ...(Array.isArray(order.assignedTechnicians) ? order.assignedTechnicians.map((technician: { id?: string }) => String(technician.id ?? "")) : []),
  ].filter(Boolean))];
}

function profileName(profile: DocumentData): string {
  return [profile.firstName, profile.lastName].filter((part) => typeof part === "string" && part.trim()).join(" ").trim() ||
    String(profile.email ?? "Technician");
}

export const assignWorkOrder = onRequest({ region: "us-central1", cors: true, maxInstances: 20 }, async (req, res) => {
  try {
    if (req.method !== "POST") throw new HttpError(405, "Use POST to assign a work order.");
    const authorization = req.get("authorization") ?? "";
    const token = authorization.startsWith("Bearer ") ? authorization.slice(7) : "";
    if (!token) throw new HttpError(401, "Sign in before scheduling work.");

    const identity = await getAuth().verifyIdToken(token);
    const dispatcherSnapshot = await db.collection("users").doc(identity.uid).get();
    const dispatcher = dispatcherSnapshot.data() ?? {};
    if (!dispatcherSnapshot.exists || !(dispatcher.isAdmin === true || dispatchRoles.has(String(dispatcher.role ?? "").toUpperCase()))) {
      throw new HttpError(403, "Only dispatch staff can assign work orders.");
    }

    const body = req.body as AssignmentRequest;
    const workOrderId = String(body?.workOrderId ?? "").trim();
    const primaryTechnicianId = String(body?.technicianId ?? "").trim();
    const technicianDetails = Array.isArray(body?.assignedTechnicians) ? body.assignedTechnicians : [];
    const technicianIds = [...new Set([primaryTechnicianId, ...technicianDetails.map((tech) => String(tech.id ?? "").trim())].filter(Boolean))];
    const timeZone = String(body?.scheduledTimeZone ?? "").trim();
    const startMs = Number(body?.scheduledStartEpochMs);
    const endMs = Number(body?.scheduledEndEpochMs);
    if (!workOrderId || !primaryTechnicianId || technicianIds.length === 0 || technicianIds.length > 30) {
      throw new HttpError(400, "Choose a primary technician and no more than 30 assigned technicians.");
    }
    if (!timeZone || !Number.isFinite(startMs) || !Number.isFinite(endMs) || endMs <= startMs) {
      throw new HttpError(400, "Provide a valid time range and device time zone.");
    }
    try { new Intl.DateTimeFormat("en", { timeZone }); } catch { throw new HttpError(400, "The supplied time zone is invalid."); }

    const orderRef = db.collection("work_orders").doc(workOrderId);
    const initialOrderSnapshot = await orderRef.get();
    if (!initialOrderSnapshot.exists) throw new HttpError(404, "Work order was not found.");
    const previousTechnicianIds = assignedIds(initialOrderSnapshot.data() ?? {});
    const scheduleIds = [...new Set([...technicianIds, ...previousTechnicianIds])];
    const scheduleRefs = scheduleIds.map((id) => db.collection("technician_schedules").doc(id));
    const technicianRefs = technicianIds.map((id) => db.collection("users").doc(id));
    const [byPrimary, byTeam, legacyActiveOrders] = await Promise.all([
      db.collection("work_orders").where("technicianId", "in", technicianIds).get(),
      db.collection("work_orders").where("assignedTechnicianIds", "array-contains-any", technicianIds).get(),
      // Earlier multi-technician records did not store assignedTechnicianIds.
      // Include active orders so those assignments still participate in checks.
      db.collection("work_orders").where("status", "in", [
        "NEW", "ASSIGNED", "ACCEPTED", "EN_ROUTE", "ON_SITE",
        "STARTED", "IN_PROGRESS", "REPAIR_REQUIRED",
      ]).get(),
    ]);
    const existingOrders = new Map(
      [...byPrimary.docs, ...byTeam.docs, ...legacyActiveOrders.docs]
        .map((document) => [document.id, document.data()]),
    );

    await db.runTransaction(async (transaction) => {
      const snapshots = await transaction.getAll(orderRef, ...scheduleRefs, ...technicianRefs);
      const orderSnapshot = snapshots[0];
      if (!orderSnapshot.exists) throw new HttpError(404, "Work order was not found.");
      const order = orderSnapshot.data() ?? {};
      if (inactiveStatuses.has(String(order.status ?? "").toUpperCase())) throw new HttpError(409, "Completed or cancelled work orders cannot be scheduled.");
      const transactionPreviousTechnicians = assignedIds(order);
      if (transactionPreviousTechnicians.some((id) => !scheduleIds.includes(id))) {
        throw new HttpError(409, "This work order changed while scheduling. Please retry.");
      }
      const requiredCertifications: string[] = Array.isArray(order.requiredCertifications) ? order.requiredCertifications.map(String) : [];
      const writes: Array<{ ref: DocumentReference; data: Record<string, unknown> }> = [];
      const serverTechnicians: Array<{ id: string; name: string; phoneNumber: string }> = [];

      for (let index = 0; index < scheduleIds.length; index += 1) {
        const technicianId = scheduleIds[index];
        const scheduleSnapshot = snapshots[1 + index];
        const previousOnly = !technicianIds.includes(technicianId);
        const stored = (scheduleSnapshot.data()?.reservations ?? {}) as Record<string, Reservation>;
        const reservations: Record<string, Reservation> = {};
        for (const [reservationId, reservation] of Object.entries(stored)) {
          const relatedOrder = existingOrders.get(reservationId);
          const actualStatus = String(relatedOrder?.status ?? reservation.status).toUpperCase();
          if (reservationId === workOrderId || inactiveStatuses.has(actualStatus) || reservation.endMs < Date.now() - 86_400_000) continue;
          reservations[reservationId] = reservation;
        }
        if (previousOnly) {
          writes.push({ ref: scheduleRefs[index], data: { technicianId, reservations, updatedAt: FieldValue.serverTimestamp() } });
          continue;
        }

        const technicianIndex = technicianIds.indexOf(technicianId);
        const technicianSnapshot = snapshots[1 + scheduleIds.length + technicianIndex];
        const profile = technicianSnapshot.data();
        if (!technicianSnapshot.exists || !profile || String(profile.role ?? "").toUpperCase() !== "TECHNICIAN" || profile.isActive === false) {
          throw new HttpError(409, "One of the selected technicians is inactive or unavailable for assignment.");
        }
        const name = profileName(profile);
        serverTechnicians.push({ id: technicianId, name, phoneNumber: String(profile.phoneNumber ?? "") });
        const certifications: string[] = Array.isArray(profile.certifications) ? profile.certifications.map(String) : [];
        const missingCertification = requiredCertifications.find((required) => !certifications.some((cert) => cert.toLowerCase() === required.toLowerCase()));
        if (missingCertification) throw new HttpError(409, "Technician " + name + " is missing the required certification: " + missingCertification + ".");
        assertTechnicianAvailability(profile, startMs, endMs, timeZone);

        const travelBufferMinutes = Math.max(0, Math.min(240, Number(profile.travelBufferMinutes ?? 30)));
        for (const [reservationId, reservation] of Object.entries(reservations)) {
          if (overlaps(startMs, endMs, travelBufferMinutes, reservation)) {
            throw new HttpError(409, "Technician " + name + " already has a visit scheduled near this time.");
          }
        }

        // This query also finds old assignments that predate the reservation index.
        for (const [otherOrderId, otherOrder] of existingOrders) {
          if (otherOrderId === workOrderId || inactiveStatuses.has(String(otherOrder.status ?? "").toUpperCase())) continue;
          if (!assignedIds(otherOrder).includes(technicianId)) continue;
          const otherStart = parseWorkOrderTime(otherOrder.scheduledAt, otherOrder.scheduledStartEpochMs, String(otherOrder.scheduledTimeZone ?? timeZone));
          const otherEnd = parseWorkOrderTime(otherOrder.scheduledEnd, otherOrder.scheduledEndEpochMs, String(otherOrder.scheduledTimeZone ?? timeZone));
          if (otherStart === null || otherEnd === null || otherEnd <= otherStart) continue;
          const legacyReservation: Reservation = {
            workOrderId: otherOrderId,
            startMs: otherStart,
            endMs: otherEnd,
            travelBufferMinutes: Math.max(0, Math.min(240, Number(otherOrder.travelBufferMinutes ?? 30))),
            status: String(otherOrder.status ?? "ASSIGNED"),
          };
          if (overlaps(startMs, endMs, travelBufferMinutes, legacyReservation)) {
            throw new HttpError(409, "Technician " + name + " already has a visit scheduled near this time.");
          }
          reservations[otherOrderId] = legacyReservation;
        }

        reservations[workOrderId] = { workOrderId, startMs, endMs, travelBufferMinutes, status: "ASSIGNED" };
        writes.push({ ref: scheduleRefs[index], data: { technicianId, reservations, updatedAt: FieldValue.serverTimestamp() } });
      }

      const primary = serverTechnicians.find((technician) => technician.id === primaryTechnicianId);
      if (!primary) throw new HttpError(400, "Primary technician must be one of the assigned technicians.");
      const dispatcherName = profileName(dispatcher);
      transaction.update(orderRef, {
        status: "ASSIGNED",
        technicianId: primaryTechnicianId,
        technicianName: serverTechnicians.map((technician) => technician.name).join(", "),
        technicianPhoneNumber: primary.phoneNumber,
        scheduledAt: body.scheduledAt,
        scheduledEnd: body.scheduledEnd,
        scheduledStartEpochMs: startMs,
        scheduledEndEpochMs: endMs,
        scheduledTimeZone: timeZone,
        assignedAt: new Date().toISOString(),
        assignedById: identity.uid,
        assignedByName: dispatcherName,
        emergencyContacts: Array.isArray(body.emergencyContacts) ? body.emergencyContacts : [],
        assignedTechnicians: serverTechnicians,
        assignedTechnicianIds: technicianIds,
        updatedAt: FieldValue.serverTimestamp(),
      });
      writes.forEach(({ ref, data }) => transaction.set(ref, data));
    });

    res.status(200).json({ ok: true, workOrderId });
  } catch (error) {
    const status = error instanceof HttpError ? error.status : 500;
    const message = error instanceof Error ? error.message : "Unable to assign work order.";
    res.status(status).json({ error: { message } });
  }
});

