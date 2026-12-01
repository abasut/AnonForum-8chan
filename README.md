# 8chan — анонимный текстовый форум

Учебный проект: **HTTP-сервер с нуля на Java** + анонимный форум в стиле 2ch/8chan.  
Без Spring, Tomcat, Netty и любых сторонних библиотек — только стандартная библиотека JDK 17+.

---

## 1. О проекте

### Зачем это сделано

Цель — понять, как устроен веб «под капотом»:

- как браузер общается с сервером по HTTP;
- как из сырых байтов TCP получается запрос (метод, путь, заголовки, тело);
- как строится ответ;
- как организовать роутинг, статику, формы и хранение данных без фреймворков.

Проект подходит для курсовой / экзаменационной работы: есть и низкоуровневая сетевая часть, и прикладная логика форума, и документация.

### Что умеет форум

| Функция | Описание |
|--------|----------|
| Доски | Список досок, создание (лимит **10**), удаление |
| Треды | Создание, просмотр, удаление |
| Посты | Ответы в тред, удаление отдельных постов |
| Анонимность | Автор по умолчанию `Anonymous`, можно указать имя/трипкод |
| Статика | CSS и файлы из `/static/...` |
| Хранение | Файлы на диске (`data/`), переживают перезапуск |

Стартовые доски при первом запуске: `/b/` (Бред), `/po/` (Политика), `/tech/` (Техника).

---

## 2. Технологии

| Технология | Роль |
|------------|------|
| **Java 17+** | Язык проекта |
| **`java.net.ServerSocket` / `Socket`** | Приём TCP-соединений и обмен данными |
| **`java.util.concurrent.ExecutorService`** | Пул потоков для параллельной обработки клиентов |
| **HTTP/1.1 (ручная реализация)** | Разбор запросов и формирование ответов |
| **Собственный Router** | Маршрутизация по методу и пути, path-параметры `{id}` |
| **HTML + CSS** | Интерфейс (серверный рендеринг HTML-строками) |
| **Файлы TSV + Base64** | Хранение досок, тредов и постов |
| **JDK only** | Никаких Maven-зависимостей и внешних JAR |

Сборка: `javac` + `jar`. Запуск: `java -jar forum-server.jar` или скрипты `run.bat` / `run.sh`.

---

## 3. Структура проекта

```text
anonboard/
├── src/
│   ├── Main.java                 # Точка входа: сборка сервисов, роутер, старт сервера
│   ├── server/                   # HTTP-инфраструктура
│   │   ├── SimpleHttpServer.java # Сокеты, чтение запроса, пул потоков
│   │   ├── HttpRequest.java      # Модель запроса (method, path, headers, body, params)
│   │   ├── HttpResponse.java     # Вспомогательный объект ответа
│   │   ├── Router.java           # Маршруты GET/POST + {param}
│   │   ├── RouteHandler.java     # Функциональный интерфейс обработчика
│   │   ├── StaticFileHandler.java# Раздача /static/...
│   │   └── util/
│   │       ├── HttpUtils.java    # sendHtml, redirect, escapeHtml, parseForm
│   │       └── MimeTypes.java    # Content-Type по расширению файла
│   └── forum/                    # Бизнес-логика форума
│       ├── model/                # Board, Topic, Post
│       ├── storage/              # Storage (интерфейс), FileStorage (файлы)
│       ├── service/              # BoardService, TopicService, PostService
│       └── handlers/             # BoardHandler, ThreadHandler, PostHandler, AdminHandler
├── static/                       # CSS и прочая статика
├── data/                         # Данные (создаётся при запуске)
├── build.sh / build.bat
├── run.sh / run.bat
└── forum-server.jar              # После сборки
```

Разделение слоёв:

1. **server** — протокол и транспорт  
2. **forum.handlers** — HTTP → действия форума  
3. **forum.service** — правила предметной области  
4. **forum.storage** — сохранение на диск  

