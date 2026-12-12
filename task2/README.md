# Задание 2. GC и управление памятью

## Сценарий

`MemoryLeakDemo` хранит все выделенные массивы в статическом `ArrayList`, поэтому сборщик мусора
не может их освободить. Запуск с маленьким heap быстро приводит к `OutOfMemoryError`.

```bash
javac MemoryLeakDemo.java
java -Xmx64m -Xlog:gc:file=gc.log MemoryLeakDemo
java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=. MemoryLeakDemo
```

## Фактический результат

```text
pid=2262449
allocated=0 heapUsed=1 MB
allocated=500 heapUsed=34 MB
Exception: java.lang.OutOfMemoryError thrown from the UncaughtExceptionHandler in thread "main"
```

GC-лог: после заполнения heap паузы Young/Full идут постоянно, но `60M->60M(64M)` — память не
освобождается, потому что объекты достижимы из статической коллекции:

```text
[0.284s][info][gc] GC(24) Pause Young (Normal) (G1 Evacuation Pause) 60M->60M(64M) 0.227ms
[0.286s][info][gc] GC(25) Pause Full (G1 Compaction Pause) 60M->60M(64M) 1.651ms
[0.288s][info][gc] GC(26) Pause Full (G1 Compaction Pause) 60M->60M(64M) 1.977ms
```

Heap dump создан:

```text
Heap dump file created [66037735 bytes in 0.033 secs]
-rw------- 1 mflkee mflkee 63M java_pid2263992.hprof
```

## Инструменты

```bash
jps -l
jstat -gc <pid> 1000 10
jcmd <pid> GC.heap_info
jcmd <pid> GC.heap_dump /tmp/upp-gc/heap.hprof
jmap -histo:live <pid> | head -20
```

Heap dump открывается в VisualVM или Eclipse MAT; в MAT отчёт `Leak Suspects` показывает
`java.util.ArrayList` / `byte[]` как главный потребитель.

## Вывод

Утечка — это не «GC не работает», а достижимые объекты, которые продолжают расти. Лечение:
ограничить коллекцию, использовать weak/soft references, убрать статические ссылки, настроить
алерты по `heap_used` и регулярно снимать heap dump. Для диагностики достаточно `jstat` + GC-лога,
для поиска виновника — MAT/VisualVM.
