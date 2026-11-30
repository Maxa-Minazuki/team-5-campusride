# Pattern Report — CampusRide

Жобада **7 паттерн** қолданылған: Creational тобынан 2, Structural тобынан 1, Behavioral тобынан 4. Әр паттерн бойынша: шешілетін мәселе, неліктен дәл осы паттерн, UML кластар диаграммасы, кодқа сілтеме, паттернсіз не бұзылатыны, баламалары мен кемшіліктері.

| # | Паттерн | Топ | Негізгі класс | Тест |
|---|---|---|---|---|
| 1 | State | Behavioral | `trip/TripState` | `TripStateTest` (13 тест) |
| 2 | Strategy | Behavioral | `trip/matching/RideMatchingStrategy` | `RideMatchingStrategyTest` |
| 3 | Mediator | Behavioral | `chat/TripChatMediator` | `TripChatMediatorTest` |
| 4 | Observer | Behavioral | `booking/BookingEvent`, `trip/TripEvent` + listener-лер | `NotificationEventListenerTest`, `BookingIT` |
| 5 | Builder | Creational | `trip/TripBuilder` | `TripBuilderTest` |
| 6 | Singleton (DI арқылы) | Creational | Spring бин-контейнері, `TripStates` | — |
| 7 | Adapter | Structural | `geo/NominatimGeocodingAdapter` | `GeocodingTest` |

---

## 1. State — сапардың өмірлік циклі

**Мәселе.** Сапардың 5 күйі бар: `OPEN`, `FULL`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`. Әр күйде рұқсат етілген әрекеттер әртүрлі: толық сапарды брондауға болмайды, басталған сапарды болдырмауға болмайды, аяқталмаған сапарды бағалауға болмайды, соңғы орын брондалғанда сапар өздігінен `FULL` болуы керек, ал орын босағанда қайта `OPEN` болуы керек.

**Шешім.** Әр күй — жеке класс (`OpenState`, `FullState`, `InProgressState`, `CompletedState`, `CancelledState`), олар `TripState` интерфейсін іске асырады. `Trip` сущностьі әрекетті ағымдағы күйге береді: `trip.reserveSeats(n)` → `state().reserveSeats(this, n)`. Интерфейстің әдепкі әдістері әрекетке тыйым салады (409 Conflict), нақты күй тек өзіне рұқсат етілгенін ғана қайта анықтайды.

```mermaid
classDiagram
    class Trip {
        -TripStatus status
        -short availableSeats
        +reserveSeats(int)
        +releaseSeats(int)
        +start()
        +complete()
        +cancel()
        ~changeStatus(TripStatus)
        ~changeAvailableSeats(int)
        ~state() TripState
    }
    class TripState {
        <<interface>>
        +status() TripStatus
        +acceptsBookings() boolean
        +chatOpen() boolean
        +reserveSeats(Trip, int)
        +releaseSeats(Trip, int)
        +start(Trip)
        +complete(Trip)
        +cancel(Trip)
    }
    class TripStates {
        +of(TripStatus) TripState
    }
    TripState <|.. OpenState
    TripState <|.. FullState
    TripState <|.. InProgressState
    TripState <|.. CompletedState
    TripState <|.. CancelledState
    Trip --> TripStates : күйді алады
    TripStates --> TripState
```

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> FULL : соңғы орын брондалды
    FULL --> OPEN : орын босады
    OPEN --> IN_PROGRESS : start
    FULL --> IN_PROGRESS : start
    IN_PROGRESS --> COMPLETED : complete
    OPEN --> CANCELLED : cancel
    FULL --> CANCELLED : cancel
    COMPLETED --> [*]
    CANCELLED --> [*]
```

**Кодта:** [`TripState.java`](../backend/src/main/java/kz/campusride/trip/TripState.java), [`OpenState.java`](../backend/src/main/java/kz/campusride/trip/OpenState.java), [`FullState.java`](../backend/src/main/java/kz/campusride/trip/FullState.java), [`Trip.java`](../backend/src/main/java/kz/campusride/trip/Trip.java).

