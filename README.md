# Pharmacy App — REST API на сервлетах + SQLite

Трёхуровневое Java-приложение для предметной области **аптека с доставкой товаров на дом**.
Консольный интерфейс заменён на **REST API**, фронтенда нет — запросы удобно выполнять в **Postman** или `curl`.

- Контроллер — **сервлеты Jakarta Servlet**.
- Бизнес-логика — сервисы.
- Хранилище — **SQLite** через **JDBC** и драйвер `sqlite-jdbc`.
- JPA/Hibernate/ORM не используются, JSON — через Jackson.
- Приложение собирается в **WAR** и разворачивается в сервлет-контейнере (Tomcat 10+, Jetty 11+ и т.п.).

## Сущности

| Сущность | Поля |
|----------|------|
| `Customer` (заказчик) | id, name, phone, address |
| `Supplier` (поставщик) | id, name, contactPerson, phone |
| `Product` (товар) | id, name, price, quantity, supplierId |
| `Order` (заказ) | id, customerId, productIds, status, totalAmount, deliveryAddress, createdAt |

Статус заказа — enum `OrderStatus`: `NEW`, `IN_PROGRESS`, `DELIVERED`, `CANCELLED`.

## Архитектура

```
com.pharmacy
├── Main                         точка входа старого консольного режима
├── DemoData                     тестовые данные при первом запуске
├── model                        СУЩНОСТИ (Customer, Supplier, Product, Order, OrderStatus)
├── web                          КОНТРОЛЛЕР (сервлеты, JSON API)
│   ├── AppContextListener       инициализация БД при старте контейнера
│   ├── CustomerServlet          /api/customers/*
│   ├── SupplierServlet          /api/suppliers/*
│   ├── ProductServlet           /api/products/*
│   ├── OrderServlet             /api/orders/*
│   ├── BaseServlet              общая обработка ошибок и id из URL
│   ├── JsonUtil                 чтение/запись JSON
│   ├── ApiException             HTTP-ошибки API
│   ├── ErrorResponse            единый формат ошибки {"error": "..."}
│   ├── ProductRefRequest        тело запроса добавления товара в заказ
│   └── StatusRequest            тело запроса смены статуса заказа
├── service                      СЕРВИС (бизнес-логика)
│   ├── CustomerService / SupplierService / ProductService / OrderService
│   ├── Validation               проверки входных данных
│   ├── NotFoundException        объект не найден (HTTP 404)
│   ├── ConflictException        конфликт состояния, например нет на складе (HTTP 409)
│   └── CliService / *CliService старый консольный режим (сохранён)
├── repository                   РЕПОЗИТОРИЙ (данные)
│   ├── CustomerRepository / SupplierRepository / ProductRepository / OrderRepository
│   └── JDBC/SQL: CRUD и выборки
├── db
│   └── DatabaseManager          подключение к SQLite, создание схемы
└── controller
    └── ConsoleController        старый консольный режим (сохранён)
```

Поток вызова: `Servlet → Service → Repository → SQLite`.

## Требования к окружению

- JDK 17+.
- Apache Maven 3.8+.
- Сервлет-контейнер с **Jakarta Servlet**:
  - Tomcat 10.0+ (рекомендуется Tomcat 10.1);
  - Jetty 11+;
  - другой контейнер с поддержкой Jakarta Servlet 5.0+.

> Tomcat 9 не подойдёт: он использует старый `javax.servlet`, а проект — на `jakarta.servlet`.

## Сборка

```powershell
cd medicineapp
mvn clean package
```

Результат: `target/pharmacy-app.war`.

## Запуск локально через Jetty

```powershell
mvn jetty:run
```

API будет доступно по адресу `http://localhost:8080/api/...`.
Остановить сервер — `Ctrl+C`.

## Развёртывание в Tomcat (подключение Tomcat)

1. Собрать WAR:

   ```powershell
   mvn clean package
   ```

