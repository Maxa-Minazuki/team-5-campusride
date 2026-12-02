# CampusRide API

- Базалық жол: `/api/v1`, формат: JSON, уақыт: ISO-8601 UTC (`2026-12-02T03:00:00Z`)
- Аутентификация: `Authorization: Bearer <token>` (`/auth/login` немесе `/auth/register` береді)
- Интерактивті құжаттама: http://localhost:8080/swagger-ui.html, спецификация: [openapi.yaml](openapi.yaml)
- Postman / Bruno: `openapi.yaml` файлын импорттаңыз (Import → OpenAPI).

## Эндпоинттер

| Әдіс | Жол | Рөл | Сипаттама | Сәтті |
|---|---|---|---|---|
| POST | `/auth/register` | — | Тіркелу (PASSENGER/DRIVER) | 201 |
| POST | `/auth/login` | — | Кіру | 200 |
| GET | `/faculties` | — | Факультеттер тізімі | 200 |
| GET | `/users/me` | кез келген | Өз профилі | 200 |
| PUT | `/users/me` | кез келген | Профильді өзгерту | 200 |
| GET | `/users/{id}` | кез келген | Жария профиль (e-mail/телефонсыз) | 200 |
| GET | `/users/{id}/ratings` | кез келген | Алынған бағалар | 200 |
| GET | `/vehicles/my` | DRIVER | Өз көліктері | 200 |
| POST | `/vehicles` | DRIVER | Көлік қосу | 201 |
| DELETE | `/vehicles/{id}` | DRIVER | Көлікті өшіру | 204 |
| GET | `/trips` | кез келген | Іздеу (төменде) | 200 |
| POST | `/trips` | DRIVER | Сапар жариялау | 201 |
| GET | `/trips/my` | DRIVER | Өз сапарлары | 200 |
| GET | `/trips/{id}` | кез келген | Сапар + қарап отырған адамның құқықтары | 200 |
| GET | `/trips/{id}/participants` | қатысушы | Жүргізуші және расталған жолаушылар | 200 |
| POST | `/trips/{id}/start` | иесі | OPEN/FULL → IN_PROGRESS | 200 |
| POST | `/trips/{id}/complete` | иесі | IN_PROGRESS → COMPLETED | 200 |
| POST | `/trips/{id}/cancel` | иесі | OPEN/FULL → CANCELLED | 200 |
| POST | `/trips/{id}/bookings` | PASSENGER, DRIVER | Орын сұрау | 201 |
| GET | `/trips/{id}/bookings` | иесі | Сапардың барлық сұраулары | 200 |
| GET | `/bookings/my` | кез келген | Өз брондаулары | 200 |
| POST | `/bookings/{id}/confirm` | сапар иесі | Растау | 200 |
| POST | `/bookings/{id}/reject` | сапар иесі | Бас тарту | 200 |
| POST | `/bookings/{id}/cancel` | брондау иесі | Болдырмау | 200 |
| GET | `/trips/{id}/messages` | қатысушы | Чат тарихы (жаңасы бірінші) | 200 |
| POST | `/trips/{id}/messages` | қатысушы | Хабарлама жіберу | 201 |
| POST | `/trips/{id}/ratings` | қатысушы | Бағалау | 201 |
| GET | `/notifications` | кез келген | Хабарламалар | 200 |
| GET | `/notifications/unread-count` | кез келген | Оқылмағандар саны | 200 |
| POST | `/notifications/{id}/read` | иесі | Оқылды | 204 |
| POST | `/notifications/read-all` | кез келген | Барлығы оқылды | 204 |
| GET | `/geo/search?q=&lang=` | кез келген | Мекенжай іздеу (OpenStreetMap) | 200 |
| GET | `/geo/reverse?lat=&lng=&lang=` | кез келген | Нүктенің мекенжайы | 200 / 204 |
| POST | `/trips/{id}/complaints` | қатысушы | Басқа қатысушыға шағым | 201 |
| POST | `/trips/{id}/share` | қатысушы | Сапардың жария сілтемесі | 200 |
| GET | `/public/trips/{token}` | — | Сілтеме бойынша сапар (байланыс деректерісіз) | 200 |
| GET | `/telegram` | кез келген | Telegram боты қолжетімді ме, қосылған ба | 200 |
| POST | `/telegram/link` | кез келген | Ботты қосатын бір реттік t.me сілтемесі | 200 |
| DELETE | `/telegram/link` | кез келген | Telegram хабарламаларын өшіру | 204 |
| GET | `/admin/complaints?status=OPEN` | ADMIN | Шағымдар | 200 |
| POST | `/admin/complaints/{id}/resolve` | ADMIN | Шағым қаралды | 200 |
| GET | `/admin/stats` | ADMIN | Статистика | 200 |
| GET | `/admin/users` | ADMIN | Пайдаланушылар | 200 |
| PATCH | `/admin/users/{id}/status` | ADMIN | Бұғаттау / бұғаттан шығару | 200 |

