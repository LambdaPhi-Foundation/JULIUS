# M9 Benchmark

Single-thread measurement of `InterestService.interest` called normally through the COBOL agent.

## Measured result
- Calls: 10000
- Warm-up calls: 20000 (before timing)
- Total time: 666 ms
- Average per call: 66618.54 ns (66.62 µs)
- Calls per second: 15,011
- Final result: 500.00

## Machine
- CPU: AMD Ryzen 7 7435HS (8 cores, 16 logical processors, 3.1 GHz max clock)
- JDK: openjdk 25.0.5.1 Temurin LTS (OpenJDK 64-Bit Server VM, mixed mode, sharing)

## How it was measured
`System.nanoTime()` taken around a loop of 10000 `InterestService.interest("100.00", "0.0500", i % 100 + 1)` calls through the agent, preceded by a 20000-call warm-up. Elapsed wall time divided by call count. Single-thread measurement only.