Так сервер можно переиспользовать, а форум — менять, не трогая сокеты.

---

## 4. Как запустить

### Требования

- JDK 17 или новее (`java -version`)

### Windows

Дважды кликни **`run.bat`**.  
Скрипт сам соберёт проект (если нужно) и запустит сервер.

### Linux / macOS

```bash
sh run.sh
```

### Вручную

```bash
sh build.sh          # или build.bat
java -jar forum-server.jar
# другой порт:
java -jar forum-server.jar 9090
```

Открой в браузере: **http://localhost:8080**

Остановка: `Ctrl+C` в терминале.

Переменные окружения (по желанию):

- `FORUM_DATA_DIR` — каталог данных (по умолчанию `data`)
- `FORUM_STATIC_DIR` — каталог статики (по умолчанию `static`)

---

## 5. Маршруты

| Метод | Путь | Назначение |
|-------|------|------------|
| GET | `/` | Список досок + форма создания доски |
| GET | `/board/{boardId}` | Треды доски + создание треда |
| POST | `/board/{boardId}/create` | Создать тред |
| POST | `/board/{boardId}/delete` | Удалить доску (и все её треды) |
| POST | `/boards/create` | Создать доску (макс. 10) |
| GET | `/thread/{topicId}` | Просмотр треда и постов |
| POST | `/thread/{topicId}/reply` | Ответ в тред |
| POST | `/thread/{topicId}/delete` | Удалить тред |
| POST | `/thread/{topicId}/post/{postId}/delete` | Удалить пост |
| GET | `/admin/health` | JSON: `{"status":"ok"}` |
| GET | `/static/...` | Статические файлы |

---

## 6. Архитектура: как обрабатывается запрос

Упрощённая цепочка:

```text
Браузер
   │  TCP + HTTP-запрос
   ▼
SimpleHttpServer.accept()
   │  отдаёт Socket в пул потоков
   ▼
readRequest()  →  HttpRequest
   │  method, path, headers, body, formParams
   ▼
Router.handle()
   │  ищет маршрут, заполняет pathParams
   ▼
Handler (BoardHandler / ThreadHandler / …)
   │  вызывает Service → Storage
   ▼
HttpUtils.sendHtml / redirect / sendBytes
   │
   ▼
Ответ клиенту
```

### 6.1. Приём соединений (`SimpleHttpServer`)

Сервер создаёт `ServerSocket` на порту (по умолчанию 8080) и в цикле вызывает `accept()`.  
Каждый принятый `Socket` обрабатывается **в отдельном потоке** из `ExecutorService`, чтобы один медленный клиент не блокировал остальных.

```java
ServerSocket serverSocket = new ServerSocket(port);
while (running) {
    Socket client = serverSocket.accept();
    workers.submit(() -> process(client));
}
```

В `process`:

1. Читаются заголовки до пустой строки `\r\n\r\n`.
2. По `Content-Length` читается тело (лимит 1 МБ).
3. Собирается `HttpRequest`.
4. Вызывается `router.handle(request, output)`.

Ошибки (обрыв связи, слишком большое тело) обрабатываются отдельно, клиенту уходит 413/500 при необходимости.

### 6.2. Модель запроса (`HttpRequest`)

Хранит:

- `method` — GET, POST, …
- `path` — путь без query string
- `headers` — карта заголовков (ключи в lower-case)
- `body` — сырое тело
- `formParams` — разобранный `application/x-www-form-urlencoded`
- `queryParams` — параметры из `?a=1&b=2`
- `pathParams` — значения из шаблона `/board/{boardId}` (заполняет Router)

Пример:

```text
POST /board/b/create HTTP/1.1
Content-Type: application/x-www-form-urlencoded
Content-Length: ...

title=Привет&content=Текст&author=Anonymous
```

→ `formParams`: `title`, `content`, `author`; path-параметр `boardId = b`.

