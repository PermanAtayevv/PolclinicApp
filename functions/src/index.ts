import * as admin from "firebase-admin";
import {
  onDocumentCreated,
  onDocumentUpdated,
  onDocumentWritten,
} from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { logger } from "firebase-functions";

admin.initializeApp();
const db = admin.firestore();
const messaging = admin.messaging();

interface AppointmentDoc {
  appointmentId: string;
  patientId: string;
  patientName: string;
  doctorId: string;
  doctorName: string;
  doctorSpecialty: string;
  roomNumber: string;
  appointmentDateTime: admin.firestore.Timestamp;
  dateKey: string;
  timeSlot: string;
  status: "active" | "confirmed" | "completed" | "cancelled";
  cancelReason?: string | null;
  reminder2hSent?: boolean;
}

/**
 * Вспомогательная функция отправки Push-уведомления пользователю по его UID.
 * Автоматически очищает устаревший fcmToken, если устройство удалило приложение.
 */
async function sendPushToUser(
  uid: string,
  title: string,
  body: string,
  data: Record<string, string> = {}
): Promise<void> {
  if (!uid) return;

  const userSnap = await db.collection("users").doc(uid).get();
  if (!userSnap.exists) return;

  const fcmToken = userSnap.get("fcmToken") as string | undefined;
  if (!fcmToken) {
    logger.info(`У пользователя ${uid} отсутствует fcmToken, отправка пропущена.`);
    return;
  }

  try {
    await messaging.send({
      token: fcmToken,
      notification: { title, body },
      data: {
        ...data,
        title,
        body,
      },
      android: {
        priority: "high",
        notification: {
          channelId: "polyclinic_appointments_channel",
          sound: "default",
        },
      },
    });
  } catch (error: unknown) {
    const errCode = (error as { code?: string })?.code;
    logger.error(`Ошибка отправки FCM для ${uid}:`, error);

    // Если токен стал недействительным, удаляем его из профиля
    if (
      errCode === "messaging/registration-token-not-registered" ||
      errCode === "messaging/invalid-registration-token"
    ) {
      await db.collection("users").doc(uid).update({ fcmToken: null });
    }
  }
}

/**
 * Поиск UID учетной записи врача по его doctorId.
 */
async function getDoctorUserUid(doctorId: string): Promise<string | null> {
  const docSnap = await db.collection("doctors").doc(doctorId).get();
  if (!docSnap.exists) return null;
  return (docSnap.get("userUid") as string | null) ?? null;
}

/**
 * 1. Триггер создания нового талона:
 *    - подтверждает запись пациенту;
 *    - оповещает врача о новом пациенте в расписании.
 */
export const onAppointmentCreated = onDocumentCreated(
  { document: "appointments/{appointmentId}", region: "europe-west1" },
  async (event) => {
    const data = event.data?.data() as AppointmentDoc | undefined;
    if (!data) return;

    const appointmentId = event.params.appointmentId;
    const roomInfo = data.roomNumber ? `, каб. ${data.roomNumber}` : "";

    await sendPushToUser(
      data.patientId,
      "Талон успешно оформлен",
      `${data.doctorName} (${data.doctorSpecialty}) — ${data.dateKey} в ${data.timeSlot}${roomInfo}.`,
      { appointmentId, type: "appointment_created" }
    );

    const doctorUid = await getDoctorUserUid(data.doctorId);
    if (doctorUid) {
      await sendPushToUser(
        doctorUid,
        "Новая запись на приём",
        `Пациент ${data.patientName} записался на ${data.dateKey} в ${data.timeSlot}.`,
        { appointmentId, type: "doctor_new_appointment" }
      );
    }
  }
);

/**
 * 2. Триггер изменения статуса талона (конечный автомат):
 *    - confirmed -> уведомление пациенту о подтверждении регистратурой;
 *    - completed -> уведомление о готовности электронного протокола осмотра;
 *    - cancelled -> уведомление пациенту с причиной отмены и врачу об освобождении окна.
 */
