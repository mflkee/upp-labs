# Задание 3. Нагрузочное тестирование в JMeter

## Сценарий

Тест проверяет два типа запросов к сервису-парсеру:

- `GET /final/answer` — чтение списка вакансий с пагинацией;
- `POST /final/posts` — приём новой вакансии.

В Thread Group: 10 потоков, ramp-up 5 секунд, 10 итераций. Ответы валидируются assertion'ами
`200 OK`; для POST проверяется, что в ответе есть `id`.

## Файл

[`upp-load-test.jmx`](upp-load-test.jmx) — открыть в Apache JMeter 5.6+.

## Как запустить

```bash
jmeter -n -t upp-load-test.jmx -l results.jtl -e -o report
```

`report/index.html` — Summary Report, Response Times, Throughput, Errors.

## Что смотреть

| Метрика | Где | Норма |
|---|---|---|
| Throughput | Summary Report | растёт до насыщения, затем плато |
| Average / p95 latency | Response Times | p95 не растёт лавинообразно |
| Error % | Summary Report | 0% на 10 потоках |
| Active threads | Graphs | ramp-up без резкого старта |

## Вывод

Сценарий покрывает чтение и запись, использует несколько потоков и проверку ответов. Если при
росте потоков p95 растёт, а throughput падает — ищем блокировки, N+1, нехватку пула соединений
или GC-паузы. Для чистоты замеров перед прогоном прогреваем JVM и смотрим GC-лог.
