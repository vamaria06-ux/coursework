# Многопоточный агрегатор данных из REST API

Курсовая работа по объектно-ориентированному программированию на Java 27.

Приложение получает данные из трёх внешних REST API, преобразует их к общей модели `DataRecord`, сохраняет в JSON или CSV и поддерживает периодический многопоточный опрос под управлением Spring Boot.

## 1. Источники данных

Используются три открытых REST API:

| API | Имя источника | Параметры | Получаемые данные |
|---|---|---|---|
| Open-Meteo | `open-meteo` | `latitude`, `longitude` | Температура, единица измерения, время |
| Open Library | `open-library` | `q` | Название книги, автор, год издания |
| Rick and Morty API | `rick-morty` | `name`, дополнительно `status` | Имя персонажа, статус, вид, происхождение |

Документация API:

- https://open-meteo.com/en/docs
- https://openlibrary.org/dev/docs/api/search
- https://rickandmortyapi.com/documentation

## 2. Используемые технологии

- Java 27
- Maven
- Spring Boot 4.2.0
- Java HttpClient
- Jackson
- Apache Commons CSV
- SLF4J / Logback
- JUnit
- Mockito
- MockMvc
- JaCoCo

## 3. Сборка и запуск

Для запуска необходимы JDK 27 и Maven.

Все команды выполняются из корневой директории проекта.

**Проверка сборки и тестов:**

```powershell
mvn clean verify
```

**Запуск Spring Boot:**

```powershell
mvn spring-boot:run
```

**Сборка JAR:**

```powershell
mvn clean package
```

**Запуск JAR:**

```powershell
java -jar target/coursework-1.0-SNAPSHOT.jar
```

Приложение работает по адресу:

`http://localhost:8080`

Основной класс второго этапа — `org.example.CourseworkApplication`.

## 4. Конфигурация приложения

Настройки находятся в файле:

`src/main/resources/application.yml`

Основные параметры:

| Параметр | Назначение | Значение по умолчанию |
|---|---|---|
| `aggregator.thread-count` | Максимальное количество одновременно выполняемых задач (`n`) | 3 |
| `aggregator.interval-seconds` | Интервал опроса в секундах (`t`) | 5 |
| `aggregator.storage.format` | Формат хранения | json |
| `aggregator.storage.file` | Путь к файлу результатов | data/polling-results.json |
| `aggregator.storage.mode` | Режим записи | append |
| `aggregator.sources` | Источники и наборы параметров | Три API, по два набора |
| `logging.file.name` | Файл логов | logs/polling.log |

Каждый API имеет минимум два набора параметров запроса.

При запуске через REST все поля необязательны. Если пользователь не указал значение, используется настройка из `application.yml`.

Если для одного API указан собственный список запросов, он заменяет только список этого источника. Остальные источники продолжают использовать параметры по умолчанию.

## 5. REST API

| Метод | Эндпоинт | Назначение |
|---|---|---|
| POST | `/polling/start` | Запуск периодического опроса |
| POST | `/polling/stop` | Остановка опроса |
| GET | `/polling/status` | Получение состояния сессии |
| GET | `/data` | Получение сохранённых данных |
| GET | `/data?source=open-meteo` | Фильтрация данных по источнику |

### 5.1. Запуск с настройками по умолчанию

```powershell
Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/polling/start" `
    -ContentType "application/json" `
    -Body "{}"
```

В этом случае используются параметры `n = 3`, `t = 5` и остальные настройки из YAML.

### 5.2. Запуск с пользовательскими параметрами

```powershell
$body = @{
    n = 2
    t = 10
    format = "csv"
    file = "data/custom-results.csv"
    mode = "overwrite"
    sources = @(
        @{
            name = "open-meteo"
            requests = @(
                @{
                    parameters = @{
                        latitude = "59.93"
                        longitude = "30.31"
                    }
                }
            )
        }
    )
} | ConvertTo-Json -Depth 10

Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/polling/start" `
    -ContentType "application/json" `
    -Body $body
```

В этом примере одновременно выполняется максимум две задачи. Интервал между завершением одного опроса и следующим запуском той же задачи составляет не менее 10 секунд.

Результаты сохраняются в CSV-файл. Для Open-Meteo применяется пользовательский набор параметров, а остальные источники используют настройки из YAML.

### 5.3. Получение статуса

```powershell
Invoke-RestMethod `
    -Uri "http://localhost:8080/polling/status"
```

В ответе содержатся состояние сессии, активные задачи, количество выполняющихся опросов, активные источники, `n` и `t`.

Возможные состояния:

- `RUNNING` — опрос выполняется.
- `STOPPING` — остановка запрошена, текущие задачи завершаются.
- `STOPPED` — опрос остановлен.

### 5.4. Получение данных

Все записи:

```powershell
Invoke-RestMethod `
    -Uri "http://localhost:8080/data"
```

Записи только Open-Meteo:

