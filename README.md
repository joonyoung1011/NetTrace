# NetTrace

NetTrace is a Kotlin-based network monitoring and diagnostic tool designed to detect network instability, connection interruptions, and latency spikes.

## Project Goal

Online gaming requires a stable network connection, but unexpected latency spikes and disconnections can occur even when Wi-Fi signal strength appears strong.

NetTrace helps users investigate these problems by monitoring network connectivity, recording network events, and comparing network performance.

## MVP Features

1. **Network Connectivity Monitoring**
   - Automatically detect the default gateway.
   - Monitor gateway and external server latency concurrently.

2. **Connection Failure Detection**
   - Detect connection failures, timeouts, and latency spikes.
   - Track connection recovery and outage duration.

3. **Network Event Logging**
   - Record timestamped network measurements.
   - Store monitoring sessions in CSV files.

4. **Wi-Fi Benchmarking and Comparison**
   - Calculate average latency, jitter, failure rate, P95, and P99 latency.
   - Compare different monitoring sessions.
   - Provide basic network diagnostic suggestions.

## Requirements

- macOS
- JDK 25
- Git
- Internet access for the initial build

Gradle Wrapper is included. IntelliJ IDEA is encouraged.

## Installation

```bash
git clone https://github.com/joonyoung1011/NetTrace.git
cd NetTrace/NetTrace-code

java -version
chmod +x gradlew
./gradlew clean build
```

## Usage

### Network Monitoring

```bash
./gradlew run
```

Monitor a specific external host:

```bash
./gradlew run --args="monitor 8.8.8.8"
```

Press `Ctrl+C` to stop monitoring. Measurements are automatically saved in the `logs/` directory.

### Benchmark

```bash
./gradlew run --args="benchmark logs/{session}.csv"
```

### Compare Networks

```bash
./gradlew run --args="compare logs/{session-a}.csv logs/{session-b}.csv"
```

Both sessions must use the same external host.

### Network Diagnostics

```bash
./gradlew run --args="diagnose logs/{session}.csv"
```

### Help

```bash
./gradlew run --args="help"
```

Replace the example CSV filenames with actual files generated during monitoring.

## Default Configuration

| Parameter | Value |
| --- | --- |
| External Host | 1.1.1.1 |
| Target Monitoring Interval | 1000 ms |
| Probe Timeout | 2000 ms |
| Latency Spike Threshold | 100 ms |
| Log Directory | `logs/` |

## Example Output

```text
(My Test case)

Gateway: 100.70.48.1
External Host: 1.1.1.1

[15:27:41] GATEWAY  | 100.70.48.1 | 51.19 ms  | NORMAL
[15:27:41] EXTERNAL | 1.1.1.1     | 60.55 ms  | NORMAL
[15:27:42] GATEWAY  | 100.70.48.1 | 93.37 ms  | NORMAL
[15:27:42] EXTERNAL | 1.1.1.1     | 102.69 ms | LATENCY_SPIKE
```

## Technology Stack

- **Language:** Kotlin (JVM 25)
- **System Utilities:** macOS `ping` and `route`
- **Concurrency:** Java ExecutorService
- **Build Tool:** Gradle (Kotlin DSL)
- **Data Storage:** CSV
- **Testing:** JUnit 5 and Kotlin Test
- **Version Control:** Git and GitHub
- **IDE:** IntelliJ IDEA

## Architecture

![NetTrace Architecture](docs/Net%20Trace%20Architecture.drawio.png)

```text
src/main/kotlin/dev/nettrace/
├── Main.kt
├── network/
├── monitor/
├── logging/
├── benchmark/
└── diagnostics/
```
## Testing

Run automated tests:

```bash
./gradlew test
```

Run a complete build:

```bash
./gradlew clean build
```

### Testing Strategy

Unit tests focus on individual components, while integration testing verifies the complete workflow from network monitoring to benchmark analysis.

The testing plan includes:

