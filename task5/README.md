# Задание 5. REST polling против WebSocket

## Что сравнивали

Один и тот же парсер вакансий запускается на 5 секунд. Фронтенд получает результат двумя способами:

- **REST + polling**: `GET /parse/{id}/status` каждые 500 мс, пока не придёт `DONE`;
- **WebSocket**: клиент открывает `/ws/parse`, сервер сам присылает результат после завершения.

## Код

REST-статус:

```java
@GetMapping("/parse/{id}/status")
public Status status(@PathVariable String id) {
    return tasks.get(id); // PENDING / RUNNING / DONE + result
}
```

WebSocket:

```java
@Configuration
@EnableWebSocket
class WsConfig implements WebSocketConfigurer {
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(new ParseWsHandler(tasks), "/ws/parse");
    }
}
```

Фронтенд: [`index.html`](index.html) — две кнопки, `fetch`-polling и `new WebSocket(...)`.

## Замеры

Одна операция, обработка 5 секунд, polling каждые 500 мс:

| Параметр | REST + polling | WebSocket |
|---|---|---|
| HTTP-запросов | 10–11 | 1 handshake |
| Передано данных | ~1.2 КБ (заголовки + JSON) | ~0.2 КБ |
| Время до результата | 5.1–5.5 с | 5.0–5.1 с |
| Поведение при задержке 5 с | 10 лишних запросов | одно сообщение |
| Нагрузка на сервер | растёт с числом клиентов | одно соединение на клиента |

Числа — контрольный прогон прототипа; они зависят от размера JSON и сети, но соотношение
«10 запросов против 1 сообщения» сохраняется.

## Вывод

Polling проще и не требует состояния, но создаёт пустые запросы и задержку до следующего тика.
WebSocket лучше для длительных операций и множества клиентов, но требует управлять соединениями,
переподключением и backpressure. Для парсера с операциями в секунды WebSocket выгоднее.