**Паттернсіз не бұзылар еді?** `BookingService`, `TripService`, `TripChatMediator` және `RatingService` әрқайсысы `if (status == ...)` тексерулерін қайталар еді. Бір жерде тексеруді ұмытсақ, мысалы болдырылмаған сапарды бастауға немесе толық сапарға тағы бір жолаушыны қосуға болар еді. Қазір статус пен орын санағышын өзгерту әдістері package-private: оларды тек күй-кластар шақыра алады, сондықтан ережені айналып өтетін «жасырын сеттер» жоқ.

**Баламалар және кемшіліктері.** `switch` бар enum қарапайым, бірақ әр жаңа әрекетте барлық `switch` өзгереді. Spring StateMachine тым ауыр. State-тің кемшілігі: кластар саны көбейеді (5 күй + интерфейс + реестр).

---

## 2. Strategy — іздеу нәтижесін реттеу

**Мәселе.** Әртүрлі жолаушыға әртүрлі реттеу керек: біреуге отыру нүктесі жақын сапар, біреуге ең ерте жөнелтілетін, ал біреуге өз факультетінің жүргізушісі (ортақ кесте, сенім). Алгоритмдер жиі өзгереді және жаңалары қосылады.

**Шешім.** `RideMatchingStrategy` интерфейсі және үш іске асыру: `NearestPickupStrategy` (`nearest`), `EarliestDepartureStrategy` (`earliest`), `SameFacultyStrategy` (`faculty`). Spring барлық стратегияларды `MatchingStrategyRegistry`-ге жинайды, стратегия API параметрі арқылы таңдалады: `GET /api/v1/trips?strategy=nearest`.

```mermaid
classDiagram
    class TripSearchService {
        +search(viewerId, request) PageResponse
    }
    class MatchingStrategyRegistry {
        -Map~String, RideMatchingStrategy~ strategies
        +get(key) RideMatchingStrategy
    }
    class RideMatchingStrategy {
        <<interface>>
        +key() String
        +requiresOrigin() boolean
        +rank(List~Trip~, MatchingContext) List~Trip~
    }
    TripSearchService --> MatchingStrategyRegistry
    MatchingStrategyRegistry o-- RideMatchingStrategy
    RideMatchingStrategy <|.. NearestPickupStrategy
    RideMatchingStrategy <|.. EarliestDepartureStrategy
    RideMatchingStrategy <|.. SameFacultyStrategy
```

**Кодта:** [`trip/matching/`](../backend/src/main/java/kz/campusride/trip/matching), қолданылуы [`TripSearchService.java`](../backend/src/main/java/kz/campusride/trip/TripSearchService.java).

**Паттернсіз не бұзылар еді?** `TripSearchService` ішінде `if/else` тізбегі өсе берер еді, әр жаңа реттеу іздеу сервисін өзгертуді талап етер еді (Open/Closed бұзылады), ал алгоритмдерді бөлек тестілеу қиын болар еді.

**Қорғауда көрсету.** Жаңа стратегияны (мысалы, «ең арзан») қосу үшін тек бір класс жазылады: `@Component class CheapestStrategy implements RideMatchingStrategy`. `MatchingStrategyRegistry` пен `TripSearchService` өзгермейді.

**Баламалар және кемшіліктері.** SQL `ORDER BY` жылдамырақ, бірақ «факультет бойынша» сияқты бизнес-ережені SQL-ге көшіреді. Кемшілігі: реттеу жадта жүреді, сондықтан кандидаттар саны шектелген (200).

---

## 3. Mediator — сапар чаты

**Мәселе.** Сапар чатында жүргізуші мен бірнеше жолаушы бар. Кім жаза алатыны (тек жүргізуші және **расталған** жолаушылар), чат қашан жабылатыны (сапар аяқталғанда), брондауын болдырмаған жолаушы хабарламаны алмауы керек екені және жүйелік хабарламалар («Айгерім сапарға қосылды») бір жерде шешілуі керек.

