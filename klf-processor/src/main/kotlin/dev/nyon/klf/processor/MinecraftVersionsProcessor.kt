package dev.nyon.klf.processor

import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated

class MinecraftVersionsProcessor(private val environment: SymbolProcessorEnvironment) : SymbolProcessor {
    private var generated = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (generated) return emptyList()
        generated = true

        val nodes = environment.options.filterKeys { it.startsWith(OPTION_PREFIX) }.toSortedMap()
        if (nodes.isEmpty()) {
            environment.logger.error("No '$OPTION_PREFIX<line>-<loader>' KSP options were provided")
            return emptyList()
        }

        val linesByLoader = nodes.entries.groupBy(
            { (key, _) -> key.substringAfterLast('-') },
            { (key, versions) -> key.removePrefix(OPTION_PREFIX).substringBeforeLast('-') to versions }
        )
        val source = buildString {
            appendLine("package $PACKAGE")
            appendLine()
            appendLine("internal object $CLASS_NAME {")
            appendLine("    val byLoader: Map<String, Map<String, Set<String>>> = mapOf(")
            linesByLoader.forEach { (loader, lines) ->
                appendLine("        \"$loader\" to mapOf(")
                lines.forEach { (line, versions) ->
                    val literals = versions.split(',').map(String::trim).filter(String::isNotEmpty)
                        .joinToString { "\"$it\"" }
                    appendLine("            \"$line\" to setOf($literals),")
                }
                appendLine("        ),")
            }
            appendLine("    )")
            appendLine("}")
        }

        environment.codeGenerator.createNewFile(Dependencies(aggregating = false), PACKAGE, CLASS_NAME)
            .bufferedWriter().use { it.write(source) }
        return emptyList()
    }

    private companion object {
        const val OPTION_PREFIX = "klf.minecraftVersions."
        const val PACKAGE = "dev.nyon.klf"
        const val CLASS_NAME = "SupportedMinecraftVersions"
    }
}

class MinecraftVersionsProcessorProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor = MinecraftVersionsProcessor(environment)
}