export const onAppointmentStatusChanged = onDocumentUpdated(
  { document: "appointments/{appointmentId}", region: "europe-west1" },
  async (event) => {
    const before = event.data?.before.data() as AppointmentDoc | undefined;
    const after = event.data?.after.data() as AppointmentDoc | undefined;
    if (!before || !after || before.status === after.status) return;

    const appointmentId = event.params.appointmentId;

    switch (after.status) {
      case "confirmed":
        await sendPushToUser(
          after.patientId,
          "Запись подтверждена",
          `Регистратура подтвердила ваш визит к врачу ${after.doctorName} (${after.dateKey} в ${after.timeSlot}).`,
          { appointmentId, type: "status_confirmed" }
        );
        break;

      case "completed":
        await sendPushToUser(
          after.patientId,
          "Приём завершён",
          `Протокол осмотра и назначения врача ${after.doctorName} доступны в разделе «Талоны».`,
          { appointmentId, type: "status_completed" }
        );
        break;

      case "cancelled": {
        const reason = after.cancelReason ? ` Причина: ${after.cancelReason}.` : "";
        await sendPushToUser(
          after.patientId,
          "Запись отменена",
          `Ваш визит к врачу ${after.doctorName} (${after.dateKey} в ${after.timeSlot}) отменён.${reason}`,
          { appointmentId, type: "status_cancelled" }
        );

        const doctorUid = await getDoctorUserUid(after.doctorId);
        if (doctorUid) {
          await sendPushToUser(
            doctorUid,
            "Запись отменена",
            `Окно ${after.dateKey} в ${after.timeSlot} (пациент ${after.patientName}) освободилось.`,
            { appointmentId, type: "doctor_slot_freed" }
          );
        }
        break;
      }
    }
  }
);

/**
 * 3. Планировщик напоминаний (каждые 15 минут):
 *    находит предстоящие активные/подтверждённые визиты в ближайшие 2 часа
 *    и отправляет однократное напоминание пациенту (флаг reminder2hSent).
 */
export const sendAppointmentReminders = onSchedule(
  { schedule: "every 15 minutes", region: "europe-west1" },
  async () => {
    const nowMillis = Date.now();
    const twoHoursLater = admin.firestore.Timestamp.fromMillis(
      nowMillis + 2 * 60 * 60 * 1000
    );
    const nowTimestamp = admin.firestore.Timestamp.fromMillis(nowMillis);

    const snapshot = await db
      .collection("appointments")
      .where("status", "in", ["active", "confirmed"])
      .where("reminder2hSent", "==", false)
      .where("appointmentDateTime", ">", nowTimestamp)
      .where("appointmentDateTime", "<=", twoHoursLater)
      .get();

    if (snapshot.empty) {
      logger.info("Нет записей для отправки 2-часового напоминания.");
      return;
    }

    const batch = db.batch();
    const tasks: Promise<void>[] = [];

    for (const doc of snapshot.docs) {
      const data = doc.data() as AppointmentDoc;
      const roomInfo = data.roomNumber ? `, каб. ${data.roomNumber}` : "";

      tasks.push(
        sendPushToUser(
          data.patientId,
          "Напоминание о приёме",
          `Через 2 часа у вас приём у врача ${data.doctorName} в ${data.timeSlot}${roomInfo}.`,
          { appointmentId: doc.id, type: "reminder_2h" }
        )
      );

      batch.update(doc.ref, { reminder2hSent: true });
    }

    await Promise.all(tasks);
    await batch.commit();
    logger.info(`Отправлено напоминаний: ${snapshot.size}`);
  }
);

/**
 * 4. Синхронизация ролей пользователей из Firestore в JWT Custom Claims:
 *    обеспечивает проверку request.auth.token.role в firestore.rules без лишних чтений БД.
 */
export const syncUserRoleClaims = onDocumentWritten(
  { document: "users/{userId}", region: "europe-west1" },
  async (event) => {
    const userId = event.params.userId;
    const afterData = event.data?.after.data();
    if (!afterData) return;

    const role = (afterData.role as string) || "patient";
    const doctorId = (afterData.doctorId as string | null) ?? null;

    await admin.auth().setCustomUserClaims(userId, { role, doctorId });
    logger.info(`Обновлены Custom Claims для ${userId}: role=${role}, doctorId=${doctorId}`);
  }
);