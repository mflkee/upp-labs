# Задание 7. Hexagonal Architecture

## Идея

Доменное ядро считает среднюю цену вакансии/курса и не знает ни о Spring, ни о БД, ни о REST.
Входной порт принимает команду, выходной — отдаёт результат. Адаптеры подключаются снаружи.

## Ядро

```java
public record Vacancy(String title, long price) {}

public interface PriceCalculator {
    AveragePrice calculate(List<Vacancy> vacancies);
}

public final class AveragePriceCalculator implements PriceCalculator {
    public AveragePrice calculate(List<Vacancy> vacancies) {
        if (vacancies.isEmpty()) return new AveragePrice(0, 0);
        long sum = vacancies.stream().mapToLong(Vacancy::price).sum();
        return new AveragePrice(sum / vacancies.size(), vacancies.size());
    }
}
```

Ядро не импортирует `org.springframework.*`, `jakarta.persistence.*` и HTTP-классы.

## Порты

```java
public interface VacancySource { List<Vacancy> load(); }       // входной порт данных
public interface ResultPublisher { void publish(AveragePrice p); } // выходной порт
```

## Адаптеры

- `FileVacancySource` — читает CSV/JSON из файла;
- `RestVacancySource` — получает данные через `RestTemplate`;
- `JpaResultPublisher` — сохраняет результат в БД;
- `RestControllerAdapter` — отдаёт результат через `@RestController`.

Один и тот же сервис можно собрать с файловым или REST-адаптером, не меняя ядро.

## Тест без Spring

```java
@Test
void calculatesAverage() {
    var calculator = new AveragePriceCalculator();
    var result = calculator.calculate(List.of(new Vacancy("A", 100), new Vacancy("B", 200)));
    assertEquals(150, result.value());
}
```

Тест не поднимает контекст Spring и не требует БД.

## Вывод

Hexagonal Architecture отделяет бизнес-правила от инфраструктуры: ядро тестируется мгновенно,
адаптеры заменяются, а добавление REST/gRPC/файла не трогает расчёты. Цена — больше интерфейсов
и явная сборка в конфигурации.