Тізімдер пагинацияланған: `?page=0&size=20` (макс. 50), жауап `{ content, page, size, totalElements, totalPages }`.

### Іздеу параметрлері

`GET /api/v1/trips?originLat=43.2026&originLng=76.8913&radiusKm=3&date=2026-12-02&seats=1&strategy=nearest`

| Параметр | Сипаттама |
|---|---|
| `originLat`, `originLng` | Отыру нүктесі (екеуі бірге) |
| `destinationLat`, `destinationLng` | Баратын жер (екеуі бірге) |
| `radiusKm` | 0,5–50, әдепкі 3 |
| `date` | Алматы уақытымен күн |
| `seats` | Ең аз бос орын, әдепкі 1 |
| `strategy` | `nearest` (нүкте міндетті), `earliest`, `faculty`; әдепкі: нүкте бар болса `nearest`, болмаса `earliest` |

## Мысалдар

```http
POST /api/v1/auth/login
Content-Type: application/json

{ "email": "aigerim@campus.edu.kz", "password": "Campus2026" }
```

```json
{ "token": "eyJhbGciOiJIUzI1NiJ9...", "tokenType": "Bearer", "expiresIn": 43200,
  "user": { "id": 5, "email": "aigerim@campus.edu.kz", "fullName": "Айгерім Нұрланқызы",
            "role": "PASSENGER", "rating": 5.0, "ratingCount": 1 } }
```

```http
POST /api/v1/trips/3/bookings
Authorization: Bearer <token>
Content-Type: application/json

{ "seats": 1 }
```

```json
HTTP/1.1 409 Conflict
{ "timestamp": "2026-12-01T03:00:00Z", "status": 409, "error": "Conflict",
  "code": "TRIP_FULL", "message": "No free seats left in this trip", "path": "/api/v1/trips/3/bookings" }
```

## Қателер

Барлық қате бір форматта: `timestamp, status, error, code, message, path` және валидацияда `violations: [{ field, message }]`.

| Код | HTTP | Мағынасы |
|---|---|---|
| `VALIDATION_FAILED`, `MALFORMED_REQUEST` | 400 | Өрістер қате / JSON бұзылған |
| `EMAIL_DOMAIN_NOT_ALLOWED`, `ROLE_NOT_ALLOWED`, `PASSWORD_TOO_LONG` | 400 | Тіркелу ережелері |
| `OWN_TRIP`, `SELF_RATING`, `INVALID_RATEE`, `ORIGIN_REQUIRED`, `UNKNOWN_STRATEGY`, `ROUTE_TOO_SHORT`, `DEPARTURE_TOO_SOON`, `INVALID_SEATS` | 400 | Бизнес-ереже |
| `UNAUTHORIZED`, `BAD_CREDENTIALS` | 401 | Токен жоқ / жарамсыз, қате құпиясөз |
| `FORBIDDEN`, `NOT_TRIP_DRIVER`, `NOT_PARTICIPANT`, `NOT_BOOKING_OWNER`, `ACCOUNT_BLOCKED` | 403 | Құқық жоқ |
| `TRIP_NOT_FOUND`, `BOOKING_NOT_FOUND`, `NOTIFICATION_NOT_FOUND`, `SHARE_NOT_FOUND`, `COMPLAINT_NOT_FOUND` | 404 | Табылмады |
| `TOO_MANY_ATTEMPTS` | 429 | 5 сәтсіз кіруден кейін 15 минут күту (`Retry-After` тақырыбы) |
| `TRIP_FULL`, `NOT_ENOUGH_SEATS`, `ALREADY_BOOKED`, `TRIP_NOT_BOOKABLE`, `TRIP_DEPARTED`, `TRIP_NOT_EDITABLE`, `TRIP_ILLEGAL_TRANSITION`, `BOOKING_ILLEGAL_TRANSITION`, `TOO_EARLY_TO_START`, `CHAT_CLOSED`, `ALREADY_RATED`, `EMAIL_TAKEN`, `PLATE_TAKEN`, `VEHICLE_IN_USE` | 409 | Ағымдағы күймен қақтығыс |

## WebSocket (STOMP)

- Endpoint: `ws://localhost:3000/ws` (nginx арқылы) немесе `ws://localhost:8080/ws`
- CONNECT header: `Authorization: Bearer <token>`
- Жазылу (тек өз кезектері): `/user/queue/chat`, `/user/queue/notifications`, `/user/queue/errors`
- Жіберу: `/app/trips/{tripId}/chat`, денесі `{ "text": "..." }`

Хабарлама форматы `ChatMessageResponse`: `{ id, tripId, senderId, senderName, content, system, createdAt }`. Жүйелік хабарламада `content` = `PASSENGER_JOINED|Айгерім` сияқты код (фронтенд аударады).
