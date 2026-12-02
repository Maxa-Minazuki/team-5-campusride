# CampusRide — Студенттердің бірлескен сапар сервисі

[![CI](https://github.com/Maxa-Minazuki/team-5-campusride/actions/workflows/ci.yml/badge.svg)](https://github.com/Maxa-Minazuki/team-5-campusride/actions/workflows/ci.yml)
![Coverage](https://img.shields.io/badge/backend%20coverage-86%25-brightgreen)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)
![React](https://img.shields.io/badge/React-19-61DAFB)

**Team 5** · «Frameworks» және «Application Development Based on Design Patterns» пәндері бойынша командалық IT-жоба.

## 1. Команда және рөлдер

| Мүше | Рөл | Жауапкершілігі |
|---|---|---|
| Анен Айқын | Team Lead / Architect | Архитектура, паттерндер жоспары, ADR, құжаттама, code review |
| Амангелді Ануар | Backend Developer | Spring Boot API, дерекқор және PostGIS, қауіпсіздік, WebSocket |
| Қайрат Ердана | Frontend Developer, QA & DevOps Engineer | React клиенті, карта, интерфейс; тесттер, Docker Compose, GitHub Actions |

## 2. Жоба сипаттамасы

**Мәселе.** Таңертеңгі автобустар толы, такси қымбат, ал университетке бір бағытпен бара жатқан көліктердің жартысы бос. Бейтаныс адаммен сапар қауіпсіздігі де маңызды.

**Шешім.** CampusRide — университет қауымдастығына арналған веб-платформа. Жүргізуші бағытты, уақытты және бос орындарды жариялайды; жолаушы картадан жақын сапарды тауып, орын брондайды; жүргізуші растағаннан кейін сапар чаты ашылады; сапардан соң қатысушылар бір-бірін бағалайды.

**Мақсатты аудитория.** Университет студенттері, оқытушылары және қызметкерлері (тек `…edu.kz` поштасы арқылы тіркелу).

**Негізгі функциялар**

- Университет e-mail арқылы тіркелу, JWT, рөлдер: `PASSENGER`, `DRIVER`, `ADMIN`
- Жүргізушінің көліктері және сапар жариялау (мекенжай іздеу немесе картадан нүкте таңдау)
- PostGIS арқылы радиус бойынша іздеу және үш реттеу стратегиясы: «маған жақын», «ең ерте», «менің факультетім»
- Брондау: орын сұрау → жүргізуші растайды / бас тартады, қатар брондауда соңғы орынды тек бір адам алады
- Сапар циклі: `OPEN → FULL → IN_PROGRESS → COMPLETED / CANCELLED`
- WebSocket (STOMP) арқылы нақты уақыттағы сапар чаты мен хабарламалар
- Сапардан кейін өзара бағалау және рейтинг
- **Қауіпсіздік құралдары:** сапар қатысушысына шағым беру (әкімші қарайды және бұғаттай алады), «Сапармен бөлісу» — досыңызға тіркелусіз ашылатын сілтеме
- **Telegram хабарламалары:** бот арқылы брондау мен сапар туралы хабар (TELEGRAM_BOT_TOKEN бапталса)
- Кіру әрекеттерін шектеу (5 сәтсіз әрекеттен кейін 15 минутқа 429)
- Әкімші панелі: статистика, шағымдар кезегі, пайдаланушыны бұғаттау
- Интерфейс екі тілде: қазақша және орысша

## 3. Скриншоттар

| Іздеу және карта | Сапар беті (жолаушы) |
|---|---|
| ![Іздеу](docs/screenshots/search.png) | ![Сапар](docs/screenshots/trip-passenger.png) |
| **Жүргізуші панелі** | **Мобильді нұсқа** |
| ![Жүргізуші](docs/screenshots/trip-driver.png) | ![Мобильді](docs/screenshots/mobile-search.png) |

Басқа экрандар: [docs/USER_GUIDE.md](docs/USER_GUIDE.md).

## 4. Tech Stack

| Қабат | Технологиялар |
|---|---|
| Backend | Java 21, Spring Boot 3.5.16 (Web, Data JPA, Security, Validation, WebSocket, Actuator), Flyway, jjwt 0.12 |
| Frontend | React 19, Vite 8, React Router 7, Leaflet 1.9 + react-leaflet 5, @stomp/stompjs 7 |
| Дерекқор | PostgreSQL 16 + PostGIS 3.4 (geography, GiST индекстер) |
| API | REST `/api/v1` + OpenAPI 3 (springdoc 2.8), STOMP over WebSocket `/ws` |
| Сыртқы API | OpenStreetMap Nominatim (геокодинг), OpenStreetMap тайлдары |
| Тесттер | JUnit 5, Mockito, AssertJ, Testcontainers, JaCoCo; Vitest, Testing Library; Playwright |
| Сапа | Checkstyle 10 (әдіс ≤ 30 жол, сиқырлы сандар жоқ), ESLint 10 |
| DevOps | Docker Compose, nginx, GitHub Actions |

## 5. Архитектура

Модульді монолит: әр модуль (`user`, `vehicle`, `trip`, `booking`, `chat`, `notification`, `rating`, `geo`, `admin`) өз сущностьтарын, репозиторийлерін, сервистерін және контроллерлерін ұстайды. Модульдер бір-бірімен ашық сервистер, порт-интерфейстер (`TripBookings`, `GeocodingPort`) және домендік оқиғалар (`BookingEvent`, `TripEvent`) арқылы байланысады. Толығырақ: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

```mermaid
flowchart LR
    user([Студент / Жүргізуші / Әкімші])
    subgraph compose[docker compose]
        fe[frontend<br/>nginx + React SPA<br/>:3000]
        be[backend<br/>Spring Boot API<br/>:8080]
        db[(PostgreSQL 16<br/>+ PostGIS)]
    end
    osm[OpenStreetMap<br/>Nominatim + тайлдар]
    user -->|HTTPS| fe
    fe -->|REST /api/v1| be
    fe -.->|STOMP /ws| be
    be -->|JPA / Flyway| db
    be -->|геокодинг, Adapter| osm
    user -->|карта тайлдары| osm
```

**ER-диаграмма** (8 кесте; `bookings` — `users` пен `trips` арасындағы M:N байланыстың ассоциативті сущностьі):

```mermaid
erDiagram
    FACULTIES ||--o{ USERS : "оқиды"
    USERS ||--o{ VEHICLES : "иеленеді"
    USERS ||--o{ TRIPS : "жүргізеді"
    VEHICLES ||--o{ TRIPS : "қолданылады"
    USERS ||--o{ BOOKINGS : "брондайды"
    TRIPS ||--o{ BOOKINGS : "қамтиды"
    TRIPS ||--o{ CHAT_MESSAGES : "чаты"
    USERS |o--o{ CHAT_MESSAGES : "жазады"
    TRIPS ||--o{ RATINGS : "бойынша"
    USERS ||--o{ RATINGS : "қояды / алады"
    USERS ||--o{ NOTIFICATIONS : "алады"

    USERS { bigint id PK
        varchar email UK
        varchar password_hash
        varchar role
        bigint faculty_id FK
        boolean enabled }
    TRIPS { bigint id PK
        bigint driver_id FK
        bigint vehicle_id FK
        geography origin_point
        geography destination_point
        timestamptz departure_time
        smallint total_seats
        smallint available_seats
        varchar status }
    BOOKINGS { bigint id PK
        bigint trip_id FK
        bigint passenger_id FK
        smallint seats
        varchar status }
```

## 6. Жергілікті іске қосу

**Алдын ала талаптар:** Docker Desktop (Docker Compose v2). Әзірлеу үшін қосымша: JDK 21+, Node.js 22+.

**Ең оңай жолы (Windows):** `start.bat` екі рет басыңыз — Docker қосылады, жоба жаңа демо-деректермен көтеріледі, сайт браузерде өзі ашылады. Тоқтату — `stop.bat`. Деректерді сақтап іске қосу: `start.bat keep`.

Немесе қолмен:

```bash
git clone https://github.com/Maxa-Minazuki/team-5-campusride.git
cd team-5-campusride
cp .env.example .env          # қаласаңыз құпияларды өзгертіңіз
docker compose up --build     # бірінші рет ~5 минут
```

| Сервис | Мекенжай |
|---|---|
| Веб-қосымша | http://localhost:3000 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |

**Демо-аккаунттар** (бос дерекқорда автоматты түрде жасалады, құпиясөз `Campus2026`):

| E-mail | Рөл | Не көрсетуге болады |
|---|---|---|
| `aigerim@campus.edu.kz` | Жолаушы | Расталған брондау, сапар чаты, бағалау |
| `madina@campus.edu.kz`, `arman@campus.edu.kz` | Жолаушы | Іздеу және брондау |
| `aidar@campus.edu.kz` | Жүргізуші | Жақын арада басталатын сапар, толық сапар |
| `dana@campus.edu.kz` | Жүргізуші | Расталмаған сұрау (растау/бас тарту) |
| `timur@campus.edu.kz` | Жүргізуші | Аяқталған сапар және рейтинг |
| `admin@campus.edu.kz` | Әкімші | Статистика, бұғаттау |

Дерекқорды тазалап, демо-деректерді қайта жасау: `docker compose down -v && docker compose up`.

**Telegram хабарламалары (міндетті емес):** @BotFather-де бот жасап, `.env` файлына `TELEGRAM_BOT_TOKEN=...` және `TELEGRAM_BOT_USERNAME=...` жазыңыз. Профиль бетінде «Telegram қосу» батырмасы пайда болады.

**Продакшен:** `PRODUCTION=true` болса, сервер әдепкі JWT құпиясымен және демо-аккаунттармен іске қосылмайды — `JWT_SECRET` және `SEED_DEMO_DATA=false` міндетті.

**Тірі демо (автопилот):** `demo-autopilot.bat` файлын екі рет басыңыз — демо-деректер жаңарады, браузер терезелері ашылып, сайт өзі барлық рөлді көрсетеді (қазақша түсіндірмелермен). Чат кезінде жолаушы мен жүргізушінің терезелері қатар ашылады.

**Әзірлеу режимі** (hot reload): `docker compose up db`, содан кейін `cd backend && ./mvnw spring-boot:run` және `cd frontend && npm install && npm run dev` → http://localhost:5173.

## 7. Тесттер және жабу

```bash
cd backend && ./mvnw verify        # Checkstyle + 97 unit + 18 integration (Testcontainers) + JaCoCo
cd frontend && npm test            # 22 Vitest тесті
cd frontend && npx playwright test # 2 e2e сценарий (алдымен docker compose up)
```

Backend жабу есебі: `backend/target/site/jacoco/index.html` (жолдар бойынша 86%). Толығырақ: [docs/TESTING.md](docs/TESTING.md).

## 8. API құжаттамасы

- Swagger UI: http://localhost:8080/swagger-ui.html (`/auth/login` арқылы токен алып, **Authorize** батырмасын басыңыз)
- OpenAPI спецификациясы: [docs/openapi.yaml](docs/openapi.yaml)
- Эндпоинттер, мысалдар, қате кодтары, WebSocket: [docs/API.md](docs/API.md)

## 9. Design Patterns

| Паттерн | Түрі | Класс / файл | Мақсаты |
|---|---|---|---|
| State | Behavioral | [`trip/TripState`](backend/src/main/java/kz/campusride/trip/TripState.java), `OpenState`, `FullState`, `InProgressState`, … | Сапар күйіне қарай рұқсат етілген әрекеттер |
| Strategy | Behavioral | [`trip/matching/RideMatchingStrategy`](backend/src/main/java/kz/campusride/trip/matching/RideMatchingStrategy.java) | Іздеу нәтижесін реттеу алгоритмін ауыстыру |
| Mediator | Behavioral | [`chat/TripChatMediator`](backend/src/main/java/kz/campusride/chat/TripChatMediator.java) | Сапар чатының қатысушыларын үйлестіру |
| Observer | Behavioral | [`booking/BookingEvent`](backend/src/main/java/kz/campusride/booking/BookingEvent.java) → `NotificationEventListener`, `ChatEventListener`; `NotificationChannel` (сайт, Telegram) | Брондау модулін хабарламалардан ажырату |
| Builder | Creational | [`trip/TripBuilder`](backend/src/main/java/kz/campusride/trip/TripBuilder.java) | Көп параметрлі сапарды қадамдап, тексеріп құру |
| Singleton (DI) | Creational | Spring бин-контейнері, `TripStates` | Күйсіз объектілердің бір данасы |
| Adapter | Structural | [`geo/NominatimGeocodingAdapter`](backend/src/main/java/kz/campusride/geo/NominatimGeocodingAdapter.java), [`telegram/TelegramClient`](backend/src/main/java/kz/campusride/telegram/TelegramClient.java) | Сыртқы OSM және Telegram API-ін ішкі интерфейске келтіру |

UML диаграммалары, «паттернсіз не бұзылар еді» және баламалар: [docs/PATTERNS.md](docs/PATTERNS.md).

## 10. Құжаттар, лицензия және байланыс

| Құжат | Мазмұны |
|---|---|
| [docs/SRS.md](docs/SRS.md) | Талаптар, user stories, қабылдау критерийлері |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Қабаттар, модульдер, деректер ағыны, секвенс-диаграммалар |
| [docs/PATTERNS.md](docs/PATTERNS.md) | Pattern Report және SOLID мысалдары |
| [docs/adr/](docs/adr) | Архитектуралық шешімдер (ADR) |
| [docs/API.md](docs/API.md) | REST және WebSocket API |
| [docs/TESTING.md](docs/TESTING.md) | Тестілеу стратегиясы |
| [docs/USER_GUIDE.md](docs/USER_GUIDE.md) | Әр рөлге арналған нұсқаулық |
| [CHANGELOG.md](CHANGELOG.md) | Нұсқалар тарихы |

Лицензия: [MIT](LICENSE). Сұрақтар мен ұсыныстар — репозиторийдің [Issues](https://github.com/Maxa-Minazuki/team-5-campusride/issues) бөлімі арқылы.
