# Edu Platform — учебная платформа на Spring Boot + Hibernate/JPA + PostgreSQL

Хранит структуру курсов и материалов, пользователей (студенты / преподаватели / админы) и процессы обучения:
запись на курс, домашние задания, тесты, отзывы, уведомления и аналитику успеваемости.

* Java 17, Spring Boot 3.3, Spring Data JPA (Hibernate 6), PostgreSQL 16
* REST API + Swagger UI
* 16 сущностей, связи 1:1, 1:M, M:M, ленивая загрузка по умолчанию
* 67 автоматических тестов (юнит + интеграционные), Docker

---

## 1. Быстрый старт

### Вариант A — Docker Compose (проще всего)

```bash
docker compose up --build
```

Поднимутся PostgreSQL и приложение. Открыть: <http://localhost:8080/swagger-ui.html> (Swagger).
Демо-данные создаются автоматически при первом запуске.

### Вариант B — локально

1. Установите JDK 17+ и Maven 3.9+, запустите PostgreSQL и создайте БД:

   ```sql
   CREATE USER edu WITH PASSWORD 'edu';
   CREATE DATABASE eduplatform OWNER edu;
   ```
2. Запуск (профиль `dev` включён по умолчанию, схема создаётся автоматически):

   ```bash
   mvn spring-boot:run
   ```

Параметры подключения можно переопределить переменными окружения (см. ниже).

## 2. Конфигурация и профили

Параметры не хардкодятся — они читаются из `application*.yml`, а значения задаются переменными окружения.

| Переменная          | Назначение                          | По умолчанию (только dev)                        |
|---------------------|-------------------------------------|--------------------------------------------------|
| `DB_URL`            | JDBC URL                            | `jdbc:postgresql://localhost:5432/eduplatform`   |
| `DB_USERNAME`       | пользователь БД                     | `edu`                                            |
| `DB_PASSWORD`       | пароль БД                           | `edu`                                            |
| `DDL_AUTO`          | `spring.jpa.hibernate.ddl-auto`     | `update`                                         |
| `APP_SEED_ENABLED`  | загрузка демо-данных                | `true` в dev, `false` в prod/test                |
| `SERVER_PORT`       | порт                                | `8080`                                           |
| `SPRING_PROFILES_ACTIVE` | профиль                        | `dev`                                            |

Профили:

* **dev** — локальная разработка: SQL в логах, демо-данные включены.
* **prod** — `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` обязательны и **не имеют значений по умолчанию**; сидер выключен.
* **test** — (`src/test/resources/application-test.yml`) H2 в режиме совместимости с PostgreSQL, схема `create-drop`.

Схема БД создаётся и обновляется Hibernate (`ddl-auto=update`) на основе JPA-моделей.


## 3. Модель данных (16 сущностей)

```
User ─1:1─ Profile
User ─1:M─ Course (преподаватель)          Category ─1:M─ Course
User ─1:M─ Enrollment ─M:1─ Course         (M:M студент↔курс с атрибутами: дата, статус)
Course ─M:M─ Tag (таблица course_tag)
Course ─1:M─ CourseModule ─1:M─ Lesson ─1:M─ Assignment ─1:M─ Submission ─M:1─ User
CourseModule ─1:1─ Quiz ─1:M─ Question ─1:M─ AnswerOption
Quiz ─1:M─ QuizSubmission ─M:1─ User
Course ─1:M─ CourseReview ─M:1─ User
User ─1:M─ Notification
```

`User, Profile, Category, Tag, Course, CourseModule, Lesson, Assignment, Submission, Enrollment, Quiz, Question,
AnswerOption, QuizSubmission, CourseReview, Notification`.

### Ленивая загрузка (Lazy) — как это устроено

* Все `@OneToMany`, `@ManyToMany` **и** `@ManyToOne` объявлены с `fetch = LAZY`.
* `spring.jpa.open-in-view=false` — сессия закрывается при выходе из транзакции сервиса,
  поэтому обращение к ленивой связи «снаружи» даёт `LazyInitializationException`.
  Это намеренно: см. `LazyLoadingIntegrationTest` — тест воспроизводит проблему и показывает три решения:
  1. `@EntityGraph` в репозитории (`CourseRepository.findDetailedById`);
  2. транзакция вокруг обращения к данным (`@Transactional` / `TransactionTemplate`);
  3. сервисы возвращают **DTO**, собранные внутри транзакции (так сделаны все REST-ответы).
* `default_batch_fetch_size=16` смягчает проблему N+1 при подгрузке коллекций.
* Нюанс: `mappedBy`-сторона `@OneToOne` (например, `User.profile`) Hibernate без bytecode-enhancement всё равно
  загружает сразу — иначе он не может узнать, `null` там или объект.

