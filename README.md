\# PolyclinicApp — Медицинская информационная система



> Мобильное приложение для автоматизации работы поликлиник и медицинских центров: замкнутый трёхролевой цикл обслуживания пациентов, транзакционная защита расписания, электронные медицинские карты и ИИ-консультант.



\[!\[Kotlin](https://img.shields.io/badge/Kotlin-1.9+-7F52FF?logo=kotlin\&logoColor=white)](https://kotlinlang.org/)

\[!\[Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=android\&logoColor=white)](https://developer.android.com/jetpack/compose)

\[!\[Firebase](https://img.shields.io/badge/Firebase-Firestore%20%7C%20Functions%20%7C%20FCM-FFCA28?logo=firebase\&logoColor=black)](https://firebase.google.com/)

\[!\[License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)



\---



\## 📋 О проекте



\*\*PolyclinicApp\*\* — распределённая медицинская информационная система (МИС), разработанная на базе языка \*\*Kotlin\*\*, декларативного фреймворка \*\*Jetpack Compose\*\* и облачной платформы \*\*Google Firebase\*\*. Приложение обеспечивает полный цикл обслуживания пациентов через три изолированных ролевых контура:



| Роль | Возможности |

|------|-------------|

| 👤 \*\*Пациент\*\* | Онлайн-запись к врачу, просмотр расписания, электронная медкарта, ИИ-триаж симптомов, Push-напоминания |

| 🩺 \*\*Врач\*\* | Просмотр графика приёмов, отметка явки, ведение протоколов осмотра (ЭМК) |

| 🛠️ \*\*Администратор\*\* | Конструктор расписания и смен, управление врачами, перенос/отмена записей |



\### Ключевые особенности



\- ✅ \*\*Транзакционная защита от двойной записи\*\* — атомарное бронирование слотов через `runTransaction` и коллекцию `slot\_locks`

\- ✅ \*\*Замкнутый трёхролевой цикл\*\* — единое приложение для пациента, врача и администратора

\- ✅ \*\*Электронная медицинская карта (ЭМК)\*\* — структурированные протоколы осмотров с жалобами, диагнозом и назначениями

\- ✅ \*\*Дежурный ИИ-консультант\*\* — первичный триаж симптомов и маршрутизация к специалисту (OpenRouter API)

\- ✅ \*\*Автоматические Push-уведомления\*\* — серверные триггеры Cloud Functions + FCM

\- ✅ \*\*Адаптивный интерфейс\*\* — Material Design 3, поддержка смартфонов и планшетов, светлая/тёмная тема

\- ✅ \*\*Отказоустойчивая архитектура\*\* — MVVM + Clean Architecture, реактивные потоки данных



\---



\## 🏗️ Архитектура



```

┌─────────────────────────────────────────────────────────────┐

│                    Android Client (Kotlin)                  │

│  ┌──────────┐   ┌──────────┐   ┌──────────────────────┐   │

│  │  UI      │──▶│ ViewModel│──▶│ Repository           │   │

│  │ (Compose)│   │ (State)  │   │ (Firebase SDK)       │   │

│  └──────────┘   └──────────┘   └──────────┬───────────┘   │

└─────────────────────────────────────────────┼───────────────┘

&#x20;                                             │

&#x20;                   ┌─────────────────────────┼─────────────────────────┐

&#x20;                   ▼                         ▼                         ▼

&#x20;         ┌─────────────────┐      ┌─────────────────┐      ┌─────────────────┐

&#x20;         │ Cloud Firestore │      │ Cloud Functions │      │  OpenRouter API │

&#x20;         │  (NoSQL DB)     │◀────▶│  (TypeScript)   │◀────▶│  (LLM Gateway)  │

&#x20;         │  slot\_locks     │      │  FCM triggers   │      │  AI-триаж       │

&#x20;         └─────────────────┘      └────────┬────────┘      └─────────────────┘

&#x20;                                            │

&#x20;                                            ▼

&#x20;                                   ┌─────────────────┐

&#x20;                                   │ Firebase Cloud  │

&#x20;                                   │   Messaging     │

&#x20;                                   └─────────────────┘

```



\### Стек технологий



| Слой | Технологии |

|------|-----------|

| \*\*Клиент\*\* | Kotlin, Jetpack Compose, Material Design 3, MVVM, Clean Architecture, Coroutines/Flow |

| \*\*База данных\*\* | Cloud Firestore (NoSQL, real-time sync), транзакции `runTransaction` |

| \*\*Серверная логика\*\* | Cloud Functions for Firebase (TypeScript), FCM |

| \*\*ИИ\*\* | OpenRouter API (LLM-шлюз) |

| \*\*Аутентификация\*\* | Firebase Authentication, Custom Claims (RBAC) |

| \*\*Тестирование\*\* | JUnit, Compose UI Test, интеграционные тесты конкурентного доступа |



\---



\## 📁 Структура проекта



```

PolyclinicApp/

├── app/

│   ├── src/main/java/com/perman/polyclinicapp/

│   │   ├── data/                    # Слой данных (Firebase, репозитории)

│   │   │   ├── model/               # Модели данных (Appointment, Doctor, User)

│   │   │   ├── repository/          # Репозитории

│   │   │   └── firebase/            # Обёртки Firebase SDK

│   │   ├── domain/                  # Бизнес-логика (Use Cases)

│   │   ├── ui/                      # Слой представления (Compose)

│   │   │   ├── theme/               # Дизайн-система «Clinical Teal \& Nordic Porcelain»

│   │   │   ├── patient/             # Модуль «Пациент»

│   │   │   ├── doctor/              # Модуль «Врач»

│   │   │   ├── admin/               # Модуль «Администратор»

│   │   │   └── ai/                  # Модуль ИИ-консультанта

│   │   └── navigation/              # Ролевая маршрутизация

│   └── src/test/                    # Unit- и UI-тесты

├── functions/                       # Cloud Functions (TypeScript)

│   ├── src/

│   │   ├── index.ts                 # Триггеры Firestore

│   │   ├── notifications.ts         # Отправка FCM

│   │   └── schedule.ts              # Генератор расписания

│   └── package.json

├── firestore.rules                  # Декларативные правила безопасности

├── firestore.indexes.json           # Индексы Firestore

└── README.md

```



\---



\## 🚀 Быстрый старт



\### Предварительные требования



\- \*\*Android Studio\*\* Hedgehog (2023.1.1) или новее

\- \*\*JDK 17+\*\*

\- \*\*Android SDK\*\* API 26+ (минимальная версия — Android 8.0)

\- Аккаунт \*\*Google Firebase\*\* с настроенным проектом

\- \*\*Node.js 18+\*\* (для Cloud Functions)

\- Ключ \*\*OpenRouter API\*\* (для ИИ-консультанта)



\### 1. Клонирование репозитория



```bash

git clone https://github.com/your-username/PolyclinicApp.git

cd PolyclinicApp

```



\### 2. Настройка Firebase



1\. Создайте проект в \[Firebase Console](https://console.firebase.google.com/).

2\. Добавьте Android-приложение с package name `com.perman.polyclinicapp`.

3\. Скачайте `google-services.json` и поместите его в `app/`.

4\. Включите сервисы:

&#x20;  - \*\*Authentication\*\* → Email/Password

&#x20;  - \*\*Cloud Firestore\*\* → режим production

&#x20;  - \*\*Cloud Messaging\*\* (FCM)

5\. Разверните правила и индексы:



```bash

firebase deploy --only firestore:rules,firestore:indexes

```



\### 3. Настройка Cloud Functions



```bash

cd functions

npm install

```



Создайте файл `functions/.env`:



```env

OPENROUTER\_API\_KEY=sk-or-v1-ваш\_ключ

OPENROUTER\_MODEL=openai/gpt-4o-mini

```



Разверните функции:



```bash

firebase deploy --only functions

```



\### 4. Сборка и запуск приложения



Откройте проект в Android Studio, дождитесь синхронизации Gradle и запустите:



```bash

./gradlew assembleDebug

adb install app/build/outputs/apk/debug/app-debug.apk

```



Или нажмите \*\*Run ▶\*\* в Android Studio.



\---



\## 🗄️ Схема данных Firestore



\### Коллекции



| Коллекция | Назначение | Ключевые поля |

|-----------|-----------|---------------|

| `users` | Профили пользователей | `role` (`patient`/`doctor`/`admin`), `email`, `displayName` |

| `doctors` | Специалисты | `specialization`, `fullName`, `scheduleId` |

| `schedules` | Рабочие смены | `doctorId`, `date`, `slots\[]` |

| `appointments` | Талоны на приём | `patientId`, `doctorId`, `slot`, `status`, `symptoms` |

| `slot\_locks` | Транзакционные блокировки | `doctorId`, `date`, `slot`, `appointmentId` |

| `medical\_reports` | Протоколы осмотров (ЭМК) | `appointmentId`, `complaints`, `diagnosis`, `prescriptions` |



\### Жизненный цикл талона (конечный автомат)



```

&#x20; ┌─────────┐   бронирование   ┌─────────┐   явка   ┌───────────┐

&#x20; │  FREE   │ ───────────────▶ │ ACTIVE  │ ───────▶ │ COMPLETED │

&#x20; └─────────┘                  └────┬────┘          └───────────┘

&#x20;                                   │

&#x20;                                   │ отмена

&#x20;                                   ▼

&#x20;                              ┌───────────┐

&#x20;                              │ CANCELLED │

&#x20;                              └───────────┘

```



\### Механизм защиты от двойной записи



```kotlin

// Фрагмент транзакционного бронирования

firestore.runTransaction { transaction ->

&#x20;   val lockRef = firestore.collection("slot\_locks")

&#x20;       .document("${doctorId}\_${date}\_${slot}")

&#x20;   

&#x20;   if (transaction.get(lockRef).exists()) {

&#x20;       throw SlotAlreadyBookedException()

&#x20;   }

&#x20;   

&#x20;   transaction.set(lockRef, SlotLock(appointmentId))

&#x20;   transaction.set(appointmentRef, appointment)

}

```



\---



\## 🔐 Безопасность (Security Rules)



Правила Firestore реализуют RBAC-модель:



```javascript

rules\_version = '2';

service cloud.firestore {

&#x20; match /databases/{database}/documents {

&#x20;   function isAdmin() {

&#x20;     return request.auth.token.admin == true;

&#x20;   }

&#x20;   function isDoctor() {

&#x20;     return request.auth.token.role == 'doctor';

&#x20;   }

&#x20;   function isOwner(userId) {

&#x20;     return request.auth.uid == userId;

&#x20;   }

&#x20;   

&#x20;   match /appointments/{appointmentId} {

&#x20;     allow read: if isAdmin() || isDoctor() || 

&#x20;                    resource.data.patientId == request.auth.uid;

&#x20;     allow create: if request.auth != null;

&#x20;     allow update: if isAdmin() || isDoctor() || 

&#x20;                      resource.data.patientId == request.auth.uid;

&#x20;   }

&#x20; }

}

```



\---



\## 🧪 Тестирование



```bash

\# Unit-тесты

./gradlew test



\# Инструментальные UI-тесты (требуется эмулятор/устройство)

./gradlew connectedAndroidTest



\# Тесты Cloud Functions

cd functions \&\& npm test

```



\### Покрытие тестами



| Уровень | Инструмент | Что проверяется |

|---------|-----------|-----------------|

| Unit | JUnit + MockK | ViewModel, Use Cases, генератор расписания |

| UI | Compose Test | Экраны записи, ЭМК, ролевая навигация |

| Интеграционные | Firebase Emulator | Конкурентное бронирование, транзакции |

| Функциональные | Ручное на физическом устройстве | Полный цикл «запись → приём → ЭМК» |



\---



\## 🎨 Дизайн-система «Clinical Teal \& Nordic Porcelain»



Адаптивная тема Material Design 3 с поддержкой:



\- 🌗 Светлой и тёмной темы (динамические цветовые схемы)

\- 📱📟 Адаптивной навигации (смартфон / планшет через `WindowSizeClass`)

\- 🎬 State-driven микроанимаций

\- 🖼️ Режима Edge-to-Edge



\---



\## 📊 Производительность



| Метрика | Значение |

|---------|----------|

| Время синхронизации записи | < 1 с |

| Потребление RAM | 75–85 МБ |

| Сетевой трафик за сеанс | 100–150 КБ |

| Минимальная версия Android | 8.0 (API 26) |



\---



\## 🗺️ Roadmap



\- \[x] Трёхролевой контур (Пациент / Врач / Администратор)

\- \[x] Транзакционная защита от двойной записи

\- \[x] Электронная медицинская карта

\- \[x] ИИ-консультант (OpenRouter)

\- \[x] Автоматические Push-уведомления

\- \[ ] Телемедицина (видеоприёмы)

\- \[ ] Интеграция с лабораторными системами

\- \[ ] Экспорт ЭМК в PDF

\- \[ ] Локализация (RU / EN / TK)



\---



\## 🤝 Вклад в проект



1\. Форкните репозиторий

2\. Создайте ветку (`git checkout -b feature/amazing-feature`)

3\. Закоммитьте изменения (`git commit -m 'Add amazing feature'`)

4\. Отправьте в ветку (`git push origin feature/amazing-feature`)

5\. Откройте Pull Request



\---



\## 📄 Лицензия



Распространяется под лицензией \*\*MIT\*\*. См. файл \[LICENSE](LICENSE) для подробностей.



\---



\## 👨‍💻 Автор



\*\*Атаев Перман Назар оглы\*\*  

Студент 4 курса, специальность «Прикладная информатика»  

Факультет прикладной математики и информатики  

Белорусский государственный университет



\- 📧 Email: perman.ataev@example.com

\- 🎓 Научный руководитель: старший преподаватель \*\*Зенько Т. А.\*\*



\---



\## 🙏 Благодарности



\- Кафедра технологий программирования БГУ

\- Сообщество Android Developers

\- Команда Firebase за отличную документацию



\---



\## 📚 Полезные ссылки



\- \[Документация Jetpack Compose](https://developer.android.com/jetpack/compose)

\- \[Cloud Firestore — транзакции](https://firebase.google.com/docs/firestore/manage-data/transactions)

\- \[Cloud Functions for Firebase](https://firebase.google.com/docs/functions)

\- \[OpenRouter API](https://openrouter.ai/docs)

\- \[Material Design 3](https://m3.material.io/)



\---



> ⭐ Если проект оказался полезным — поставьте звезду на GitHub!