2. Скопировать `target/pharmacy-app.war` в `%CATALINA_HOME%\webapps\`.

3. Запустить Tomcat:

   ```powershell
   %CATALINA_HOME%\bin\startup.bat
   ```

4. Открыть API:

   ```text
   http://localhost:8080/pharmacy-app/api/customers
   ```

Если переименовать WAR в `ROOT.war`, приложение будет доступно без префикса:

```text
http://localhost:8080/api/customers
```

## REST API

Базовый URL:

- Tomcat с `pharmacy-app.war`: `http://localhost:8080/pharmacy-app`
- Jetty или `ROOT.war`: `http://localhost:8080`

Формат тела запроса и ответа — `application/json`.

### Заказчики

| Метод | URL | Описание |
|-------|-----|----------|
| GET | `/api/customers` | все заказчики |
| GET | `/api/customers/{id}` | заказчик по id |
| POST | `/api/customers` | создать |
| PUT | `/api/customers/{id}` | обновить |
| DELETE | `/api/customers/{id}` | удалить |

Тело для создания/обновления:

```json
{
  "name": "Иван Петров",
  "phone": "+79001112233",
  "address": "ул. Ленина, 1"
}
```

Поле `name` обязательно.

### Поставщики

| Метод | URL | Описание |
|-------|-----|----------|
| GET | `/api/suppliers` | все поставщики |
| GET | `/api/suppliers/{id}` | поставщик по id |
| POST | `/api/suppliers` | создать |
| PUT | `/api/suppliers/{id}` | обновить |
| DELETE | `/api/suppliers/{id}` | удалить |

Тело для создания/обновления:

```json
{
  "name": "ФармОпт",
  "contactPerson": "Сергей Иванов",
  "phone": "+79007778899"
}
```

Поле `name` обязательно.

### Товары

| Метод | URL | Описание |
|-------|-----|----------|
| GET | `/api/products` | все товары |
| GET | `/api/products?supplierId=1` | товары поставщика |
| GET | `/api/products/{id}` | товар по id |
| POST | `/api/products` | создать |
| PUT | `/api/products/{id}` | обновить |
| DELETE | `/api/products/{id}` | удалить |

Тело для создания/обновления:

```json
{
  "name": "Анальгин 500 мг, 10 таб.",
  "price": 120.0,
  "quantity": 50,
  "supplierId": 1
}
```

Правила: `name` обязательно, `price >= 0`, `quantity >= 0`, `supplierId` может быть `null` или ссылаться на существующего поставщика.

### Заказы

| Метод | URL | Описание |
|-------|-----|----------|
| GET | `/api/orders` | все заказы |
| GET | `/api/orders?status=NEW` | заказы по статусу |
| GET | `/api/orders?customerId=1` | заказы заказчика |
| GET | `/api/orders/{id}` | заказ по id |
| POST | `/api/orders` | создать заказ |
| PUT | `/api/orders/{id}` | полностью обновить заказ |
| PATCH | `/api/orders/{id}/status` | изменить статус заказа |
| POST | `/api/orders/{id}/products` | добавить товар в заказ |
| DELETE | `/api/orders/{id}` | удалить |

Создание заказа:

```json
{
  "customerId": 1,
  "deliveryAddress": "ул. Ленина, 1"
}
```

Заказ создаётся со статусом `NEW`, пустым списком товаров и суммой `0`. Заказчик должен существовать.

Полное обновление заказа (`PUT /api/orders/{id}`):

```json
{
  "customerId": 1,
  "deliveryAddress": "ул. Мира, 5",
  "status": "IN_PROGRESS",
  "productIds": [1, 2],
  "totalAmount": 215.5
}
```

Дата создания `createdAt` при обновлении сохраняется.

Смена статуса (`PATCH /api/orders/{id}/status`):

```json
{
  "status": "DELIVERED"
}
```

Допустимые статусы: `NEW`, `IN_PROGRESS`, `DELIVERED`, `CANCELLED` (регистр не важен).

Добавление товара в заказ (`POST /api/orders/{id}/products`):

```json
{
  "productId": 1
}
```

Бизнес-правила добавления товара:

