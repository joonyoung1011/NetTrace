package dev.nettrace

import dev.nettrace.network.ConnectivityChecker

fun main(args: Array<String>) {
    println("================================")
    println("            NetTrace            ")
    println("    Network Diagnostic Tool")
    println("================================")
    println("          Version: 0.1.0        ")

    val host = args.firstOrNull() ?: "1.1.1.1"

    val checker = ConnectivityChecker()

    println("Checking connectivity to $host...")

    try {

        val result = checker.check(host)

        println("Host: ${result.host}")
        println("Reachable: ${result.reachable}")
        println(
            "Latency: ${result.latencyMs?.let { "$it ms" } ?: "N/A"}"
        )
        result.error?.let {
            println("Error: $it")
        }
    } catch (e: IllegalArgumentException) {
        println("Error: ${e.message}")
    }
}