**Шешім.** Қатысушылар бір-біріне сілтеме жасамайды. Олар тек `ChatMediator`-мен сөйлеседі. `TripChatMediator` хабарламаның сәтінде бөлменің қатысушыларын анықтайды, құқықтарды тексереді, хабарламаны сақтайды және **әр қатысушыға жеке** (`/user/{id}/queue/chat`) жібереді. Сондықтан брондауды болдырмаған жолаушы келесі хабарламадан бастап ештеңе алмайды, тіпті чат беті ашық тұрса да.

```mermaid
classDiagram
    class ChatMediator {
        <<interface>>
        +send(tripId, senderId, text) ChatMessageResponse
        +announce(tripId, SystemNotice, actorName)
        +history(tripId, userId, pageable) PageResponse
    }
    class TripChatMediator {
        -members(Trip) Set~Long~
        -deliver(Trip, ChatMessage)
    }
    ChatMediator <|.. TripChatMediator
    ChatController --> ChatMediator : REST және STOMP
    ChatEventListener --> ChatMediator : жүйелік хабарламалар
    TripChatMediator --> TripBookings : расталған жолаушылар
    TripChatMediator --> SimpMessagingTemplate : әр қатысушыға жеткізу
```

**Кодта:** [`ChatMediator.java`](../backend/src/main/java/kz/campusride/chat/ChatMediator.java), [`TripChatMediator.java`](../backend/src/main/java/kz/campusride/chat/TripChatMediator.java), [`ChatController.java`](../backend/src/main/java/kz/campusride/chat/ChatController.java).

**Паттернсіз не бұзылар еді?** Қатысушылар тізімі мен құқықтарды контроллер, WebSocket өңдеушісі және брондау сервисі қайталап тексерер еді. Әдеттегі `/topic/trips/{id}` жазылымы қолданылса, кетіп қалған жолаушы хабарламаларды ала берер еді.

**Баламалар және кемшіліктері.** Ортақ топикке жазылу оңайырақ, бірақ қатынасты бақылау әлсіз. Кемшілігі: медиатор «God object» болып кетпеуі керек, сондықтан ол тек чат ережелерін біледі.

---

## 4. Observer — домендік оқиғалар

**Мәселе.** Бір брондау әрекеті бірнеше тәуелсіз реакция тудырады: жүргізушіге хабарлама, чатқа жүйелік хабарлама, WebSocket push. Брондау модулі хабарламалар мен чат туралы білмеуі керек.

**Шешім.** `BookingService` пен `TripService` тек оқиға жариялайды (`BookingEvent`, `TripEvent`). Жазылушылар — `NotificationEventListener` және `ChatEventListener`. Олар `@TransactionalEventListener` арқылы **транзакция сәтті аяқталғаннан кейін** жеке транзакцияда іске қосылады, сондықтан болдырылмаған (rollback) әрекет туралы хабарлама ешқашан жіберілмейді.

```mermaid
classDiagram
    class ApplicationEventPublisher {
        <<Spring>>
        +publishEvent(Object)
    }
    class BookingEvent {
        <<record>>
        +Type type
        +Long tripId
        +Long passengerId
        +Long driverId
    }
    class TripEvent {
        <<record>>
        +Type type
        +List~Long~ passengerIds
    }
    BookingService --> ApplicationEventPublisher : жариялайды
    TripService --> ApplicationEventPublisher : жариялайды
    ApplicationEventPublisher ..> NotificationEventListener : хабарлайды
    ApplicationEventPublisher ..> ChatEventListener : хабарлайды
    NotificationEventListener --> NotificationService
    ChatEventListener --> ChatMediator
```

**Кодта:** [`BookingEvent.java`](../backend/src/main/java/kz/campusride/booking/BookingEvent.java), [`TripEvent.java`](../backend/src/main/java/kz/campusride/trip/TripEvent.java), [`NotificationEventListener.java`](../backend/src/main/java/kz/campusride/notification/NotificationEventListener.java), [`ChatEventListener.java`](../backend/src/main/java/kz/campusride/chat/ChatEventListener.java).

