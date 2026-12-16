package org.example;

import java.net.URI;
import java.net.http.*;
import java.util.concurrent.*;

public class ConcurrentRedirectTest {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();   // 默认不跟随跳转，不会真去访问 google
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:8080/2R9h92")).build();

        int n = 100;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);      // 发令枪：让 100 个线程同时出发
        CountDownLatch done = new CountDownLatch(n);
        for (int i = 0; i < n; i++) {
            pool.submit(() -> {
                try {
                    start.await();                         // 都在这里等着
                    HttpResponse<Void> resp = client.send(req, HttpResponse.BodyHandlers.discarding());
                    System.out.println(resp.statusCode());
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();   // 开枪！
        done.await();
        pool.shutdown();
    }
}