- заказ и товар должны существовать (иначе `404`);
- товар должен быть в наличии (`quantity > 0`), иначе `409`;
- один и тот же товар нельзя добавить в заказ дважды, иначе `409`;
- количество товара на складе уменьшается на `1`;
- `totalAmount` заказа увеличивается на цену товара;
- в ответ возвращается обновлённый заказ (`200`).

### Коды ответов

| Код | Значение |
|-----|----------|
| 200 | успешное чтение/обновление |
| 201 | создано (в заголовке `Location` — ссылка на объект) |
| 204 | удалено |
| 400 | неверные данные, неверный JSON или несуществующая ссылка в теле запроса |
| 404 | объект не найден |
| 405 | метод не разрешён для этого URL |
| 409 | конфликт с текущим состоянием (нет товара на складе, товар уже в заказе) |
| 500 | внутренняя ошибка |

Ошибка возвращается в едином формате:

```json
{
  "error": "Product with id=999 not found"
}
```

## Примеры запросов

PowerShell:

```powershell
# Список заказчиков
Invoke-RestMethod http://localhost:8080/api/customers

# Создать товар
$body = @{
    name = "Витамин C 1000 мг, 30 таб."
    price = 250.0
    quantity = 20
    supplierId = 1
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
    -Uri http://localhost:8080/api/products `
    -ContentType "application/json; charset=utf-8" `
    -Body ([Text.Encoding]::UTF8.GetBytes($body))

# Добавить товар в заказ
$body = @{ productId = 1 } | ConvertTo-Json
Invoke-RestMethod -Method Post `
    -Uri http://localhost:8080/api/orders/1/products `
    -ContentType "application/json; charset=utf-8" `
    -Body $body

# Сменить статус заказа
$body = @{ status = "DELIVERED" } | ConvertTo-Json
Invoke-RestMethod -Method Patch `
    -Uri http://localhost:8080/api/orders/1/status `
    -ContentType "application/json; charset=utf-8" `
    -Body $body
```

curl:

```bash
curl http://localhost:8080/api/orders?status=NEW
curl -X POST http://localhost:8080/api/orders/1/products \
     -H "Content-Type: application/json" \
     -d '{"productId": 1}'
```

## Хранилище

Данные хранятся в SQLite-файле `pharmacy.db`. Схема создаётся автоматически при старте контейнера:

| Таблица | Поля |
|---------|------|
| `customers` | id (AUTOINCREMENT), name, phone, address |
| `suppliers` | id (AUTOINCREMENT), name, contact_person, phone |
| `products` | id (AUTOINCREMENT), name, price, quantity, supplier_id |
| `orders` | id (AUTOINCREMENT), customer_id, status, total_amount, delivery_address, created_at |
| `order_products` | order_id, product_id (составной первичный ключ) |

Внешние ключи включены (`PRAGMA foreign_keys = ON`): при удалении поставщика у товаров очищается `supplier_id`, при удалении заказчика удаляются его заказы, при удалении заказа/товара очищаются строки `order_products`.

Где создаётся файл:

- при запуске через `mvn jetty:run` или консольно — в корне проекта;
- в Tomcat — в `%CATALINA_BASE%\pharmacy.db` (обычно `%CATALINA_HOME%`).

Путь можно переопределить системным свойством:

```powershell
java -Dpharmacy.db.url=jdbc:sqlite:C:\data\pharmacy.db ...
```

Для Tomcat свойство добавляется в `setenv.bat`:

```bat
set CATALINA_OPTS=%CATALINA_OPTS% -Dpharmacy.db.url=jdbc:sqlite:C:/data/pharmacy.db
```

## Тестовые данные

При первом запуске `DemoData` добавляет нескольких заказчиков, поставщиков, товаров и один заказ.
Повторно они не добавляются (проверяется, что соответствующие таблицы пусты). При необходимости вызов `DemoData.seed()` можно убрать из `AppContextListener`.

## Консольный режим (сохранён)

Классы `Main`, `ConsoleController`, `CliService` и `*CliService` оставлены в проекте и продолжают компилироваться, но основной способ запуска теперь — REST API через сервлет-контейнер. Консольный код использует те же сервисы, репозитории и `DatabaseManager`.
