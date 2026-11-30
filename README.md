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
   - Track connection recovery and estimated outage duration.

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

Gradle Wrapper is included. IntelliJ IDEA is optional.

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

For meaningful comparisons, use similar monitoring durations and network conditions.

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
================================
            NetTrace
    Network Diagnostic Tool
================================
Gateway: 100.70.48.1
External Host: 1.1.1.1

[20:24:44] GATEWAY  | 100.70.48.1 | 3.70 ms   | NORMAL
[20:24:44] EXTERNAL | 1.1.1.1     | 13.78 ms  | NORMAL
[20:24:45] GATEWAY  | 100.70.48.1 | 77.74 ms  | NORMAL
[20:24:45] EXTERNAL | 1.1.1.1     | 85.91 ms  | NORMAL
[20:24:46] GATEWAY  | 100.70.48.1 | 107.79 ms | LATENCY_SPIKE
[20:24:46] EXTERNAL | 1.1.1.1     | 115.97 ms | LATENCY_SPIKE
```

### Network Events

| Event | Description |
| --- | --- |
| `NORMAL` | Successful probe below the latency threshold |
| `LATENCY_SPIKE` | Latency reaches or exceeds the configured threshold |
| `CONNECTION_LOST` | First failed probe |
| `CONNECTION_DOWN` | Continued probe failures |
| `CONNECTION_RESTORED` | First successful probe after a failure |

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

| Package | Responsibility |
| --- | --- |
| `network` | Connectivity checks and gateway detection |
| `monitor` | Continuous monitoring and network event tracking |
| `logging` | CSV session logging |
| `benchmark` | CSV reading, statistical analysis, and comparison |
| `diagnostics` | Network diagnostic suggestions |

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

Unit tests focus on individual components, while manual integration testing verifies the complete workflow from network monitoring to benchmark analysis.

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

### Connection Failure and Recovery Test

A manual network disconnection and reconnection test was performed.

NetTrace successfully detected:

- Connection loss.
- Continued connection failures.
- Connection recovery.
- Estimated outage duration.
- Latency spikes after reconnection.

```text
[20:24:37] EXTERNAL | 1.1.1.1 | N/A      | CONNECTION_LOST
[20:24:40] EXTERNAL | 1.1.1.1 | N/A      | CONNECTION_DOWN
[20:24:43] EXTERNAL | 1.1.1.1 | N/A      | CONNECTION_DOWN
[20:24:43] EXTERNAL | 1.1.1.1 | 39.07 ms | CONNECTION_RESTORED
[20:24:44] EXTERNAL | 1.1.1.1 | 13.78 ms | NORMAL
```

Both gateway and external monitoring continued without crashing.

| Metric | Gateway | External |
| --- | ---: | ---: |
| First Observed Outage Duration | 6.079 s | 6.090 s |
| Maximum Observed Recovery Latency | 683.58 ms | 694.24 ms |

Outage duration is an estimate based on observed probe results.

### Edge Case Testing

| Test | Result |
| --- | --- |
| Unreachable external host | Passed |
| 100% external probe failure | Passed |
| Missing latency values in failed probes | Passed |
| Identical session comparison | Passed |
| Different external host comparison rejection | Passed |
| Network disconnection and recovery | Passed |
| CSV preservation after Ctrl+C | Passed |

When all probes fail, unavailable latency statistics are displayed as `N/A` instead of zero.

## Changes from Initial Plan

The original project goal remains unchanged.

During development, the benchmarking feature was expanded to include P95 and P99 latency, connection recovery tracking, and basic diagnostic suggestions.

Benchmarking uses recorded CSV sessions instead of requiring a separate measurement process.

## Development Challenges

| Challenge | Solution |
| --- | --- |
| Probe execution delays | Concurrent gateway and external probes |
| Incorrect command handling | Explicit CLI command dispatch |
| Invalid CSV data | Input validation and descriptive error messages |
| Monitoring interruption | Shutdown hooks and automatic resource cleanup |
| GitHub authentication failure | Corrected GitHub CLI account configuration |
| Unnecessary tracked files | Updated `.gitignore` |

## Limitations

- Currently supports macOS only.
- ICMP probe failures do not always indicate internet outages.
- Monitoring intervals may vary depending on probe execution time.
- The default gateway is detected at the beginning of each monitoring session.
- Outage duration is estimated from the first observed probe failure.
- Connection recovery events take priority over latency spike events.
- Diagnostic results suggest possible causes rather than confirm them.
- Network bandwidth and throughput are not measured.
- macOS privacy restrictions may prevent access to SSID and BSSID.
- Wi-Fi information is collected only at the beginning of each monitoring session.
- Wi-Fi information may not represent the active routing interface.

## Roadmap

### Do — MVP

- [x] Project initialization
- [x] Connectivity checking
- [x] Automatic gateway detection
- [x] Continuous network monitoring
- [x] CSV logging
- [x] Wi-Fi benchmarking
- [x] Network comparison and basic diagnostics
- [x] Final MVP testing and stabilization
- [x] Fresh-clone verification

### Schedule — Additional Features

- [x] **Automatic Wi-Fi Information Collection:** Collect SSID, signal strength, frequency band, and access point information.
- [ ] **Advanced Network Diagnostics:** Provide more detailed analysis of potential network problems.
- [ ] **GUI:** Build a desktop dashboard to visualize network performance.

Additional features will be developed on separate feature branches before being merged into `main`.

### Wi-Fi Information Collection

- Automatically detects the wireless network interface.
- Collects signal strength, noise, SNR, channel, frequency band, and transmit rate.
- Stores Wi-Fi snapshots in separate `.wifi.json` files.
- Displays wireless information in benchmark, comparison, and diagnostic results.
- Supports existing CSV logs without metadata.

## Project Documentation

The project planning documents are available in the `docs/` directory.

- HW9 Eisenhower Matrix
- NetTrace System Architecture

## Author

Joonyoung Seo

Purdue University — CS 19300

## References

### macOS Networking Commands

Currently used:

- `ping(8)` — ICMP connectivity checks and round-trip latency measurements.
- `route(8)` — Default gateway detection and routing information.

References for planned Wi-Fi information collection:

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

Some wireless information may be restricted by macOS privacy settings.

### Documentation

The macOS manual pages can be accessed directly from the terminal:

```bash
man ping
man route
man networksetup
man system_profiler
```

- [Apple macOS Terminal User Guide](https://support.apple.com/guide/terminal/welcome/mac)
- [Java ProcessBuilder Documentation](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ProcessBuilder.html)
- [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/)
- [Markdown.kr (Korean)](https://markdown.kr/guide.php)
- [Markdown Writing Guide (English)](https://docs.github.com/en/get-started/writing-on-github/getting-started-with-writing-and-formatting-on-github/basic-writing-and-formatting-syntax)
- [AI Usage ChatGPT(Network/Wifi bash command + saving method efficiency)](https://chatgpt.com/share/6b0cd9f7-2354-83ea-b5de-a3338a9d2424)
- [AI Usage ChatGPT(UI Design)](https://chatgpt.com/share/6b0cdc7f-2954-83ea-b6e2-e51f427be15a)
- 