### 6.3. Роутер (`Router`)

Маршруты задаются шаблонами:

```java
router.get("/board/{boardId}", this::showBoard);
router.post("/thread/{topicId}/reply", this::reply);
```

Внутри путь режется на сегменты. Сегмент вида `{name}` становится параметром; остальные должны совпасть точно.  
При совпадении вызывается `RouteHandler`, в `HttpRequest` кладутся `pathParams`.

Если ни один маршрут не подошёл — вызывается `notFoundHandler` (у нас это раздача статики / 404).

### 6.4. Ответы (`HttpUtils`)

Типичный HTML-ответ:

```java
HttpUtils.sendHtml(out, 200, htmlString);
```

Формируется:

```text
HTTP/1.1 200 OK
Content-Type: text/html; charset=utf-8
Content-Length: <число байт>
Connection: close
X-Content-Type-Options: nosniff
X-Frame-Options: DENY
...
<тело>
```

Дополнительно:

- `redirect(out, location)` — 303 + заголовок `Location` (после POST, чтобы не дублировать отправку формы);
- `escapeHtml(...)` — защита от XSS при выводе пользовательского текста;
- `parseForm` / `urlDecode` — разбор тел форм и query.

---

## 7. Форум: модели и хранение

### 7.1. Модели

**Board** — доска: `id` (`b`, `tech`), `name`, `description`.

**Topic** — тред: `id` (UUID), `boardId`, `title`, `createdAt`, `postCount`.

**Post** — сообщение: `id`, `topicId`, `author`, `content`, `createdAt`.

Все поля моделей неизменяемые (final); для смены `postCount` у треда используется `withPostCount(...)`.

### 7.2. Storage и FileStorage

Интерфейс `Storage` описывает операции: список досок, создание/удаление доски, треды, посты.  
`FileStorage` реализует его на файлах.

Каталог `data/`:

```text
data/
├── boards/boards.tsv       # id, name, description
├── threads/topics.tsv      # id, boardId, title, createdAt, postCount
└── posts/{topicId}.tsv     # по одному файлу на тред
```

Формат строки — **TSV** (поля через таб). Строковые поля кодируются **Base64 URL-safe**, поэтому переносы строк и символы табуляции внутри текста не ломают файл.

Пример логики создания треда:

1. Проверить, что доска существует.
2. Сгенерировать UUID для треда и первого поста.
3. Дописать тред в `topics.tsv`.
4. Создать `posts/{topicId}.tsv` с первым постом.

Удаление доски каскадно убирает её треды и файлы постов.  
Операции чтения/записи синхронизированы (`synchronized`) в рамках одного процесса.

Лимит досок: **10** (проверка в `createBoard`).

### 7.3. Сервисы и handlers

- **BoardService / TopicService / PostService** — тонкая обёртка над Storage (удобно расширять правилами).
- **BoardHandler** — главная, страница доски, создание/удаление досок и тредов.
- **ThreadHandler** — страница треда, удаление треда.
- **PostHandler** — ответ в тред, удаление поста.
- **HtmlRenderer** — общая вёрстка страницы и карточки поста.
- **AdminHandler** — `/admin/health` для простой проверки «жив ли сервер».

Handlers **не** ходят в файлы напрямую: только через service → storage. Это упрощает тестирование и замену способа хранения.

---

## 8. Ключевые фрагменты кода

### 8.1. Старт приложения (`Main.java`)

```java
FileStorage storage = new FileStorage(dataDirectory);
BoardService boardService = new BoardService(storage);
TopicService topicService = new TopicService(storage);
PostService postService = new PostService(storage);

Router router = new Router();
new BoardHandler(boardService, topicService).register(router);
new ThreadHandler(topicService, postService, boardService).register(router);
new PostHandler(topicService, postService).register(router);
new AdminHandler().register(router);
router.notFound(new StaticFileHandler(staticDirectory));

try (SimpleHttpServer server = new SimpleHttpServer(port, router)) {
    server.start();
}
```

