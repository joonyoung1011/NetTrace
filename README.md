# NetTrace

NetTrace is a Kotlin-based command-line tool for network monitoring,
connection failure detection, performance benchmarking, and network diagnostics.

## Project Goal

Online gaming requires a stable network connection, but latency spikes and
disconnections can occur even when Wi-Fi signal strength appears strong.

NetTrace helps users investigate these problems by monitoring network
connectivity, recording network events, and comparing network performance.

## Features

### Network Connectivity Monitoring

- Automatically detects the default gateway.
- Monitors gateway and external server latency concurrently.
- Displays network measurements in real time.

### Connection Failure Detection

- Detects connection failures, timeouts, and latency spikes.
- Tracks connection recovery and estimated outage duration.

### Network Event Logging

- Records timestamped network measurements.
- Stores monitoring sessions in CSV files.
- Automatically saves measurements during monitoring.

### Network Benchmarking and Comparison

- Calculates average, minimum, and maximum latency.
- Calculates jitter, failure rate, P95, and P99 latency.
- Compares recorded monitoring sessions.
- Provides basic network diagnostic suggestions.

### Automatic Wi-Fi Information Collection

- Automatically detects the wireless network interface.
- Collects available wireless network information:
   - SSID and connection status
   - PHY mode and security mode
   - Channel, frequency band, and channel width
   - Signal strength (RSSI), noise level, and SNR
   - Transmit rate and MCS index
- Stores Wi-Fi snapshots in separate `.wifi.json` files.
- Displays recorded Wi-Fi information in benchmark, comparison,
  and diagnostic results.
- Supports existing CSV logs without Wi-Fi metadata.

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

Start monitoring with the default external host:

```bash
./gradlew run
```

Monitor a specific external host:

```bash
./gradlew run --args="monitor 8.8.8.8"
```

Press `Ctrl+C` to stop monitoring.

Network measurements and available Wi-Fi information are automatically
saved in the `logs/` directory.

### Benchmark

```bash
./gradlew run --args="benchmark logs/{session}.csv"
```

Displays network statistics and recorded Wi-Fi information.

### Compare Networks

```bash
./gradlew run --args="compare logs/{session-a}.csv logs/{session-b}.csv"
```

Both sessions must use the same external host.

For meaningful comparisons, use similar monitoring durations
and network conditions.

### Network Diagnostics

```bash
./gradlew run --args="diagnose logs/{session}.csv"
```

Displays network statistics and potential causes of network instability.

### Help

```bash
./gradlew run --args="help"
```

Replace the example CSV filenames with actual files generated during monitoring.

## Default Configuration

| Parameter | Value |
| --- | --- |
| External Host | `1.1.1.1` |
| Target Monitoring Interval | 1000 ms |
| Probe Timeout | 2000 ms |
| Latency Spike Threshold | 100 ms |
| Wi-Fi Information Collection | Enabled |
| Log Directory | `logs/` |

## Example Output

### Network Monitoring

```text
================================
            NetTrace
    Network Diagnostic Tool
================================

[20:24:44] GATEWAY  | 100.70.48.1 | 3.70 ms   | NORMAL
[20:24:44] EXTERNAL | 1.1.1.1     | 13.78 ms  | NORMAL
[20:24:45] GATEWAY  | 100.70.48.1 | 77.74 ms  | NORMAL
[20:24:45] EXTERNAL | 1.1.1.1     | 85.91 ms  | NORMAL
[20:24:46] GATEWAY  | 100.70.48.1 | 107.79 ms | LATENCY_SPIKE
[20:24:46] EXTERNAL | 1.1.1.1     | 115.97 ms | LATENCY_SPIKE
```

### Wi-Fi Information

Illustrative output based on wireless information collected on macOS:

```text
========== Wi-Fi Information ==========

Interface       : en0
Status          : Connected
SSID            : N/A
BSSID           : N/A
PHY Mode        : 802.11ax
Channel         : 133
Frequency Band  : 6GHz
Channel Width   : 80 MHz
Signal Strength : -48 dBm
Noise Level     : -94 dBm
SNR             : 46 dB
Transmit Rate   : 1200.0 Mbps
MCS Index       : 11
Security        : wpa2_enterprise
Country Code    : US
```