## 4. Архитектура

```
com.example.eduplatform
├── domain/       JPA-сущности и enum'ы (BaseEntity: id + equals/hashCode по id)
├── repository/   Spring Data JpaRepository (16 шт.), @EntityGraph и @Query
├── service/      бизнес-логика; транзакции; возвращают DTO
│                 EntityLookup (поиск по id -> 404), QuizScorer / QuizRequestValidator (чистая логика)
├── dto/          record'ы запросов/ответов с Bean Validation
├── web/          @RestController'ы (тонкие, без логики)
├── exception/    доменные исключения + GlobalExceptionHandler (@RestControllerAdvice) + ApiError
└── config/       OpenAPI, DataSeeder (демо-данные)
```

Принципы: слои Controller → Service → Repository; внедрение зависимостей через конструктор; DRY (`EntityLookup`,
универсальные DTO для справочников); SRP (подсчёт баллов и валидация теста вынесены из сервиса и тестируются отдельно).

## 5. Бизнес-правила

| Сценарий | Правила |
|----------|---------|
| Создание курса | категория и преподаватель обязательны; преподаватель — роль `TEACHER`/`ADMIN`; теги опциональны |
| Модули / уроки | порядковый номер модуля уникален в курсе (409) |
| Запись на курс | только студент; повторная запись — 409; можно отписаться; можно завершить курс (`COMPLETED`) |
| Создание задания | студенты курса получают уведомление |
| Сдача решения | студент записан на курс (иначе 422); дедлайн не прошёл (иначе 422); одно решение на задание (409) |
| Проверка | оценка `0..maxScore` (иначе 422); студент получает уведомление |
| Тест | один тест на модуль; `SINGLE_CHOICE` — ровно 1 правильный, `MULTIPLE_CHOICE` — ≥ 1; студент записан на курс; несколько попыток; вопрос засчитан, только если выбран точный набор правильных вариантов; результат — процент; порог `passingScore` |
| Отзыв | только записанный студент; рейтинг 1..5; один отзыв на курс (409) |

## 6. REST API

Базовый путь `/api`, формат JSON. Интерактивная документация: **Swagger UI** `/swagger-ui.html`, спецификация `/v3/api-docs`.

### Пользователи
| Метод | URL | Описание |
|-------|-----|----------|
| POST | `/users` | создать (201), опционально с профилем |
| GET | `/users?role=STUDENT` | список |
| GET / PUT / DELETE | `/users/{id}` | получить / обновить / удалить |
| PUT | `/users/{id}/profile` | создать или изменить профиль |
| GET | `/users/{id}/courses` | курсы студента (записи) |
| GET | `/users/{id}/assignments` | задания студента со статусом сдачи и оценкой |
| GET | `/users/{id}/submissions` | решения студента |
| GET | `/users/{id}/quiz-results` | результаты тестов |
| GET | `/users/{id}/progress` | успеваемость (курсы, % за задания, средний балл за тесты) |
| GET | `/users/{id}/notifications` | уведомления |
| POST | `/notifications/{id}/read` | отметить прочитанным |

### Категории и теги
`POST/GET /categories`, `GET/PUT/DELETE /categories/{id}`; `POST/GET /tags`, `GET/PUT/DELETE /tags/{id}`.

### Курсы и материалы
| Метод | URL | Описание |
|-------|-----|----------|
| POST | `/courses` | создать курс (категория, преподаватель, теги) |
| GET | `/courses?categoryId=&teacherId=&tagId=` | список с фильтрами |
| GET | `/courses/{id}` | курс со структурой: модули → уроки, id теста |
| PUT / DELETE | `/courses/{id}` | обновить / удалить (каскадно) |
| POST | `/courses/{id}/modules` | добавить модуль |
| GET / PUT / DELETE | `/modules/{id}` | модуль |
| POST | `/modules/{id}/lessons` | добавить урок |
| GET / PUT / DELETE | `/lessons/{id}` | урок |

### Запись на курс
| Метод | URL | Описание |
|-------|-----|----------|
| POST | `/courses/{id}/enroll?user={userId}` | записать (201 / 409) |
| DELETE | `/courses/{id}/enroll?user={userId}` | отписать (204) |
| POST | `/courses/{id}/complete?user={userId}` | завершить курс |
| GET | `/courses/{id}/students` | студенты курса |

### Задания и решения
| Метод | URL | Описание |
|-------|-----|----------|
| POST / GET | `/lessons/{id}/assignments` | создать / список заданий урока |
| GET / PUT / DELETE | `/assignments/{id}` | задание |
| POST | `/assignments/{id}/submit` | сдать решение `{studentId, content}` |
| GET | `/assignments/{id}/submissions` | решения по заданию |
| GET | `/submissions/{id}` | решение |
| PUT | `/submissions/{id}/grade` | оценить `{score, feedback}` |

