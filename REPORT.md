# Отчёт о доработке проекта `medicineapp`

Дата: 20.12.2026

## Что было сделано

Проект `Java/medicineapp` (консольное приложение «Аптека с доставкой» на Java 17, Maven, SQLite) приведён к архитектуре проекта друга `java23` (REST API на сервлетах Jakarta + SQLite, сборка в WAR для Tomcat 10+).

Основные изменения:

1. **Консольный интерфейс заменён на REST API** (контроллер — сервлеты Jakarta, JSON через Jackson).
2. **Проект теперь собирается в WAR** (`target/pharmacy-app.war`) и разворачивается в Tomcat 10.0+ / 10.1 / Jetty 11+.
3. **Добавлена валидация входных данных** и единая обработка ошибок API в JSON (`{"error": "..."}`).
4. **Бизнес-логика заказов сохранена и вынесена в REST-операции**: добавление товара в заказ (списание со склада, увеличение суммы), смена статуса, фильтры по статусу и заказчику.
5. **Обновлён README** — описано развёртывание в Tomcat, все эндпоинты, примеры запросов, коды ответов, схема БД.
6. **Добавлены тестовые данные** (`DemoData`), которые автоматически заполняют пустую БД при первом старте.

## Изменённые файлы

### `medicineapp/pom.xml`
- `packaging` изменён с `jar` на `war`.
- Убран `maven-shade-plugin` (сборка fat-jar) — вместо него `maven-war-plugin` 3.4.0, `finalName = pharmacy-app`.
- Добавлены зависимости:
  - `jakarta.servlet:jakarta.servlet-api:5.0.0` (`provided` — предоставляется Tomcat/Jetty);
  - `org.xerial:sqlite-jdbc` обновлён до `3.46.1.3`;
  - `com.fasterxml.jackson.core:jackson-databind:2.17.2` — JSON;
  - `com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.17.2` — сериализация `LocalDateTime createdAt`;
  - `org.slf4j:slf4j-nop:1.7.36` (`runtime`) — без предупреждений SLF4J.
- Оставлены JUnit 5 и `maven-surefire-plugin`.
- Compiler plugin обновлён до 3.13.0 (`release 17`, кодировка UTF-8).
- Добавлен `jetty-maven-plugin` 11.0.24 для локального запуска `mvn jetty:run` (contextPath `/`).

### `medicineapp/src/main/webapp/WEB-INF/web.xml` (новый)
- Дескриптор Jakarta Web Application 5.0 с `display-name = Pharmacy App`.

### `medicineapp/src/main/java/com/pharmacy/db/DatabaseManager.java`
- Путь к БД теперь учитывает Tomcat: при наличии `catalina.base` файл создаётся в `%CATALINA_BASE%\pharmacy.db`, вне Tomcat — `pharmacy.db` в корне проекта (как раньше).
- Добавлено системное свойство `-Dpharmacy.db.url=jdbc:sqlite:...` для переопределения пути.
- Добавлены явная загрузка драйвера `org.sqlite.JDBC`, `PRAGMA busy_timeout = 5000`, флаг инициализации, метод `getUrl()`.
- Методы `getConnection()` и `initDatabase()` сохранены, схема таблиц не менялась.

### Модели
- `model/OrderStatus.java` (новый) — enum статусов заказа: `NEW`, `IN_PROGRESS`, `DELIVERED`, `CANCELLED` + метод `fromString` (регистр не важен, понятная ошибка для неверного статуса).
- `model/Order.java` — поле `status` изменено со `String` на `OrderStatus`; остальные поля и конструкторы сохранены.

### Репозитории
- `repository/OrderRepository.java` — сохранение/чтение статуса через `OrderStatus`, добавлен метод `findByStatus(OrderStatus)` для фильтра `GET /api/orders?status=...`.

### Сервисы и бизнес-логика
- `service/Validation.java` (новый) — общие проверки входных данных (`requireText`, `trimToNull`).
- `service/NotFoundException.java` (новый) — «объект не найден» → HTTP 404.
- `service/ConflictException.java` (новый) — конфликт состояния (нет товара на складе, товар уже в заказе) → HTTP 409.
- `service/CustomerService.java` — добавлены синглтон `getInstance()`, валидация (`name` обязательно, строки обрезаются).
- `service/SupplierService.java` — добавлены синглтон `getInstance()`, валидация (`name` обязательно).
- `service/ProductService.java` — добавлены синглтон `getInstance()`, валидация (`name`, `price >= 0`, `quantity >= 0`, поставщик должен существовать, если указан); в конструктор добавлен `SupplierRepository`.
- `service/OrderService.java`:
  - синглтон `getInstance()`;
  - `createOrder` проверяет обязательность `customerId`, существование заказчика и адрес доставки;
  - `addProductToOrder` проверяет заказ/товар (`404`), наличие на складе и повторное добавление (`409`), уменьшает остаток на 1 и увеличивает `totalAmount`;
  - `updateStatus` валидирует статус через `OrderStatus.fromString`;
  - добавлен `updateOrder(id, order)` для `PUT /api/orders/{id}` (проверка ссылок, сохранение `createdAt`);
  - добавлен `getOrdersByStatus(status)`.
- `controller/ConsoleController.java` — обновлён вызов конструктора `ProductService` (передаётся `SupplierRepository`). Консольный режим сохранён и компилируется.

