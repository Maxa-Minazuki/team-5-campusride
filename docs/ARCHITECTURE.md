# Архитектура CampusRide

## 1. Жалпы көрініс (C4 — Container деңгейі)

```mermaid
flowchart TB
    student([Студент / жолаушы])
    driver([Жүргізуші])
    admin([Әкімші])

    subgraph system[CampusRide]
        spa[Web SPA<br/>React 19, Vite, Leaflet<br/>nginx арқылы беріледі]
        api[REST + WebSocket API<br/>Spring Boot 3.5, Java 21]
        db[(PostgreSQL 16 + PostGIS<br/>Flyway миграциялары)]
    end

    osm[OpenStreetMap<br/>Nominatim геокодинг, тайлдар]

    student --> spa
    driver --> spa
    admin --> spa
    spa -->|JSON / HTTPS, JWT| api
    spa -.->|STOMP over WebSocket /ws| api
    api -->|JDBC| db
    api -->|HTTPS, Adapter| osm
    spa -->|карта тайлдары| osm
```

- **Web SPA** nginx контейнерінде: статиканы береді және `/api`, `/ws`, `/swagger-ui` сұрауларын backend-ке проксилейді, сондықтан браузер үшін бір ғана origin бар.
- **API** — модульді монолит. Барлық күй дерекқорда; API stateless (JWT), сондықтан көлденең масштабтауға дайын (WebSocket үшін бұл жағдайда сыртқы брокер қажет болар еді — [ADR-0003](adr/0003-stomp-user-queues-for-chat.md)).

## 2. Қабаттар

```mermaid
flowchart LR
    c[Controllers<br/>HTTP, DTO, валидация] --> s[Services / use case<br/>транзакциялар, бизнес-ережелер]
    s --> d[Domain<br/>Trip, Booking, State, Builder]
    s --> r[Repositories<br/>Spring Data JPA, PostGIS сұраныстар]
    s --> p[Ports<br/>TripBookings, GeocodingPort]
    a[Adapters<br/>Nominatim, STOMP] -.->|іске асырады| p
    r --> db[(PostgreSQL)]
```

| Қабат | Ережелер |
|---|---|
| Controller | Тек HTTP: сұранысты қабылдау, `@Valid`, DTO қайтару. Бизнес-логика жоқ. |
| Service | Транзакция шекарасы (`@Transactional`), құқық тексеру (иесі ме, қатысушы ма), оқиға жариялау. |
| Domain | Ережелер сущностьтың ішінде: күй өтулері (`TripState`), брондау өтулері (`Booking.confirm/reject/cancel`), құру ережелері (`TripBuilder`). Статус пен орын санағышында ашық сеттер жоқ. |
| Repository | Тек деректерге қол жеткізу; гео-сүзгі PostGIS-те `ST_DWithin` арқылы. |

Қателер бір форматта қайтарылады (`GlobalExceptionHandler`, `ApiError`): `timestamp, status, error, code, message, path, violations`. Фронтенд `code` өрісін екі тілге аударады.

## 3. Модульдер

| Модуль | Жауапкершілігі | Тәуелді |
|---|---|---|
| `user` | Тіркелу, кіру, профиль, факультеттер | `security`, `rating` (рейтинг көрсету үшін) |
| `vehicle` | Жүргізуші көліктері (soft delete) | `user`, `trip` (белсенді сапарды тексеру) |
| `trip` | Сапар, State, Builder, іздеу + Strategy, `TripBookings` порты | `user`, `vehicle`, `rating` |
| `booking` | Брондау циклі, `TripBookings` іске асыру, `BookingEvent` | `trip`, `user` |
| `chat` | Mediator, REST + STOMP, жүйелік хабарламалар | `trip` (порт арқылы) |
| `notification` | Хабарламалар, нақты уақыттағы push | оқиғалар |
| `rating` | Сапардан кейінгі өзара бағалау | `trip` (порт арқылы) |
| `geo` | `GeocodingPort` + Nominatim Adapter | — |
| `admin` | Статистика, бұғаттау | репозиторийлер |
| `security`, `config`, `common` | JWT, CORS, WebSocket, қателер форматы, пагинация | — |

`trip` → `booking` бағытында компиляциялық тәуелділік жоқ: сапар модулі `TripBookings` портын анықтайды, брондау модулі оны іске асырады (Dependency Inversion).

## 4. Деректер ағыны

### 4.1. Брондау: қатар сұраулар және оқиғалар

