import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;

public class IoBenchmark {
    static final int RECORD_SIZE = 64;
    static byte[] record(int i) {
        byte[] b = new byte[RECORD_SIZE];
        String s = String.format("%010d|%s", i, "payload-" + i);
        byte[] sb = s.getBytes();
        System.arraycopy(sb, 0, b, 0, Math.min(sb.length, b.length));
        return b;
    }

    static long rafWrite(Path p, int n) throws Exception {
        try (RandomAccessFile f = new RandomAccessFile(p.toFile(), "rw")) {
            f.setLength(0);
            long t = System.nanoTime();
            for (int i = 0; i < n; i++) f.write(record(i));
            f.getFD().sync();
            return System.nanoTime() - t;
        }
    }

    static long channelWrite(Path p, int n) throws Exception {
        try (FileChannel ch = FileChannel.open(p, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            ByteBuffer buf = ByteBuffer.allocate(RECORD_SIZE * 1024);
            long t = System.nanoTime();
            for (int i = 0; i < n; i++) {
                if (buf.remaining() < RECORD_SIZE) { buf.flip(); ch.write(buf); buf.clear(); }
                buf.put(record(i));
            }
            buf.flip(); ch.write(buf); ch.force(true);
            return System.nanoTime() - t;
        }
    }

    static long mappedWrite(Path p, int n) throws Exception {
        try (FileChannel ch = FileChannel.open(p, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            long t = System.nanoTime();
            MappedByteBuffer buf = ch.map(FileChannel.MapMode.READ_WRITE, 0, (long) n * RECORD_SIZE);
            for (int i = 0; i < n; i++) buf.put(record(i));
            buf.force();
            return System.nanoTime() - t;
        }
    }

    static long readSeq(Path p, int n) throws Exception {
        long t = System.nanoTime();
        try (FileChannel ch = FileChannel.open(p, StandardOpenOption.READ)) {
            ByteBuffer buf = ByteBuffer.allocate(RECORD_SIZE * 1024);
            while (ch.read(buf) > 0) { buf.clear(); }
        }
        return System.nanoTime() - t;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("upp-io");
        int[] sizes = {10_000, 50_000, 100_000};
        System.out.println("records,method,write_ms,read_ms,file_kb");
        for (int n : sizes) {
            Path a = dir.resolve("a-" + n + ".bin");
            Path b = dir.resolve("b-" + n + ".bin");
            Path c = dir.resolve("c-" + n + ".bin");
            long wa = rafWrite(a, n); long ra = readSeq(a, n);
            long wb = channelWrite(b, n); long rb = readSeq(b, n);
            long wc = mappedWrite(c, n); long rc = readSeq(c, n);
            System.out.printf("%d,RandomAccessFile,%.1f,%.1f,%d%n", n, wa/1e6, ra/1e6, Files.size(a)/1024);
            System.out.printf("%d,FileChannel,%.1f,%.1f,%d%n", n, wb/1e6, rb/1e6, Files.size(b)/1024);
            System.out.printf("%d,MappedByteBuffer,%.1f,%.1f,%d%n", n, wc/1e6, rc/1e6, Files.size(c)/1024);
        }
    }
}
