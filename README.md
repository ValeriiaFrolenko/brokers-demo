# brokers-demo

Демо обміну повідомленнями через RabbitMQ і Apache Kafka. Для кожного брокера є окремі producer і consumer на Java з нативними клієнтами (`amqp-client`, `kafka-clients`). Spring Boot відповідає тільки за конфігурацію, створення бінів і життєвий цикл застосунку. Spring AMQP і Spring Kafka не використовуються.

Producer надсилає задану кількість повідомлень із заданою інтенсивністю. Consumer отримує їх і після завершення виводить середню, мінімальну та максимальну затримку.

## Зміст

- [Технології](#технології)
- [Швидкий старт](#швидкий-старт)
- [Структура проєкту](#структура-проєкту)
- [Як проходить один запуск](#як-проходить-один-запуск)
- [Формат повідомлення](#формат-повідомлення)
- [RabbitMQ](#rabbitmq)
- [Kafka](#kafka)
- [Конфігурація](#конфігурація)
- [Як читати результати](#як-читати-результати)
- [Збірка і Docker](#збірка-і-docker)
- [Відомі помилки](#відомі-помилки)

## Технології

| Компонент | Версія | Де задано |
|---|---|---|
| Java | 25 | `buildSrc/.../stand.java-conventions.gradle.kts` |
| Gradle (wrapper) | 9.9.3 | `gradle/wrapper/gradle-wrapper.properties` |
| Spring Boot | 4.2.0 | `gradle/libs.versions.toml` |
| RabbitMQ Java client | 5.37.1 | Spring Boot BOM |
| Kafka client | 4.4.0 | Spring Boot BOM |
| RabbitMQ (образ) | `rabbitmq:4.4.1-management` | `compose.rabbit.yaml` |
| Kafka (образ) | `apache/kafka:4.4.0`, KRaft, один вузол | `compose.kafka.yaml` |

## Швидкий старт

### Усе в Docker

Потрібні Docker із Compose і BuildKit. JDK на хості не потрібен.

RabbitMQ:

```bash
docker compose -f compose.rabbit.yaml up -d --build
docker compose -f compose.rabbit.yaml logs -f producer consumer
docker compose -f compose.rabbit.yaml down
```

Kafka:

```bash
docker compose -f compose.kafka.yaml up -d --build
docker compose -f compose.kafka.yaml logs -f producer consumer
docker compose -f compose.kafka.yaml down
```

Producer і consumer завершуються самі, брокер продовжує працювати. Повторний `up -d` запускає новий прогін на тому самому брокері.

### Брокер у Docker, застосунки на хості

Для запуску Gradle потрібен JDK 17 або новіший. JDK 25 для збірки Gradle завантажує сам через плагін `foojay-resolver-convention`, якщо його немає на хості. Consumer запускається першим.

```bash
docker compose -f compose.rabbit.yaml up -d rabbitmq

./gradlew :rabbit-consumer:bootRun   # terminal 1
./gradlew :rabbit-producer:bootRun   # terminal 2
```

```bash
docker compose -f compose.kafka.yaml up -d kafka

./gradlew :kafka-consumer:bootRun    # terminal 1
./gradlew :kafka-producer:bootRun    # terminal 2
```

Веб-інтерфейс RabbitMQ: <http://localhost:15672>, логін і пароль `guest`. Черга видаляється після завершення consumer, тому в інтерфейсі вона є тільки під час прогону.

## Структура проєкту

| Модуль | Відповідальність | Основні класи |
|---|---|---|
| `common` | спільне для обох брокерів | `BenchmarkMessage`, `LoadSettings`, `RateLimiter`, `LatencyStats` |
| `rabbit-config` | з’єднання, топологія, типізована конфігурація | `RabbitConfig`, `RabbitStandTopology`, `rabbit-stand.yml` |
| `rabbit-producer` | надсилання і publisher confirms | `LoadRunner`, `MessagePublisher`, `ConsumerAwaiter`, `ConfirmStrategy` |
| `rabbit-consumer` | отримання і acknowledgements | `MessageConsumer`, `Acknowledger` |
| `kafka-config` | Admin-клієнт, створення теми, типізована конфігурація | `KafkaConfig`, `KafkaStandTopology`, `kafka-stand.yml` |
| `kafka-producer` | надсилання | `LoadRunner`, `MessagePublisher`, `ConsumerAwaiter` |
| `kafka-consumer` | читання і фіксація зсувів | `MessageConsumer`, `PartitionReader`, `TopicCleaner` |

```mermaid
graph TD
    common --> rabbit-config
    common --> kafka-config
    rabbit-config --> rabbit-producer
    rabbit-config --> rabbit-consumer
    kafka-config --> kafka-producer
    kafka-config --> kafka-consumer
```

Стрілка означає «є залежністю для».

Producer і consumer є окремими процесами. Напряму вони не спілкуються, тільки через брокер.

## Як проходить один запуск

```mermaid
sequenceDiagram
    participant C as Consumer
    participant B as Broker
    participant P as Producer
    C->>B: declare topology, subscribe
    P->>B: declare topology
    loop every 100 ms, up to 60 s
        P->>B: is the consumer ready?
    end
    loop load.count messages
        P->>P: RateLimiter.awaitTurn
        P->>B: publish
        B->>C: deliver (RabbitMQ) or fetch response (Kafka)
        C->>C: record latency
        C->>B: ack (RabbitMQ) or commit offset (Kafka)
    end
    P->>P: flush, print publish rate, exit
    C->>C: print latency summary, exit
```

1. Обидва застосунки читають YAML і перевіряють його. Значень за замовчуванням у коді немає: якщо ключа немає або значення неприпустиме, застосунок не стартує.
2. Обидва оголошують топологію (exchange і чергу або тему). Тому порядок створення ресурсів не має значення.
3. Producer чекає готовності consumer не більше 60 секунд. Так час запуску consumer не потрапляє в затримку.
4. Producer надсилає `load.count` повідомлень. `RateLimiter` розраховує час кожного надсилання від початку прогону: `start + n / rate`. Якщо producer відстає від графіка, наступні повідомлення йдуть без пауз, доки він не наздожене. `rate: 0` вимикає обмеження.
5. Producer чекає підтверджень, виводить фактичну інтенсивність і завершується.
6. Consumer рахує повідомлення. Отримавши `load.count`, виводить статистику затримки і завершується.

`load.count` має бути однаковим для обох застосунків. У Docker це забезпечує спільний блок `environment`.

## Формат повідомлення

```json
{"id":"<uuid>","createdAt":"<ISO-8601 instant>","payload":"xxxx..."}
```

- `payload-size` задає кількість символів `x` у полі `payload`, а не розмір усього повідомлення. JSON-обгортка додає приблизно 100 байт. Фактичний розмір тіла producer виводить у рядку `~N bytes per message`.
- `createdAt` записується перед серіалізацією та надсиланням.
- Затримка дорівнює `System.currentTimeMillis()` на consumer мінус `createdAt`. Роздільна здатність 1 мс. Обидва процеси мають працювати на одному хості, інакше різниця годинників спотворить результат.

## RabbitMQ

### Топологія

| Об’єкт | Значення |
|---|---|
| Exchange | `stand.exchange`, direct, durable |
| Черга | `stand.queue`, durable, не exclusive, **auto-delete** |
| Routing key | `stand.message` |
| Аргументи черги | `x-queue-type`, `x-single-active-consumer` |

`auto-delete` означає, що черга видаляється, коли відписується її останній consumer. Якщо до черги не підписався жоден consumer (наприклад, запущено тільки producer), вона не видаляється. Для прогонів, у яких consumer підписувався, наслідки такі:

- залишки перерваного прогону не переходять у наступний;
- тип черги та SAC можна змінювати між прогонами без ручного видалення черги;
- `queue.type: QUORUM` з цим кодом не працює: quorum queue не може бути auto-delete, і оголошення завершиться помилкою (див. [відомі помилки](#відомі-помилки)).

### З’єднання

`RabbitConfig` створює одне з’єднання, один канал і однопотоковий executor. Callback-и consumer виконуються в цьому потоці послідовно.

### Producer і publisher confirms

`ConsumerAwaiter` чекає, доки в черги з’явиться хоча б один consumer.

`MessagePublisher` публікує з `contentType=application/json` і `deliveryMode` 2 (persistent) або 1 (transient). Спосіб очікування підтверджень задає `ConfirmStrategy`:

| Режим | Клас | Поведінка |
|---|---|---|
| `enabled: false` | порожня реалізація | підтверджень немає |
| `PER_MESSAGE` | `PerMessageConfirms` | після кожної публікації чекає підтвердження |
| `BATCH` | `BatchConfirms` | чекає після кожних `batch-size` публікацій і наприкінці |
| `ASYNC` | `AsyncConfirms` | не більше `max-in-flight` непідтверджених; підтвердження обробляє listener |

У режимі `ASYNC` семафор обмежує кількість непідтверджених повідомлень, а множина `outstanding` зберігає їхні sequence numbers. Підтвердження з `multiple=true` закриває всі номери до вказаного включно. Тайм-аут очікування в `flush` і в синхронних режимах становить 5 секунд.

### Consumer і acknowledgements

- При `auto-ack: false` встановлюється `basicQos(prefetch.count)`: брокер не тримає в consumer більше стількох непідтверджених повідомлень. `0` означає без обмеження.
- `Acknowledger` надсилає один ack на кожні `ack.batch-size` повідомлень (`multiple=true`, якщо розмір більший за 1). Залишок підтверджується під час зупинки.
- `ack.batch-size` не може перевищувати ненульовий `prefetch.count`, інакше consumer перестав би отримувати повідомлення, не набравши пакет. Це перевіряється під час старту.
- Якщо обробка кинула виняток, повідомлення відхиляється без повернення в чергу (`requeue=false`). Dead letter exchange не налаштований, тому повідомлення втрачається.

### Single Active Consumer

З `single-active-consumer: true` черга віддає повідомлення тільки одному з підписаних consumer. Коли він відключається, активним стає інший ([документація](https://www.rabbitmq.com/docs/consumers#single-active-consumer)).

Демо запускає один consumer, тому SAC у ньому увімкнений, але його перемикання не відбувається і не перевіряється.

## Kafka

### Топологія

| Об’єкт | Значення |
|---|---|
| Тема | `stand.topic`, `partitions` з конфігурації (типово 1), replication factor 1 |
| Consumer group | `stand.group`, `group.protocol=consumer` |
| Ключ запису | відсутній |

`KafkaConfig` створює тему через Admin API. Якщо тема вже є, але кількість розділів інша, застосунок зупиняється. Щоб змінити кількість розділів, перестворіть брокер командою `down`.

Автоматичне створення тем на брокері вимкнене.

### Producer

- `producer.send` асинхронний. Помилка запам’ятовується в callback, а `flush()` наприкінці чекає всіх записів і кидає виняток, якщо хоч один не надіслано.
- `acks: all` чекає всіх синхронних реплік. Реплік тут одна, тому фактично підтверджує тільки leader.
- `linger-ms: 0` задано явно. У Kafka 4.x значення за замовчуванням дорівнює 5 ([документація](https://kafka.apache.org/44/configuration/producer-configs/)).
- Ідемпотентність увімкнена за замовчуванням клієнта і зберігає порядок при повторних спробах. З `acks: 1` або `0` вона вимикається без помилки, і тоді повторна спроба може змінити порядок записів.

### Consumer

- Під час старту `TopicCleaner` видаляє записи, що залишилися від перерваного прогону.
- `MessageConsumer` запускає `consumer.count` потоків. У кожному свій `PartitionReader` і свій `KafkaConsumer`, бо цей клас не є потокобезпечним.
- Consumer понад кількість розділів не отримує даних. З одним розділом другий consumer нічого не читає.
- Зсуви фіксуються вручну: `commitAsync` після кожних `commit-batch-size` записів, `commitSync` при відкликанні розділу та під час зупинки.
- `fetch-min-bytes` і `fetch-max-wait-ms` визначають, коли брокер відповідає на fetch: після накопичення заданого обсягу або після закінчення часу.

### Готовність consumer

Producer через Admin API перевіряє, що всі розділи призначені і їх отримали `min(consumer.count, partitions)` учасників групи.

## Конфігурація

Файли: `rabbit-config/src/main/resources/rabbit-stand.yml` і `kafka-config/src/main/resources/kafka-stand.yml`.

### Навантаження (однакове для обох)

| Ключ | Типово | Опис |
|---|---|---|
| `stand.load.count` | 50000 | кількість повідомлень |
| `stand.load.payload-size` | 1024 | символів у `payload` |
| `stand.load.rate` | 5000 | повідомлень за секунду, 0 без обмеження |

### RabbitMQ (`stand.rabbitmq.*`)

| Ключ | Типово |
|---|---|
| `connection.host` / `port` | `localhost` / `5672` |
| `connection.username` / `password` | `guest` / `guest` |
| `queue.type` | `CLASSIC` |
| `queue.single-active-consumer` | `true` |
| `publisher.persistent` | `true` |
| `publisher.confirms.enabled` | `true` |
| `publisher.confirms.mode` | `ASYNC` |
| `publisher.confirms.batch-size` | 100 |
| `publisher.confirms.max-in-flight` | 1000 |
| `consumer.auto-ack` | `false` |
| `consumer.prefetch.count` | 300 |
| `consumer.ack.batch-size` | 50 |

### Kafka (`stand.kafka.*`)

| Ключ | Типово |
|---|---|
| `bootstrap-servers` | `localhost:9092` |
| `topic.partitions` | 1 |
| `producer.acks` | `all` |
| `producer.batch-size` | 16384 |
| `producer.linger-ms` | 0 |
| `consumer.count` | 1 |
| `consumer.commit-batch-size` | 500 |
| `consumer.fetch-min-bytes` | 1 |
| `consumer.fetch-max-wait-ms` | 500 |

### Перевизначення без редагування файлів

Змінна середовища утворюється з ключа так: крапки замінюються на `_`, дефіси прибираються, літери великі.

```bash
# Docker: the variable is read from the shell
STAND_LOAD_RATE=0 STAND_RABBITMQ_CONSUMER_PREFETCH_COUNT=10 \
  docker compose -f compose.rabbit.yaml up -d

# Host
./gradlew :kafka-producer:bootRun --args='--stand.load.rate=0'
```

У PowerShell змінна задається окремо: `$env:STAND_LOAD_RATE="0"`.

Правила:

- у контейнер потрапляють тільки змінні, перелічені в `x-stand-env` відповідного compose-файлу;
- `stand.load.count` на хості передавайте і producer, і consumer;
- після редагування YAML перезберіть образи (`up -d --build`), бо файл упакований у JAR.

## Як читати результати

Producer:

```
Published <count> messages in <seconds>s (<rate> msg/s), ~<bytes> bytes per message
```

Consumer:

```
Consumed <count> messages, latency ms: avg=<avg> min=<min> max=<max>
```

- `msg/s` у producer показує інтенсивність надсилання разом з очікуванням підтверджень. Швидкість отримання consumer не виводиться.
- При `rate: 5000` значення близько 5000 означає тільки те, що брокер встигає за заданим навантаженням. Щоб наблизитися до межі, задайте `rate: 0`.
- Коли producer швидший за consumer, затримка включає час очікування в черзі або розділі й росте разом із `count`.

Рівень логування `warn`, тому під час прогону в консолі є тільки підсумкові рядки, попередження та помилки.

## Збірка і Docker

- `buildSrc` містить convention plugin `stand.java-conventions`: toolchain Java 25, параметр `-parameters` (потрібен для прив’язки конфігурації до record-ів), JUnit Platform. Тестів у проєкті поки немає.
- Версії плагінів задані в `gradle/libs.versions.toml`. Клієнти брокерів оголошені там без версій, їх визначає Spring Boot BOM.
- `Dockerfile` спільний для всіх чотирьох застосунків. Аргумент `MODULE` вибирає модуль. Перший етап збирає `bootJar` на JDK 25, другий запускає його на JRE 25. Кеш Gradle монтується через BuildKit.
- У compose-файлах застосунки стартують після успішної перевірки стану брокера (`service_healthy`).
- Kafka має два listener: `kafka:19092` для контейнерів і `localhost:9092` для застосунків на хості.