- Successful and unsuccessful connectivity checks.
- Gateway detection and missing gateway information.
- Connection failures and recovery.
- Latency spike detection.
- CSV writing, reading, and malformed data.
- Benchmark calculations and comparison.
- Empty input and missing files.
- Monitoring without an active network connection.
- Fresh-clone installation and execution.

### Real-World Test Results

A monitoring session was conducted on November 29, 2026, for approximately 110 seconds.

| Metric | Gateway | External |
| --- | ---: | ---: |
| Samples | 111 | 111 |
| Failure Rate | 0.00% | 0.00% |
| Average Latency | 13.22 ms | 24.32 ms |
| Maximum Latency | 92.81 ms | 103.71 ms |
| Jitter | 12.71 ms | 13.49 ms |
| P95 Latency | 71.32 ms | 91.18 ms |
| P99 Latency | 92.63 ms | 102.05 ms |
| Latency Spikes | 0 | 3 |

Although all connectivity checks succeeded, recurring latency increases were observed.

Gateway and external latency often increased around the same time. Several increases occurred approximately 11–12 seconds apart.

This demonstrates that a network can remain connected while experiencing unstable latency. However, additional measurements are needed to determine the exact cause.

## Changes from Initial Plan

The original project goal remains unchanged.

During development, the benchmarking feature was expanded to include P95 and P99 latency, connection recovery tracking, and basic diagnostic suggestions.

Benchmarking uses recorded CSV sessions instead of requiring a separate measurement process.

## Limitations

- Currently supports macOS only.
- ICMP probe failures do not always indicate internet outages.
- Monitoring intervals may vary depending on probe execution time.
- Diagnostic results suggest possible causes rather than confirm them.
- Network bandwidth and throughput are not measured.

## Roadmap

### Do — MVP

- [x] Project initialization
- [x] Connectivity checking
- [x] Automatic gateway detection
- [x] Continuous network monitoring
- [x] CSV logging
- [x] Wi-Fi benchmarking
- [x] Network comparison and basic diagnostics
- [ ] Final MVP testing and stabilization
- [ ] Fresh-clone verification

### Schedule — Additional Features

- [ ] **Automatic Wi-Fi Information Collection:** Collect SSID, signal strength, frequency band, and access point information.
- [ ] **Advanced Network Diagnostics:** Provide more detailed analysis of potential network problems.
- [ ] **GUI:** Build a desktop dashboard to visualize network performance.

Additional features will be developed on separate feature branches before being merged into `main`.

## Project Documentation

The project planning documents are available in the `docs/` directory.

- HW9 Eisenhower Matrix
- NetTrace System Architecture

## Author

Joonyoung Seo

Purdue University — CS 19300

## References

### macOS Networking Commands

- `ping(8)` — ICMP connectivity checks and round-trip latency measurements.
- `route(8)` — Default gateway detection and routing information.
- `networksetup(8)` — Network interface and Wi-Fi configuration.
- `system_profiler(8)` — System and wireless network information.

### Command Examples

```bash
# Check connectivity and latency
ping -n -c 1 -W 2000 1.1.1.1

# Detect the default gateway
route -n get default

# List network interfaces
networksetup -listallhardwareports

# Retrieve the current Wi-Fi network
networksetup -getairportnetwork en0

# Retrieve wireless network information
system_profiler SPAirPortDataType
```

### Documentation

The macOS manual pages can be accessed directly from the terminal:

```bash
man ping
man route
man networksetup
man system_profiler
```

- [Apple macOS Terminal User Guide](https://support.apple.com/guide/terminal/welcome/mac)
- [Java ProcessBuilder Documentation](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/ProcessBuilder.html)
- [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/)
- [Markdown.kr (Korean)](https://markdown.kr/guide.php)
- [Markdown Writing Guide(English)](https://docs.github.com/en/get-started/writing-on-github/getting-started-with-writing-and-formatting-on-github/basic-writing-and-formatting-syntax)