Unavailable or restricted information is displayed as `N/A`.

## Network Events

| Event | Description |
| --- | --- |
| `NORMAL` | Successful probe below the latency threshold |
| `LATENCY_SPIKE` | Latency reaches or exceeds the threshold |
| `CONNECTION_LOST` | First failed probe |
| `CONNECTION_DOWN` | Continued probe failures |
| `CONNECTION_RESTORED` | First successful probe after a failure |

## Data Storage

Each monitoring session generates a CSV file and, when available,
a corresponding Wi-Fi metadata file.

```text
logs/
├── nettrace_{timestamp}_{id}.csv
└── nettrace_{timestamp}_{id}.wifi.json
```

### CSV

Stores timestamped network measurements.

```csv
timestamp,target,host,reachable,latency_ms,event,outage_duration_ms,error
```

### JSON

Stores Wi-Fi information collected at the beginning of the session.

Wi-Fi metadata is stored separately to preserve compatibility
with existing CSV logs.

Generated session files are excluded from version control.

## Technology Stack

| Category | Technology |
| --- | --- |
| Language | Kotlin (JVM 25) |
| System Utilities | macOS `ping`, `route`, `networksetup`, `system_profiler` |
| Concurrency | Java ExecutorService |
| Build Tool | Gradle (Kotlin DSL) |
| Data Storage | CSV, JSON |
| JSON Processing | Gson |
| Testing | JUnit 5, Kotlin Test |
| Version Control | Git, GitHub |
| IDE | IntelliJ IDEA |

## Architecture

![NetTrace Architecture](docs/Net%20Trace%20Architecture.drawio.png)

### Project Structure

```text
NetTrace/
├── README.md
├── docs/
└── NetTrace-code/
    ├── build.gradle.kts
    ├── settings.gradle.kts
    ├── gradlew
    ├── gradle/
    └── src/
        ├── main/kotlin/dev/nettrace/
        │   ├── Main.kt
        │   ├── network/
        │   ├── monitor/
        │   ├── logging/
        │   ├── benchmark/
        │   ├── diagnostics/
        │   └── wifi/
        └── test/kotlin/dev/nettrace/
```

### Component Responsibilities

| Component | Responsibility |
| --- | --- |
| `Main.kt` | CLI command handling and output |
| `network` | Connectivity checks and gateway detection |
| `monitor` | Continuous monitoring and network event tracking |
| `logging` | CSV session logging |
| `benchmark` | Statistical analysis and session comparison |
| `diagnostics` | Network diagnostic suggestions |
| `wifi` | Wi-Fi information collection and metadata storage |

## Testing

Run automated tests:

```bash
./gradlew test
```

Run Wi-Fi component tests:

```bash
./gradlew test --tests "dev.nettrace.wifi.*"
```

Run a complete build:

```bash
./gradlew clean build
```

### Testing Strategy

Unit tests verify individual components, while manual integration tests
verify the complete monitoring and analysis workflow.

- Connectivity checking and gateway detection
- Connection failure and recovery tracking
- Latency spike detection
- CSV writing, reading, and validation
- Benchmark calculations and session comparison
- Wi-Fi information parsing
- JSON serialization and deserialization
- Missing or malformed Wi-Fi metadata
- Fresh-clone installation and execution

### Real-World Test Results

A monitoring session was conducted on November 29, 2026,
for approximately 110 seconds.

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

Although all connectivity checks succeeded, recurring latency increases
were observed.

Gateway and external latency often increased around the same time,
with several increases occurring approximately 11–12 seconds apart.

This demonstrates that a network can remain connected while experiencing
unstable latency. Additional measurements are required to determine
the exact cause.

### Connection Failure and Recovery Test

A manual network disconnection and reconnection test was performed.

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

### Edge Case Testing

| Test | Result |
| --- | --- |
| Unreachable external host | Passed |
| 100% external probe failure | Passed |
| Missing latency values | Passed |
| Identical session comparison | Passed |
| Different external host comparison rejection | Passed |
| Network disconnection and recovery | Passed |
| CSV preservation after Ctrl+C | Passed |
| Wi-Fi information parsing | Passed |
| Wi-Fi metadata serialization | Passed |
| Missing Wi-Fi metadata | Passed |
| Invalid Wi-Fi metadata | Passed |
| Restricted Wi-Fi information | Passed |

