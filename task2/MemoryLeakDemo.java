import java.util.*;

public class MemoryLeakDemo {
    static final List<byte[]> LEAK = new ArrayList<>();
    public static void main(String[] args) throws Exception {
        System.out.println("pid=" + ProcessHandle.current().pid());
        for (int i = 0; i < 10_000; i++) {
            LEAK.add(new byte[64 * 1024]);
            if (i % 500 == 0) {
                System.out.printf("allocated=%d heapUsed=%d MB%n", i, usedMb());
                Thread.sleep(100);
            }
        }
        System.out.println("done heapUsed=" + usedMb() + " MB");
    }
    static long usedMb() {
        Runtime r = Runtime.getRuntime();
        return (r.totalMemory() - r.freeMemory()) / (1024 * 1024);
    }
}