```powershell
Invoke-RestMethod `
    -Uri "http://localhost:8080/data?source=open-meteo"
```

Ответ возвращается в JSON независимо от формата файла, в котором хранятся данные.

### 5.5. Остановка опроса

```powershell
Invoke-RestMethod `
    -Method Post `
    -Uri "http://localhost:8080/polling/stop"
```

Новые периодические запуски отменяются. Уже выполняющиеся задачи не прерываются принудительно.

### 5.6. Обработка ошибок

- HTTP 400 — некорректные параметры запроса.
- HTTP 409 — попытка запустить новую сессию, когда предыдущая ещё активна.
- HTTP 500 — ошибка чтения сохранённых данных.

## 6. Архитектура приложения

Основные компоненты:

**DataRecord** — единая модель данных для всех API.

**PollRequest** — название источника и параметры запроса.

**DataSource** — общий интерфейс источников данных. Его реализуют `WeatherSource`, `BookSource`, `CharacterSource`.

**ApiHttpClient** — выполнение HTTP-запросов.

**Mapper** — преобразование JSON-ответов в `DataRecord`.

**SourceRegistry** — поиск источника по имени.

**DataAggregator** — последовательная агрегация первого этапа.

**DataStorage** — интерфейс хранения результатов.

**JsonStorage и CsvStorage** — реализации хранения в двух форматах.

**StorageCoordinator** — синхронизация чтения и записи данных.

**PollingScheduler** — периодическое выполнение задач.

**PollingSessionManager** — управление запуском, остановкой и состоянием сессии.

**PollingSettingsResolver** — обработка настроек и параметров запуска.

**PollingController** — управление опросом через REST.

**DataController** — чтение сохранённых результатов через REST.

### Схема обработки данных

```text
REST-запрос
    |
    v
PollingController
    |
    v
PollingSettingsResolver
    |
    v
PollingSessionManager
    |
    v
PollingScheduler
    |
    v
SourceRegistry
    |
    v
DataSource
    |
    v
ApiHttpClient
    |
    v
JSON-ответ внешнего API
    |
    v
Mapper
    |
    v
DataRecord
    |
    v
StorageCoordinator
    |
    v
JsonStorage / CsvStorage
```

Получение сохранённых результатов происходит через `DataController`, который обращается к менеджеру сессий и слою хранения.

## 7. Многопоточность

Для выполнения задач используется `ScheduledThreadPoolExecutor`.

Параметр `n` определяет максимальное количество одновременно выполняемых задач в общем пуле.

Для каждого набора параметров создаётся отдельная периодическая задача.

Используется метод `scheduleWithFixedDelay()`, который обеспечивает паузу не менее `t` секунд после завершения предыдущего выполнения той же задачи.

Если задач больше, чем доступных потоков, фактический интервал может увеличиваться.

Для управления жизненным циклом сессии используются состояния `STOPPED`, `RUNNING`, `STOPPING`.

Остановка выполняется через `ScheduledFuture.cancel(false)`, без принудительного прерывания работающих задач.

При штатном завершении Spring Boot предусмотрено выключение пула потоков.

Операции чтения и записи файлов синхронизируются через `StorageCoordinator`.

## 8. Сохранение результатов

Приложение поддерживает два формата:

- JSON
- CSV

И два режима записи:

- `append` — добавление новых результатов.
- `overwrite` — подготовка файла заново при запуске сессии.

После запуска с `overwrite` новые результаты накапливаются через `append`, чтобы каждый следующий опрос не удалял данные предыдущего.

При остановке сохранённые результаты остаются доступными через `GET /data`.

## 9. Логирование

Логи сохраняются в:

`logs/polling.log`

Для каждого опроса записываются два события:

- `[START]` — начало опроса.
- `[END]` — завершение опроса.

Логи содержат время с точностью до миллисекунд, имя потока, название API, параметры и результат выполнения.

Папка `logs/` исключается из Git через `.gitignore`.

## 10. Тестирование

Для тестирования используются JUnit, Mockito и MockMvc.

Проверяются преобразование JSON, логика агрегации, работа источников API, сохранение и чтение данных, периодический опрос, жизненный цикл сессии и REST-контроллеры.

В тестах внешние HTTP-запросы подменяются мок-объектами.

### Запуск всех тестов

```powershell
mvn clean verify
```

### Просмотр отчёта JaCoCo

```powershell
Start-Process .\target\site\jacoco\index.html
```

В Maven настроена обязательная проверка покрытия не менее **70% строк кода** (`LINE`, `COVEREDRATIO`).

По последнему показанному отчёту JaCoCo покрыто **462 из 656 строк — 70,43%**. После изменений в коде необходимо повторить сборку и проверить актуальное покрытие.

## 11. Первый этап курсовой

Первый этап представляет собой консольный однопоточный агрегатор.

Для него реализованы классы `Main`, `CliApplication` и `ApplicationFactory`.

Консольный режим поддерживает команды `