**Паттернсіз не бұзылар еді?** `BookingService` `NotificationService`, `ChatMediator` және WebSocket-ке тікелей тәуелді болар еді. Жаңа арна (e-mail, Telegram) қосу брондау логикасын өзгертуді талап етер еді.

**Баламалар және кемшіліктері.** Kafka/RabbitMQ сенімдірек (кезек, қайталау), бірақ монолит үшін артық. Кемшілігі: оқиғалар ағынын кодтан бақылау қиынырақ, сондықтан оқиға түрлері enum-да анық жазылған.

---

## 5. Builder — сапар құру

**Мәселе.** Сапардың 11 параметрі бар, біреуі міндетті емес (ескертпе), және өрістер арасындағы ережелер бар: орын саны көліктің сыйымдылығынан аспауы керек, бастапқы және соңғы нүкте кемінде 300 м қашық болуы керек, жөнелту уақыты 10 минут пен 30 күн аралығында, көлік жүргізушіге тиесілі болуы керек.

**Шешім.** `Trip.builder()` → `TripBuilder` қадамдап толтырылады, ал `build()` барлық ережені бір жерде тексереді. `Trip` конструкторы `protected`, сондықтан жартылай толтырылған сапар дерекқорға түсе алмайды.

```mermaid
classDiagram
    class TripBuilder {
        +driver(User) TripBuilder
        +vehicle(Vehicle) TripBuilder
        +from(String, GeoPoint) TripBuilder
        +to(String, GeoPoint) TripBuilder
        +departureTime(Instant) TripBuilder
        +seats(int) TripBuilder
        +pricePerSeat(int) TripBuilder
        +notes(String) TripBuilder
        +createdAt(Instant) TripBuilder
        +build() Trip
        -validateParticipants()
        -validateRoute()
        -validateSchedule()
        -validateSeatsAndPrice()
    }
    class Trip {
        #Trip()
        +builder()$ TripBuilder
        ~init(TripBuilder)
    }
    Trip ..> TripBuilder : жасайды
    TripBuilder ..> Trip : build()
    TripService --> TripBuilder
    DemoDataSeeder --> TripBuilder
```

**Кодта:** [`TripBuilder.java`](../backend/src/main/java/kz/campusride/trip/TripBuilder.java), қолданылуы [`TripService.create`](../backend/src/main/java/kz/campusride/trip/TripService.java).

**Паттернсіз не бұзылар еді?** 11 аргументті конструкторда параметрлерді шатастыру оңай (екі `double` координатаны ауыстырып жіберу). Валидация сервис, демо-деректер және тесттер арасында шашырап кетер еді.

**Баламалар және кемшіліктері.** Lombok `@Builder` валидация қоспайды. Bean Validation тек жеке өрістерді тексереді, өрістер арасындағы ережені емес. Кемшілігі: қосымша класс.

---

## 6. Singleton — Spring DI арқылы

**Мәселе.** `JwtService`, `TripChatMediator`, `MatchingStrategyRegistry`, HTTP-клиент (`geocodingRestClient`) сияқты ауыр немесе күйсіз объектілердің бүкіл қосымшада бір данасы жеткілікті. Сапар күйлері (`OpenState`, …) де күйсіз.

**Шешім.** Spring бин-контейнері әдепкі бойынша әр бинді бір рет жасайды (singleton scope) және конструктор арқылы енгізеді. `TripStates` реестрі әр күйдің бір ғана данасын сақтайды.

**Кодта:** кез келген `@Service`/`@Component`, [`TripStates.java`](../backend/src/main/java/kz/campusride/trip/TripStates.java), [`GeocodingConfig.java`](../backend/src/main/java/kz/campusride/config/GeocodingConfig.java).

**Неліктен классикалық `getInstance()` емес?** Жаһандық статикалық күй тесттерде ауыстырылмайды және тәуелділікті жасырады. DI-контейнерде тестте кез келген бинді mock-пен ауыстыруға болады (`BookingServiceTest` `TripRepository`-ді mock-пен ауыстырады).

