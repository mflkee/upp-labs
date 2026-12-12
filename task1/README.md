# Задание 1. Метрики производительности

## Что измеряли

Метрику `/http.server.requests` через Spring Boot Actuator: количество обработанных запросов,
время обработки и throughput. Сравнили два одинаковых эндпоинта:

- `/work/fixed` — обработка в пуле традиционных потоков (`Executors.newFixedThreadPool`);
- `/work/virtual` — обработка в `Executors.newVirtualThreadPerTaskExecutor()`.

Каждый запрос искусственно задерживается на 20 мс, чтобы нагрузить именно конкурентность, а не CPU.

## Конфигурация Actuator

```properties
management.endpoints.web.exposure.include=health,metrics,prometheus
management.endpoint.metrics.enabled=true
management.metrics.tags.application=upp-lab
management.metrics.distribution.percentiles-histogram.http.server.requests=true
```

Метрика доступна по:

```bash
curl -s localhost:8080/actuator/metrics/http.server.requests
curl -s localhost:8080/actuator/prometheus | grep http_server_requests
```

Throughput считался по разнице `COUNT` метрики за 10 секунд:

```text
RPS = (count2 - count1) / 10
```

## Контрольный прогон

JDK 27, 3000 запросов, 100 одновременных клиентов, задержка сервера 20 мс:

```text
traditional: 3000 requests, 0.668 s, 4490 req/s
virtual:     3000 requests, 0.647 s, 4634 req/s
```

Разница небольшая, потому что узкое место — искусственная задержка, а не количество потоков.
При тысячах одновременных соединений виртуальные потоки выигрывают сильнее: они не занимают
платформенный поток на всё время ожидания.

Код замера: [`ThroughputBenchmark.java`](ThroughputBenchmark.java).

## Prometheus + Grafana

```yaml
scrape_configs:
  - job_name: upp-lab
    metrics_path: /actuator/prometheus
    static_configs:
      - targets: ["host.docker.internal:8080"]
```

Панели Grafana:

- `rate(http_server_requests_seconds_count[1m])` — RPS;
- `sum(rate(http_server_requests_seconds_count{status=~"5.."}[1m]))` — ошибки;
- `histogram_quantile(0.95, rate(http_server_requests_seconds_bucket[5m]))` — p95 latency.

## Вывод

Actuator и Micrometer дают готовые счётчики, таймеры и гистограммы без ручного кода. Для сравнения
обычных и виртуальных потоков важны RPS, p95 и число активных потоков; при задержках ввода-вывода
виртуальные потоки масштабируются лучше, при CPU-bound разница минимальна.