Сначала инфраструктура данных и сервисы, затем регистрация маршрутов, затем бесконечный цикл сервера.  
`notFound` — fallback: если путь не совпал с форумом, пробуем отдать файл из `static/`.

### 8.2. Регистрация маршрутов

```java
public void register(Router router) {
    router.get("/", this::home);
    router.get("/board/{boardId}", this::showBoard);
    router.post("/board/{boardId}/create", this::createTopic);
    router.post("/boards/create", this::createBoard);
    router.post("/board/{boardId}/delete", this::deleteBoard);
}
```

`this::home` — ссылка на метод-обработчик с сигнатурой `(HttpRequest, OutputStream)`.

### 8.3. Защита от XSS

Любой пользовательский текст перед вставкой в HTML проходит через:

```java
HttpUtils.escapeHtml(value)
```

Заменяются `& < > " '`. Без этого в пост можно было бы вставить `<script>...</script>`.

### 8.4. Path traversal в статике

```java
Path file = staticRoot.resolve(relative).normalize();
if (!file.startsWith(staticRoot) || !Files.isRegularFile(file)) {
    // 404
}
```

`normalize()` убирает `..`. Проверка `startsWith(staticRoot)` не даёт выйти за пределы каталога статики (классическая атака `../../etc/passwd`).

### 8.5. Создание доски с лимитом

В `FileStorage.createBoard`:

- валидация id: `[a-z0-9_]{1,16}`;
- если досок уже ≥ 10 → `null`;
- если id занят → `null`;
- иначе запись новой строки в `boards.tsv`.

### 8.6. Удаление

- **Пост** — строка убирается из `posts/{topicId}.tsv`, у треда обновляется `postCount`.
- **Тред** — запись убирается из `topics.tsv`, файл постов удаляется.
- **Доска** — удаляются все её треды (и файлы постов), затем строка доски из `boards.tsv`.

В UI перед удалением показывается `confirm(...)`.

---

## 9. Безопасность (учебный минимум)

| Мера | Зачем |
|------|--------|
| `escapeHtml` | Защита от XSS |
| Лимит тела запроса 1 МБ | Защита от огромных POST |
| Проверка path traversal для static | Не читать файлы вне `static/` |
| Безопасные id тредов (UUID-шаблон) | Не писать произвольные пути в `data/posts/` |
| Заголовки `X-Frame-Options`, `X-Content-Type-Options` | Базовая защита браузера |
| Нет авторизации | Намеренно по ТЗ; кнопки удаления доступны всем |

Для реального интернета понадобились бы CSRF-токены, rate limit, настоящая админка и т.д. Здесь этого нет осознанно.

---

## 10. Сборка без IDE

```bash
mkdir -p out
find src -name "*.java" > sources.txt
javac --release 17 -encoding UTF-8 -d out @sources.txt
jar --create --file forum-server.jar --main-class Main -C out .
java -jar forum-server.jar
```

На Windows то же делает `build.bat`.

---

## 11. Возможные улучшения (идеи для развития)

- Keep-Alive / HTTP pipeline (сейчас `Connection: close`)
- Пагинация тредов и постов
- Поиск по заголовкам
- Простая модерация по паролю в конфиге
- Картинки (multipart upload)
- Логирование запросов в файл
- Юнит-тесты на Router и FileStorage

---

## 12. Краткий итог

Проект показывает полный путь от **TCP-сокета** до **страницы форума**:

1. Сервер принимает соединение и парсит HTTP вручную.  
2. Router выбирает обработчик по методу и пути.  
3. Handler через Service и Storage читает/пишет данные.  
4. Ответ собирается в HTML (или редирект / статический файл) и уходит клиенту.

Всё это — на чистой Java, с понятной структурой пакетов и файловым хранилищем, которое можно открыть и посмотреть даже без запуска сервера.
