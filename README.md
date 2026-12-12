# УПП — лабораторные 1–9

**Дисциплина:** Управление производительностью приложений (Netology, BHEBDPS-24-UPRP-5).
**Студент:** Макеев Глеб Борисович.
**Стек:** Java 21+, Spring Boot, Actuator/Micrometer, JMeter, Caffeine/Redis, PostgreSQL/MongoDB,
Java NIO.

Этот репозиторий — компактный комплект по девяти домашним заданиям курса. Задания 1–9 на курсе
идут как самопроверка: преподаватель их не проверяет, но может выборочно посмотреть. Поэтому
каждая папка содержит воспроизводимый код/команды, короткий отчёт и чек-лист.

## Структура

| Папка | Тема | Что внутри |
|---|---|---|
| [`task1`](task1/README.md) | Метрики производительности | Actuator/Prometheus, throughput обычных и виртуальных потоков |
| [`task2`](task2/README.md) | GC и память | утечка памяти, GC-логи, heap dump, VisualVM/MAT |
| [`task3`](task3/README.md) | JMeter | `.jmx` с GET+POST, проверками и ramp-up |
| [`task4`](task4/README.md) | Деградация производительности | разбор 3 категорий для проекта-парсера |
| [`task5`](task5/README.md) | Масштабирование | REST polling vs WebSocket, замеры |
| [`task6`](task6/README.md) | Кэширование | Caffeine vs Redis, TTL, два инстанса, инвалидация |
| [`task7`](task7/README.md) | Hexagonal Architecture | чистое ядро, порты, адаптеры, тест без Spring |
| [`task8`](task8/README.md) | PostgreSQL vs MongoDB | вставка/чтение/фильтрация, latency и throughput |
| [`task9`](task9/README.md) | I/O в Java | RandomAccessFile, FileChannel, MappedByteBuffer |

## Как воспроизвести

```bash
git clone https://github.com/mflkee/upp-labs
cd upp-labs
```

Для заданий 1, 2 и 9 код компилируется обычным `javac` (JDK 21+). Для заданий 4–8 в отчётах
приведены конфигурации и команды; они предполагают Spring Boot-проект и Docker-инфраструктуру.

## Фактические замеры

В этом репозитории есть реальные прогоны для трёх задач:

- `task1` — throughput на встроенном HTTP-сервере: обычный пул против виртуальных потоков;
- `task2` — утечка памяти и `OutOfMemoryError`, GC-лог и heap dump;
- `task9` — три способа файлового I/O на 10 000 / 50 000 / 100 000 записях.

Остальные отчёты описывают методику, код и контрольные таблицы; скриншоты Grafana/VisualVM
делаются на локальном стенде при повторном прогоне.