**Кемшілігі.** Singleton бинде өзгермелі күй сақтауға болмайды (бірнеше ағын). Біздің бинлер күйсіз; жалғыз ортақ құрылым — `NominatimGeocodingAdapter`-дегі кэш — `Collections.synchronizedMap` арқылы қорғалған.

---

## 7. Adapter — сыртқы геокодинг API

**Мәселе.** OpenStreetMap Nominatim координаттарды мәтін ретінде (`"lat": "43.23"`), мекенжайды `display_name` өрісінде қайтарады, өз қателер мінез-құлқы және пайдалану ережелері бар (User-Agent міндетті). Қосымшаның қалған бөлігі осы форматқа тәуелді болмауы керек.

**Шешім.** Қосымша өз интерфейсін анықтайды — `GeocodingPort` (`search`, `reverse`). `NominatimGeocodingAdapter` сыртқы API жауабын `GeoPlace(label, lat, lng)` түріне келтіреді. Провайдер қолжетімсіз болса, адаптер бос нәтиже қайтарады, ал пайдаланушы нүктені картадан таңдай алады (graceful degradation).

```mermaid
classDiagram
    class GeocodingPort {
        <<interface>>
        +search(query, language) List~GeoPlace~
        +reverse(GeoPoint, language) Optional~GeoPlace~
    }
    class NominatimGeocodingAdapter {
        -RestClient client
        -Map cache
        +search(query, language) List~GeoPlace~
        +reverse(GeoPoint, language) Optional~GeoPlace~
    }
    class NominatimPlace {
        <<record>>
        String lat
        String lon
        String displayName
        +toGeoPlace() Optional~GeoPlace~
    }
    GeocodingPort <|.. NominatimGeocodingAdapter
    NominatimGeocodingAdapter ..> NominatimPlace : түрлендіреді
    GeoController --> GeocodingPort
```

**Кодта:** [`GeocodingPort.java`](../backend/src/main/java/kz/campusride/geo/GeocodingPort.java), [`NominatimGeocodingAdapter.java`](../backend/src/main/java/kz/campusride/geo/NominatimGeocodingAdapter.java).

**Паттернсіз не бұзылар еді?** Контроллер Nominatim форматын тікелей талдар еді; провайдерді (2GIS, Google) ауыстыру контроллер мен фронтендті өзгертуді талап етер еді; провайдер құласа, 500 қатесі шығар еді.

**Баламалар және кемшіліктері.** Фронтендтен Nominatim-ге тікелей сұрау жіберуге болады, бірақ онда кэш, тайм-аут, User-Agent саясаты және ауыстыру мүмкіндігі жоғалады. Кемшілігі: қосымша қабат.

---

## SOLID кодтағы мысалдар

| Принцип | Мысал |
|---|---|
| **S** — Single Responsibility | `TripService` сапар циклін, `TripSearchService` тек іздеуді, `TripMapper` тек DTO түрлендіруді орындайды. `BookingService` хабарлама жібермейді — оны listener-лер жасайды. |
| **O** — Open/Closed | Жаңа реттеу — жаңа `RideMatchingStrategy` класы; жаңа хабарлама арнасы — жаңа listener; `TripSearchService` пен `BookingService` өзгермейді. |
| **L** — Liskov Substitution | Кез келген `TripState` `Trip`-ке типті тексерусіз қойылады; рұқсат етілмеген өту құжатталған `ConflictException` лақтырады. Кез келген стратегия бірдей келісімді (сұрыпталған жаңа тізім) сақтайды. |
| **I** — Interface Segregation | `TripBookings` порты сапар модуліне керекті 5 әдісті ғана ашады, бүкіл `BookingService`-ті емес. `GeocodingPort` тек екі әдістен тұрады. |
| **D** — Dependency Inversion | `trip` модулі `TripBookings` интерфейсін анықтайды, ал `booking` модулі оны іске асырады — сапарлардан брондауларға компиляция кезіндегі тәуелділік жоқ. `GeoController` `GeocodingPort`-қа тәуелді, нақты Nominatim-ге емес. |
