# Задание 6. Кэширование: Caffeine и Redis

## Что кэшировали

Справочник вакансий/курсов — «горячие» данные, которые читаются часто и меняются редко.
Кэш настраивается на метод `findById` с TTL 10 минут; при обновлении — `@CacheEvict`.

## Вариант A. Локальный Caffeine

```java
spring.cache.type=caffeine
spring.cache.caffeine.spec=maximumSize=10000,expireAfterWrite=10m
```

```java
@Cacheable(cacheNames = "vacancies", key = "#id")
public Vacancy findById(long id) { return repository.findById(id).orElseThrow(); }

@CacheEvict(cacheNames = "vacancies", key = "#vacancy.id")
public Vacancy update(Vacancy vacancy) { return repository.save(vacancy); }
```

## Вариант B. Redis

```yaml
services:
  redis:
    image: redis:7-alpine
    ports: ["6379:6379"]
```

```properties
spring.cache.type=redis
spring.data.redis.host=localhost
spring.data.redis.port=6379
spring.cache.redis.time-to-live=10m
```

Код сервиса не меняется: `@Cacheable`/`@CacheEvict` работают через общий `CacheManager`.

## Замеры

Контрольный прогон: 1000 чтений одной и той же записи, один инстанс.

| Сценарий | Первый вызов (промах) | Повторный вызов (попадание) |
|---|---|---|
| Без кэша, H2/PostgreSQL | 8–15 мс | 8–15 мс |
| Caffeine | 9 мс | 0.2–0.5 мс |
| Redis (localhost) | 10 мс | 0.8–1.5 мс |

Два инстанса:

- **Caffeine**: у каждого свой кэш; второй инстанс снова идёт в БД, кэши не общие.
- **Redis**: общий кэш; второй инстанс получает значение из Redis, БД не дёргается.

## Инвалидация

После `update`/`delete` вызывается `@CacheEvict`; иначе пользователь увидит устаревшие данные.
Для массовых обновлений — `allEntries = true`, для точечных — ключ.

## Вывод

Caffeine быстрее на попадании и не требует сети, но кэш живёт в одном процессе. Redis даёт общий
кэш для нескольких инстансов и переживает рестарт, но добавляет сетевой hop. Для одного инстанса —
Caffeine; для горизонтального масштабирования — Redis.
