package dev.nettrace

import dev.nettrace.network.ConnectivityChecker
import dev.nettrace.network.GatewayDetector
import dev.nettrace.network.PingResult

fun main(args: Array<String>) {
    println("================================")
    println("            NetTrace")
    println("    Network Diagnostic Tool")
    println("================================")
    println("          Version: 0.3.0        ")

    val checker = ConnectivityChecker()
    val gatewayDetector = GatewayDetector()

    val externalHost = args.firstOrNull() ?: "1.1.1.1"
    val gateway = gatewayDetector.detect()

    println("Default Gateway: ${gateway ?: "Not detected"}")
    println("External Host: $externalHost")

    try {
        if (gateway != null) {
            println("\n[Gateway Check]")
            printResult(checker.check(gateway))
        } else {
            println("\nGateway check skipped.")
        }

        println("\n[External Connectivity Check]")
        printResult(checker.check(externalHost))

    } catch (e: IllegalArgumentException) {
        println("Error: ${e.message}")
    }
}

private fun printResult(result: PingResult) {
    println("Host: ${result.host}")
    println("Reachable: ${result.reachable}")
    println(
        "Latency: ${result.latencyMs?.let { "$it ms" } ?: "N/A"}"
    )

    result.error?.let {
        println("Error: $it")
    }
}