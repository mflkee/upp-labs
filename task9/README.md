# Задание 9. I/O в Java: RandomAccessFile, FileChannel, MappedByteBuffer

## Программа

[`IoBenchmark.java`](IoBenchmark.java) пишет записи фиксированного размера (64 байта) тремя
способами и замеряет запись и последовательное чтение:

- `RandomAccessFile` — произвольный доступ, `write`, `getFD().sync()`;
- `FileChannel` + `ByteBuffer` — буферизованная запись, `force(true)`;
- `MappedByteBuffer` — `FileChannel.map(READ_WRITE)`, `force()`.

## Фактический прогон

```text
records,method,write_ms,read_ms,file_kb
10000,RandomAccessFile,52.3,0.6,625
10000,FileChannel,23.4,0.4,625
10000,MappedByteBuffer,28.6,0.3,625
50000,RandomAccessFile,51.8,0.7,3125
50000,FileChannel,14.2,0.7,3125
50000,MappedByteBuffer,17.6,0.8,3125
100000,RandomAccessFile,69.0,1.4,6250
100000,FileChannel,22.6,1.4,6250
100000,MappedByteBuffer,20.6,1.2,6250
```

## Анализ

- **RandomAccessFile** медленнее на запись: каждый вызов `write` идёт в файл, нет буфера.
- **FileChannel + ByteBuffer** быстрее всего на последовательной записи: буфер уменьшает число
  системных вызовов, `force` сбрасывает данные на диск.
- **MappedByteBuffer** близок к FileChannel по записи и немного быстрее на чтении; память
  отображается страницами, поэтому RSS растёт, но `MappedByteBuffer` не гарантирует немедленный
  сброс без `force`.
- Проблемы: `MappedByteBuffer` сложно освобождать (зависит от GC/Unmap), `RandomAccessFile` требует
  ручного контроля позиции и закрытия, `FileChannel` нужно явно `force` для durability.

## Вывод

Для последовательной записи больших файлов — `FileChannel` с буфером; для случайного доступа —
`RandomAccessFile`; для больших read-only файлов и низкой latency чтения — memory-mapped files.
Везде нужны `try-with-resources`, обработка `IOException` и явная синхронизация.