### Веб-слой `medicineapp/src/main/java/com/pharmacy/web/` (новый пакет)
- `BaseServlet.java` — базовый сервлет: обработка исключений (`ApiException` → свой статус, `NotFoundException` → 404, `ConflictException` → 409, `IllegalArgumentException` → 400, остальные → 500), разбор id из URL, проверки пути, маршрутизация `PATCH` (работает на Tomcat 10.0 и 10.1).
- `ApiException.java` — исключение с HTTP-статусом (`notFound`, `methodNotAllowed`).
- `ErrorResponse.java` — запись `{"error": "..."}`.
- `JsonUtil.java` — Jackson `ObjectMapper` с `JavaTimeModule`, отключением `WRITE_DATES_AS_TIMESTAMPS`, регистронезависимыми enum и игнорированием неизвестных полей; чтение/запись JSON и ошибок.
- `AppContextListener.java` — `@WebListener`: при старте контейнера вызывает `DatabaseManager.initDatabase()` и `DemoData.seed()`, пишет лог.
- `CustomerServlet.java` — `@WebServlet("/api/customers/*")`: CRUD.
- `SupplierServlet.java` — `@WebServlet("/api/suppliers/*")`: CRUD.
- `ProductServlet.java` — `@WebServlet("/api/products/*")`: CRUD + фильтр `?supplierId=`.
- `OrderServlet.java` — `@WebServlet("/api/orders/*")`: список, фильтры `?status=` и `?customerId=`, получение по id, создание, полное обновление `PUT`, удаление, а также:
  - `POST /api/orders/{id}/products` — добавить товар в заказ;
  - `PATCH /api/orders/{id}/status` — сменить статус.
- `ProductRefRequest.java`, `StatusRequest.java` — DTO тел запросов для добавления товара и смены статуса.

### `medicineapp/src/main/java/com/pharmacy/DemoData.java` (новый)
- При первом запуске добавляет 2 заказчиков, 2 поставщиков, 3 товара и 1 заказ (если таблицы пусты). Повторно данные не дублируются.

### `README.md` (корневой, переписан)
- Описание стало соответствовать REST API-версии: сущности, архитектура, требования, сборка WAR, запуск через Jetty, **пошаговое развёртывание в Tomcat 10+**, таблицы всех эндпоинтов, тела запросов, коды ответов, примеры PowerShell/curl, схема БД и расположение файла БД, тестовые данные, упоминание сохранённого консольного режима.

## Добавленные REST-эндпоинты (кратко)

| Ресурс | Методы |
|--------|--------|
| `/api/customers` | `GET`, `POST` |
| `/api/customers/{id}` | `GET`, `PUT`, `DELETE` |
| `/api/suppliers` | `GET`, `POST` |
| `/api/suppliers/{id}` | `GET`, `PUT`, `DELETE` |
| `/api/products` (+ `?supplierId=`) | `GET`, `POST` |
| `/api/products/{id}` | `GET`, `PUT`, `DELETE` |
| `/api/orders` (+ `?status=`, `?customerId=`) | `GET`, `POST` |
| `/api/orders/{id}` | `GET`, `PUT`, `DELETE` |
| `/api/orders/{id}/products` | `POST` |
| `/api/orders/{id}/status` | `PATCH` |

Коды: `200`, `201`, `204`, `400`, `404`, `405`, `409`, `500`.

## Как собрать и подключить Tomcat

```powershell
cd "C:\Users\IvDen\OneDrive\Рабочий стол\Java\medicineapp"
mvn clean package
```

Результат: `medicineapp\target\pharmacy-app.war`. Скопировать его в `%CATALINA_HOME%\webapps\`, запустить `%CATALINA_HOME%\bin\startup.bat` и открыть:

```text
http://localhost:8080/pharmacy-app/api/customers
```

Нужен **Tomcat 10.0+ (рекомендуется 10.1)** или Jetty 11+ — Tomcat 9 не подойдёт, так как проект на `jakarta.servlet`, а не на старом `javax.servlet`. В проекте друга Tomcat так же не встроен в приложение: он внешний контейнер, а в `pom.xml` подключается только `jakarta.servlet-api` со scope `provided` и сборка WAR. Сделано аналогично.

## Проверка

- `mvn clean package` — **BUILD SUCCESS**, собран `target/pharmacy-app.war`; в WAR нет `jakarta.servlet-api` (корректно, `provided`), есть `WEB-INF/lib` с Jackson, Jackson JSR-310, sqlite-jdbc, slf4j.
- Приложение запущено локально через `mvn jetty:run` на временной БД (`-Dpharmacy.db.url=...`), проверены:
  - автосоздание схемы и заполнение `DemoData`;
  - CRUD заказчиков, поставщиков, товаров, заказов;
  - фильтры `products?supplierId=`, `orders?status=`, `orders?customerId=`;
  - добавление товара в заказ (уменьшение остатка, рост `totalAmount`), повторное добавление (`409`), отсутствующий товар/заказ (`404`);
  - смена статуса через `PATCH` (включая регистр «delivered»), неверный статус (`400`);
  - коды `400/404/405/409`, заголовок `Location` при создании, JSON-формат ошибок, `Content-Type: application/json; charset=utf-8`;
  - сохранение `createdAt` при `PUT` заказа.
- На компьютере Tomcat не обнаружен, поэтому фактическое развёртывание проверялось на Jetty 11.0.24 (тот же стандарт Jakarta Servlet 5.0); WAR готов для Tomcat 10+.

## Примечание

Изменения находятся в рабочей копии git-репозитория `Java` и **не закоммичены/не отправлены** на GitHub. При необходимости можно закоммитить:

```powershell
cd "C:\Users\IvDen\OneDrive\Рабочий стол\Java"
git add -A
git commit -m "Stage 3: REST API on Jakarta servlets, WAR for Tomcat, validation, docs"
```
