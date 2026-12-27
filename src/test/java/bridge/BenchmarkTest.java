package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BenchmarkTest {

    @Test
    void interestBenchmark() throws Throwable {
        InterestService service = new InterestService();

        // Warm up
        int warmup = 20000;
        for (int i = 0; i < warmup; i++) {
            service.interest(new BigDecimal("100.00"), new BigDecimal("0.0500"), 1);
        }

        // Benchmark: 10000 calls through the agent
        int iterations = 10000;
        long start = System.nanoTime();
        BigDecimal result = BigDecimal.ZERO;
        for (int i = 0; i < iterations; i++) {
            result = service.interest(new BigDecimal("100.00"), new BigDecimal("0.0500"), i % 100 + 1);
        }
        long end = System.nanoTime();

        long totalNs = end - start;
        double avgNsPerCall = (double) totalNs / iterations;

        System.out.println("Benchmark: " + iterations + " InterestService.interest calls via agent");
        System.out.println("Warm-up calls: " + warmup);
        System.out.println("Final result: " + result);
        System.out.println("Total time: " + (totalNs / 1_000_000) + " ms");
        System.out.printf("Average per call: %.2f ns (%.2f µs)%n", avgNsPerCall, avgNsPerCall / 1000.0);
        System.out.printf("Calls per second: %,.0f%n", 1_000_000_000.0 / avgNsPerCall);
        System.out.println("Single-thread measurement.");

        assertEquals(new BigDecimal("50.00"), service.interest(new BigDecimal("100.00"), new BigDecimal("0.0500"), 10));
    }
}