### Тесты
| Метод | URL | Описание |
|-------|-----|----------|
| POST | `/modules/{id}/quiz` | создать тест с вопросами и вариантами |
| GET | `/quizzes/{id}` | тест для прохождения (без признаков правильности) |
| DELETE | `/quizzes/{id}` | удалить |
| POST | `/quizzes/{id}/attempts` | пройти: `{studentId, answers: {"<questionId>": [<optionId>, ...]}}` |
| GET | `/quizzes/{id}/results` | все результаты |
| GET | `/quizzes/{id}/stats` | число попыток, средний балл, доля прошедших |

### Отзывы и аналитика
`POST/GET /courses/{id}/reviews`, `DELETE /reviews/{id}`, `GET /analytics/leaderboard?limit=10`.

### Формат ошибок

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/users", "fieldErrors": { "email": "must be a well-formed email address" } }
```

| Код | Когда |
|-----|-------|
| 400 | ошибка валидации, битый JSON, неверный тип параметра |
| 404 | сущность не найдена |
| 409 | дубликаты (e-mail, запись, решение, отзыв, номер модуля, нарушение ограничения БД) |
| 422 | нарушение бизнес-правила (не записан на курс, дедлайн, оценка выше максимума, роль) |
| 500 | непредвиденная ошибка |

### Примеры

```bash
# записать студента 3 на курс 1
curl -X POST "localhost:8080/api/courses/1/enroll?user=3"

# сдать решение
curl -X POST localhost:8080/api/assignments/1/submit -H 'Content-Type: application/json' \
     -d '{"studentId":3,"content":"my solution"}'

# оценить
curl -X PUT localhost:8080/api/submissions/1/grade -H 'Content-Type: application/json' \
     -d '{"score":90,"feedback":"Good"}'

# пройти тест (id вопросов и вариантов берутся из GET /api/quizzes/1)
curl -X POST localhost:8080/api/quizzes/1/attempts -H 'Content-Type: application/json' \
     -d '{"studentId":3,"answers":{"1":[1],"2":[4,5]}}'
```

## 7. Демо-данные

В профиле `dev` при пустой БД `DataSeeder` создаёт: 2 преподавателей (id 1, 2), 3 студентов (id 3–5), администратора,
3 категории, 4 тега, 2 курса (с модулями и уроками), задания, тест, записи, решения (одно уже оценено),
результаты тестов и отзывы. Повторный запуск данные не дублирует. Отключить: `APP_SEED_ENABLED=false`.

## 8. Тестирование

```bash
cd spring-app
mvn test      # все тесты (профиль test, H2 в режиме PostgreSQL, Docker не нужен)
mvn verify    # + отчёт покрытия JaCoCo: target/site/jacoco/index.html
```

| Набор | Тип | Что проверяет |
|-------|-----|---------------|
| `RepositoryCrudIntegrationTest` | интеграционный | создание схемы, CRUD, каскады (1:1, 1:M), удаление с зависимостями, M:M, уникальные ограничения |
| `LazyLoadingIntegrationTest` | интеграционный | воспроизведение `LazyInitializationException` и три способа решения |
| `EnrollmentServiceIntegrationTest` | интеграционный | запись, дубликаты, отписка, списки, завершение |
| `AssignmentServiceIntegrationTest` | интеграционный | создание, сдача, повтор, дедлайн, оценка, уведомления, представление студента |
| `QuizServiceIntegrationTest` | интеграционный | создание, прохождение, пороги, статистика, 1:1 модуль–тест |
| `PlatformApiIntegrationTest` | интеграционный (MockMvc) | REST-сценарии, коды ответов 201/204/400/404/409/422, формат ошибок |
| `DataSeederIntegrationTest` | интеграционный | демо-данные «из коробки» |
| `QuizScorerTest`, `QuizRequestValidatorTest`, `EnrollmentServiceTest`, `AssignmentServiceTest` | юнит (Mockito) | чистая логика без БД |

Всего 67 тестов.
Тестовый профиль использует H2; при желании тот же набор можно прогнать на реальном PostgreSQL, задав
`DB_URL/DB_USERNAME/DB_PASSWORD` и заменив профиль.

## 9. Docker и CI

* `Dockerfile` — многоступенчатая сборка (Maven → JRE 17), запуск от непривилегированного пользователя.
* `docker-compose.yml` — PostgreSQL с healthcheck + приложение; параметры берутся из `.env`.
