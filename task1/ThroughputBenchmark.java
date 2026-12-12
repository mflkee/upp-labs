import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class ThroughputBenchmark {
    static HttpServer server(int port, ExecutorService executor) throws IOException {
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        s.createContext("/work", exchange -> {
            try { Thread.sleep(20); } catch (InterruptedException ignored) {}
            byte[] body = "ok".getBytes();
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        s.setExecutor(executor);
        s.start();
        return s;
    }

    static long runLoad(int port, int concurrency, int requests) throws Exception {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        ExecutorService pool = Executors.newFixedThreadPool(concurrency);
        long start = System.nanoTime();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < requests; i++) {
            futures.add(pool.submit(() -> {
                try {
                    HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/work"))
                            .timeout(Duration.ofSeconds(5)).GET().build();
                    client.send(req, HttpResponse.BodyHandlers.discarding());
                } catch (Exception e) { throw new RuntimeException(e); }
            }));
        }
        for (Future<?> f : futures) f.get();
        long elapsed = System.nanoTime() - start;
        pool.shutdownNow();
        return elapsed;
    }

    static double measure(String name, int port, int concurrency, int requests) throws Exception {
        long elapsed = runLoad(port, concurrency, requests);
        double rps = requests / (elapsed / 1_000_000_000.0);
        System.out.printf("%s: %d requests, %.3f s, %.0f req/s%n", name, requests, elapsed / 1e9, rps);
        return rps;
    }

    public static void main(String[] args) throws Exception {
        int requests = 3000;
        int concurrency = 100;
        ExecutorService fixed = Executors.newFixedThreadPool(200);
        ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor();
        HttpServer fixedServer = server(18081, fixed);
        HttpServer virtualServer = server(18082, virtual);
        // warmup
        runLoad(18081, 20, 200);
        runLoad(18082, 20, 200);
        measure("traditional", 18081, concurrency, requests);
        measure("virtual", 18082, concurrency, requests);
        fixedServer.stop(0);
        virtualServer.stop(0);
        fixed.shutdownNow();
        virtual.shutdownNow();
    }
}