When all probes fail, unavailable latency statistics are displayed
as `N/A` instead of zero.

## Changes from Initial Plan

The original project goal remains unchanged.

During development:

- Benchmarking was expanded to include P95 and P99 latency.
- Connection recovery and outage duration tracking were added.
- Benchmarking was implemented using recorded CSV sessions.
- Basic network diagnostic suggestions were added.
- Automatic Wi-Fi information collection was implemented
  as an additional Schedule feature.
- JSON metadata storage was introduced without changing
  the existing CSV format.

## Development Challenges

| Challenge | Solution |
| --- | --- |
| Probe execution delays | Concurrent gateway and external probes |
| Incorrect command handling | Explicit CLI command dispatch |
| Invalid CSV data | Input validation and descriptive errors |
| Monitoring interruption | Shutdown hooks and resource cleanup |
| Restricted Wi-Fi information | Nullable fields and fallback handling |
| Wi-Fi metadata compatibility | Separate JSON metadata files |
| Large system profiler output | Temporary file-based process output |
| GitHub authentication failure | Corrected GitHub CLI account configuration |

## Limitations

- Currently supports macOS only.
- ICMP probe failures do not always indicate internet outages.
- Monitoring intervals may vary depending on probe execution time.
- The default gateway is detected at the beginning of each session.
- Outage duration is estimated from observed probe failures.
- Connection recovery events take priority over latency spike events.
- Diagnostic results suggest possible causes rather than confirm them.
- Network bandwidth and throughput are not measured.
- macOS privacy restrictions may prevent access to SSID and BSSID.
- Wi-Fi information is collected only at the beginning of each session.
- Wi-Fi information may not represent the active routing interface.
- Wi-Fi information is currently provided as reference data rather
  than being directly used by the diagnostic algorithm.

## Roadmap

### Do — MVP

- [x] Project initialization
- [x] Connectivity checking
- [x] Automatic gateway detection
- [x] Continuous network monitoring
- [x] CSV logging
- [x] Network benchmarking
- [x] Network comparison
- [x] Basic network diagnostics
- [x] MVP testing and stabilization
- [x] Fresh-clone MVP verification

### Schedule — Additional Features

- [x] Automatic Wi-Fi information collection
- [ ] Advanced network diagnostics
- [ ] Graphical user interface (GUI)

The Wi-Fi information collection feature was developed separately
on the `feature/wifi-information` branch.

Additional features are developed on separate feature branches
before being merged into `main`.

## Project Documentation

The `docs/` directory contains:

- HW9 Eisenhower Matrix
- NetTrace System Architecture

## Author

Joonyoung Seo

Purdue University — CS 19300

## References

### macOS Networking Commands

| Command | Purpose |
| --- | --- |
| `ping(8)` | Connectivity checks and latency measurements |
| `route(8)` | Default gateway detection |
| `networksetup(8)` | Wireless interface detection |
| `system_profiler(8)` | Wireless network information collection |

```bash
ping -n -c 1 -W 2000 1.1.1.1
route -n get default
networksetup -listallhardwareports
system_profiler SPAirPortDataType -json
```

Manual pages:

```bash
man ping
man route
man networksetup
man system_profiler
```

### Documentation

- [Apple macOS Terminal User Guide](https://support.apple.com/guide/terminal/welcome/mac)
- [Java ProcessBuilder Documentation](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ProcessBuilder.html)
- [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/)
- [Gson User Guide](https://github.com/google/gson/blob/main/UserGuide.md)
- [Markdown.kr (Korean)](https://markdown.kr/guide.php)
- [Markdown Writing Guide (English)](https://docs.github.com/en/get-started/writing-on-github/getting-started-with-writing-and-formatting-on-github/basic-writing-and-formatting-syntax)

### AI Usage

- [ChatGPT — Network/Wi-Fi Commands and Data Storage](https://chatgpt.com/share/6b0cd9f7-2354-83ea-b5de-a3338a9d2424)
- [ChatGPT — CLI UI Design](https://chatgpt.com/share/6b0cdc7f-2954-83ea-b6e2-e51f427be15a)