```mermaid
sequenceDiagram
    autonumber
    actor P as Жолаушы
    participant C as BookingController
    participant S as BookingService
    participant DB as PostgreSQL
    participant E as Spring Events
    participant N as NotificationEventListener
    participant WS as STOMP broker
    actor D as Жүргізуші

    P->>C: POST /api/v1/trips/42/bookings {seats: 1}
    C->>S: create(42, passengerId, 1)
    S->>DB: SELECT ... FROM trips WHERE id=42 FOR UPDATE
    Note over S,DB: Екінші сұрау осы жерде бірінші транзакция<br/>аяқталғанша күтеді
    S->>S: өз сапары ма? жолға шықты ма? бұрын брондады ма?
    S->>S: trip.reserveSeats(1) → OpenState (0 қалса → FULL)
    S->>DB: INSERT booking (PENDING)
    S->>E: publish BookingEvent(REQUESTED)
    S-->>C: Booking
    C-->>P: 201 Created
    Note over E,N: Транзакция COMMIT болғаннан кейін
    E->>N: onBooking(REQUESTED)
    N->>DB: INSERT notification (жеке транзакция)
    N->>WS: /user/{driverId}/queue/notifications
    WS-->>D: «Айгерім орын сұрады»
```

Соңғы орынға бір уақытта 6 сұрау келгенде тек біреуі `201` алады, қалғаны `409 TRIP_FULL` — бұл `BookingIT` интеграциялық тестінде тексеріледі. Қосымша қорғаныс: дерекқордағы `CHECK (available_seats BETWEEN 0 AND total_seats)` және «бір жолаушыға бір белсенді брондау» уникалды индексі ([ADR-0002](adr/0002-pessimistic-locking-for-seats.md)).

### 4.2. Чат хабарламасы (Mediator)

```mermaid
sequenceDiagram
    autonumber
    actor A as Жолаушы (браузер)
    participant I as StompAuthInterceptor
    participant C as ChatController
    participant M as TripChatMediator
    participant B as TripBookings
    participant DB as PostgreSQL
    participant WS as SimpMessagingTemplate
    actor X as Басқа қатысушылар

    A->>I: CONNECT (Authorization: Bearer JWT)
    I->>I: токенді тексеру, пайдаланушы бұғатталмаған ба
    A->>I: SUBSCRIBE /user/queue/chat
    Note over I: Тек өз /user/queue/** — басқа адамның<br/>кезегіне жазылуға болмайды
    A->>C: SEND /app/trips/42/chat {text}
    C->>M: send(42, userId, text)
    M->>B: confirmedPassengerIds(42)
    M->>M: қатысушы ма? чат ашық па? мәтін 1–1000 таңба ма?
    M->>DB: INSERT chat_message
    M->>WS: COMMIT-тен кейін әр қатысушыға жеке
    WS-->>A: /user/queue/chat
    WS-->>X: /user/queue/chat
```

### 4.3. Сапарды бастау

```mermaid
sequenceDiagram
    autonumber
    actor D as Жүргізуші
    participant T as TripService
    participant B as TripBookings (BookingService)
    participant Trip as Trip / TripState
    participant E as Events

    D->>T: POST /api/v1/trips/42/start
    T->>T: lock trip, жүргізуші ме? жөнелтуге ≤ 1 сағат қалды ма?
    T->>B: rejectPending(trip)
    B->>Trip: releaseSeats() әр расталмаған сұрау үшін
    B->>E: BookingEvent(REJECTED) × n
    T->>Trip: start() → OpenState/FullState → IN_PROGRESS
    T->>E: TripEvent(STARTED, confirmedPassengers)
    T-->>D: 200 OK
```

## 5. Қауіпсіздік

- **Аутентификация:** stateless JWT (HS256, `JWT_SECRET` ≥ 32 байт, тек `.env`-те). Әр сұрауда пайдаланушы дерекқордан қайта оқылады, сондықтан бұғатталған аккаунт ескі токенмен де бірден тоқтатылады.
- **Парольдер:** BCrypt (strength 12), 72 байттан ұзын пароль қабылданбайды (BCrypt шектеуі), белгісіз e-mail-да да хэш салыстырылады (уақыт бойынша e-mail-ды анықтауға болмайды).
- **Авторизация:** URL деңгейінде (`/api/v1/admin/**` → ADMIN), әдіс деңгейінде (`@PreAuthorize("hasRole('DRIVER')")`), иелік тексеру сервисте (403).
- **WebSocket:** CONNECT кезінде JWT; SUBSCRIBE тек `/user/queue/**`; SEND тек `/app/**`.
- **Деректер:** жария профильде e-mail мен телефон жоқ; бөтен хабарлама `404` қайтарады (ID-лер ашылмайды); `sort` параметріндегі белгісіз өріс `400`.
- **Құпиялар:** `.env` git-ке түспейді, мысалы `.env.example`-де.

## 6. Деплой

`docker compose up --build` үш контейнер көтереді: `db` (postgis/postgis:16-3.4, healthcheck), `backend` (multi-stage: Maven build → JRE 21, root емес пайдаланушы, healthcheck), `frontend` (Node build → nginx). Іске қосу реті healthcheck арқылы басқарылады.
