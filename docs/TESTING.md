# Тестілеу стратегиясы

Тестілеу пирамидасы: көп жылдам unit-тест → азырақ integration-тест → бірнеше e2e-сценарий. Барлығы GitHub Actions-та әр push пен PR-да іске қосылады; «қызыл» CI болса, merge жасауға болмайды.

| Деңгей | Құрал | Саны | Не тексеріледі |
|---|---|---|---|
| Backend unit | JUnit 5, Mockito, AssertJ | **89** | Әр паттерн (күй өтулері, Builder ережелері, стратегиялар реті, медиатор жеткізуі, адаптер түрлендіруі), сервистер ережелері, JWT, auth |
| Backend integration | Spring Boot Test, MockMvc, **Testcontainers** (PostGIS) | **15** | Нақты дерекқормен REST, рөлдер мен иелік, PostGIS радиус іздеу, **6 қатар брондау**, басталмаған сапарды автоматты болдырмау, оқиғалар → хабарламалар, валидация форматы, OpenAPI |
| Frontend unit | Vitest, Testing Library | **19** | API клиенті (токен, қате форматы, 401 → шығу), аудармалардың толықтығы, Алматы уақыты, билет компоненті |
| E2E | Playwright (docker compose стекіне қарсы) | **2** | Жолаушы сапар тауып орын сұрайды; жүргізуші растайды және чатта жазады |

## Іске қосу

```bash
cd backend
./mvnw test            # тек unit-тесттер (Docker қажет емес)
./mvnw verify          # Checkstyle + unit + integration + JaCoCo есебі (Docker қажет)

cd frontend
npm test               # Vitest
docker compose up -d --build --wait   # түбірлік қалтадан
npx playwright test    # e2e, http://localhost:3000
```

## Жабу

JaCoCo есебі `verify` фазасында unit және integration тесттерін біріктіреді: `backend/target/site/jacoco/index.html`.

| Аймақ | Жолдар |
|---|---|
| Бүкіл backend | **88%** |
| Сервис / домен қабаты (сервистер, State, Strategy, Builder, Mediator, listener-лер, adapter) | **91%** |

CI әр іске қосуда жабу пайызын Summary бетіне жазады және толық есепті артефакт ретінде сақтайды.

## Тест сапасы ережелері

- AAA құрылымы және сипаттайтын атаулар: `shouldReturn409_whenSlotAlreadyBooked` стилі, мысалы `shouldGiveLastSeatToExactlyOnePassenger_underConcurrentRequests`.
- Тесттер бір-біріне тәуелді емес: integration тесттер әр тест алдында кестелерді тазалайды (`TRUNCATE ... RESTART IDENTITY`), unit тесттер mock қолданады.
- Уақытқа тәуелді ережелер `Clock` бины арқылы тексеріледі (`Clock.fixed`), `Instant.now()` тікелей шақырылмайды.
- «Бақытты жолмен» қатар шекаралық және қате жағдайлар: 72 байттан ұзын пароль, ұқсас домен (`fakeedu.kz`), бөтен адамның әрекеті, күй бұзылған өтулер.
- Assert-сіз «бос» тест жоқ.

## Маңызды сценарийлер және қай тест тексереді

| Сценарий | Тест |
|---|---|
| Соңғы орынға 6 қатар сұрау → 1 сәтті, 5 × 409 | `BookingIT` |
| Толық сапардағы болдырмау сапарды қайта ашады және іздеуде көрсетеді | `BookingIT`, `BookingServiceTest` |
| Сапар басталғанда расталмаған сұраулар қабылданбайды, орын қайтарылады | `BookingIT`, `BookingServiceTest`, `TripServiceTest` |
| Бұғатталған пайдаланушының ескі токені бірден жарамсыз | `AuthIT` |
| Брондауын болдырмаған жолаушы чат хабарламасын алмайды | `TripChatMediatorTest` |
| Жолаушы басқа жолаушыны бағалай алмайды | `RatingServiceTest` |
| PostGIS радиусы сыртындағы сапар табылмайды | `TripFlowIT` |
| Геокодинг провайдері құласа, 500 емес, бос нәтиже | `GeocodingTest` |
