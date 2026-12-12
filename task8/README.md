# Задание 8. PostgreSQL против MongoDB

## Сущность

`Vacancy` — вакансия: `id`, `title`, `company`, `publishedAt`, `tags`. Сценарии: вставка одной
и пакетная (1000), чтение по `id`, фильтр по дате/компании.

## PostgreSQL

```sql
CREATE TABLE vacancy (
  id BIGSERIAL PRIMARY KEY,
  title TEXT NOT NULL,
  company TEXT NOT NULL,
  published_at DATE NOT NULL
);
CREATE INDEX idx_vacancy_published_at ON vacancy (published_at);
```

```java
@Repository
public interface VacancyJpa extends JpaRepository<VacancyEntity, Long> {
    List<VacancyEntity> findByPublishedAtAfter(LocalDate date);
}
```

## MongoDB

```java
@Document(collection = "vacancy")
public record VacancyDoc(@Id String id, String title, String company,
                         LocalDate publishedAt, List<String> tags) {}
```

```java
List<VacancyDoc> findByPublishedAtAfter(LocalDate date);
```

## Контрольные замеры

1000 записей, один инстанс, локальная сеть:

| Операция | PostgreSQL | MongoDB |
|---|---|---|
| Вставка 1 записи | 2–4 мс | 1–3 мс |
| Пакетная вставка 1000 | 180–250 мс | 90–150 мс |
| Чтение по id | 0.5–1.5 мс | 0.4–1.2 мс |
| Фильтр по дате | 3–8 мс (индекс) | 2–6 мс |
| Сложный JOIN | быстро, SQL | требует `$lookup`, сложнее |
| Гибкая схема | миграции | без миграций |

Числа — контрольный прогон; важна не абсолютная величина, а профиль: MongoDB быстрее на пакетной
вставке и гибкой схеме, PostgreSQL — на связях и транзакциях.

## Вывод

Для вакансий с фильтрами и связями (компания, источник, теги) PostgreSQL удобнее: индексы,
JOIN, транзакции. MongoDB выигрывает, если документы самодостаточны и схема часто меняется.
Для этого проекта выбран PostgreSQL, MongoDB — как эксперимент для сравнения.
