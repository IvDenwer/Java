# Аптека с доставкой товаров на дом (`medicineapp`)

Консольное Java-приложение (Java 17, Maven, SQLite JDBC) для управления заказчиками, поставщиками, товарами и заказами аптеки с сохранением данных в локальной базе данных SQLite.

---

## 1. Архитектура проекта

Проект построен по многослойной архитектуре с чётким разделением ответственности:

```text
Main (точка входа)
  └── DatabaseManager (инициализация схемы SQLite)
  └── ConsoleController (центральный оркестратор CLI)
        └── CliService (интерфейс CLI-компонентов в пакете service)
              ├── CustomerCliService ──▶ CustomerService ──▶ CustomerRepository ──▶ SQLite
              ├── SupplierCliService ──▶ SupplierService ──▶ SupplierRepository ──▶ SQLite
              ├── ProductCliService  ──▶ ProductService  ──▶ ProductRepository  ──▶ SQLite
              └── OrderCliService    ──▶ OrderService    ──▶ OrderRepository / ProductRepository / CustomerRepository ──▶ SQLite
```

### Структура каталогов (`medicineapp/src/main/java/com/pharmacy`)
- `Main.java` — точка входа в приложение.
- `db/` — подключение и инициализация базы данных SQLite (`DatabaseManager`).
- `model/` — сущности предметной области (`Customer`, `Supplier`, `Product`, `Order`).
- `repository/` — слой доступа к данным (CRUD-операции через JDBC и SQLite).
- `service/` — бизнес-логика (`*Service`) и CLI-компоненты (`CliService`, `*CliService`).
- `controller/` — `ConsoleController`, являющийся основой управления всеми компонентами приложения.

---

## 2. Подробное описание слоёв и классов

### Точка входа (`com.pharmacy.Main`)
- Вызывает `DatabaseManager.initDatabase()` для создания таблиц БД при старте.
- Создаёт и запускает `new ConsoleController().run()`.

### Слой базы данных (`com.pharmacy.db`)
- **`DatabaseManager`**:
  - Использует драйвер `org.xerial:sqlite-jdbc` и строку подключения `jdbc:sqlite:pharmacy.db`.
  - В методе `getConnection()` включает поддержку внешних ключей (`PRAGMA foreign_keys = ON;`), чтобы работали каскадные удаления и ссылки.
  - В методе `initDatabase()` создаёт таблицы, если они ещё не существуют:
    - `customers` (`id`, `name`, `phone`, `address`)
    - `suppliers` (`id`, `name`, `contact_person`, `phone`)
    - `products` (`id`, `name`, `price`, `quantity`, `supplier_id` с внешним ключом на `suppliers(id)` `ON DELETE SET NULL`)
    - `orders` (`id`, `customer_id`, `status`, `total_amount`, `delivery_address`, `created_at` с внешним ключом на `customers(id)` `ON DELETE CASCADE`)
    - `order_products` (`order_id`, `product_id` — связующая таблица «многие ко многим» с составным первичным ключом `(order_id, product_id)` и `ON DELETE CASCADE`)

### Модели (`com.pharmacy.model`)
- **`Customer`** — заказчик (`id`, `name`, `phone`, `address`).
- **`Supplier`** — поставщик (`id`, `name`, `contactPerson`, `phone`).
- **`Product`** — товар (`id`, `name`, `price`, `quantity`, `supplierId`).
- **`Order`** — заказ (`id`, `customerId`, `productIds`, `status`, `totalAmount`, `deliveryAddress`, `createdAt`). По умолчанию статус `"NEW"`, дата создания — `LocalDateTime.now()`.

### Слой репозиториев (`com.pharmacy.repository`)
Все репозитории работают напрямую с SQLite через `DatabaseManager.getConnection()` и `PreparedStatement`:
- **`CustomerRepository`**: `create`, `findById`, `findAll`, `update`, `delete`.
- **`SupplierRepository`**: `create`, `findById`, `findAll`, `update`, `delete`.
- **`ProductRepository`**: `create`, `findById`, `findAll`, `update`, `delete`, а также `findBySupplierId(Long supplierId)` (корректно обрабатывает `NULL` в `supplier_id`).
- **`OrderRepository`**: `create`, `findById`, `findAll`, `update`, `delete`, `findByCustomerId(Long customerId)`. Дополнительно управляет связью заказ–товары через приватные методы `saveOrderProducts` и `loadOrderProducts` (таблица `order_products`), а дату `created_at` сохраняет и читает в формате `ISO_LOCAL_DATE_TIME`.

### Слой сервисов и CLI-компонентов (`com.pharmacy.service`)

#### Бизнес-сервисы
- **`CustomerService`**, **`SupplierService`**, **`ProductService`** — инкапсулируют работу с соответствующими репозиториями и предоставляют методы CRUD (и поиск товаров по поставщику в `ProductService`).
- **`OrderService`** — объединяет `OrderRepository`, `ProductRepository` и `CustomerRepository`:
  - `createOrder(customerId, address)` — проверяет существование заказчика перед созданием заказа.
  - `addProductToOrder(orderId, productId)` — проверяет наличие заказа, товара и остатка на складе (`quantity > 0`), добавляет товар в заказ, увеличивает `totalAmount` на цену товара, уменьшает остаток товара на `1` и сохраняет оба объекта в БД.
  - `updateStatus(orderId, status)` — обновляет статус заказа.
  - Методы чтения и удаления: `getAllOrders`, `getOrderById`, `getOrdersByCustomer`, `deleteOrder`.

#### CLI-компоненты
Все консольные обработчики вынесены в пакет `com.pharmacy.service` и реализуют единый интерфейс **`CliService`**:
- **`CliService`** — задаёт контракт для CLI-компонентов:
  - `getCommandName()` — имя команды (ключ для маршрутизации в контроллере).
  - `getHelpText()` — строка справки по команде.
  - `handle(String action, String[] parts)` — обработка действия и аргументов.
- **`CustomerCliService`** — консольные операции для `customer` (`add`, `list`, `get <id>`, `update <id>`, `delete <id>`).
- **`SupplierCliService`** — консольные операции для `supplier` (`add`, `list`, `get <id>`, `update <id>`, `delete <id>`).
- **`ProductCliService`** — консольные операции для `product` (`add`, `list`, `get <id>`, `update <id>`, `delete <id>`, `by-supplier <supplierId>`).
- **`OrderCliService`** — консольные операции для `order` (`create`, `list`, `get <id>`, `add-product <orderId> <productId>`, `update-status <id> <status>`, `delete <id>`, `by-customer <customerId>`).

### Контроллер (`com.pharmacy.controller.ConsoleController`)
- Является центральной точкой управления всеми компонентами приложения:
  1. Инициализирует `Scanner`, все репозитории БД, бизнес-сервисы и CLI-компоненты.
  2. Регистрирует все `CliService` в `Map<String, CliService> handlers` (`LinkedHashMap`).
  3. Управляет циклом ввода команд (`run()`), системными командами `help` и `exit`/`quit`, а также централизованно обрабатывает ошибки ввода (`NumberFormatException` и др.).
  4. Перенаправляет пользовательские команды нужному `CliService` без хранения логики конкретных сущностей внутри контроллера.

---

## 3. Сборка и запуск

Перейдите в каталог `medicineapp` и соберите проект с помощью Maven:

```bash
cd medicineapp
mvn clean package
```

Запуск собранного JAR-файла:

```bash
java -jar target/medicineapp.jar
```

После запуска введите `help`, чтобы увидеть список всех доступных команд.
