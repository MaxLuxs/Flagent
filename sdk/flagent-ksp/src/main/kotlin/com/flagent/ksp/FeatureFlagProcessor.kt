package com.flagent.ksp

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFile
import com.google.devtools.ksp.validate

class FeatureFlagProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger
) : SymbolProcessor {

    private var generated = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val symbols = resolver.getSymbolsWithAnnotation(ANNOTATION).toList()
        val invalid = symbols.filterNot { it.validate() }
        if (generated) return invalid

        val classes = symbols.filterIsInstance<KSClassDeclaration>().filter { it.validate() }
        if (classes.isEmpty()) return invalid

        val bindings = mutableListOf<Binding>()
        val files = mutableListOf<KSFile>()
        for (declaration in classes) {
            if (declaration.classKind != ClassKind.CLASS) {
                logger.error("@FeatureFlag is only supported on classes", declaration)
                continue
            }
            val annotation = declaration.annotations.first {
                it.annotationType.resolve().declaration.qualifiedName?.asString() == ANNOTATION
            }
            val key = annotation.arguments.first { it.name?.asString() == "value" }.value as? String
            val enabled = annotation.arguments.firstOrNull { it.name?.asString() == "enabled" }?.value as? Boolean ?: true
            val qualified = declaration.qualifiedName?.asString()
            if (key.isNullOrBlank() || qualified == null) {
                logger.error("@FeatureFlag needs a flag key", declaration)
                continue
            }
            val superType = declaration.superTypes
                .map { it.resolve().declaration }
                .filterIsInstance<KSClassDeclaration>()
                .firstOrNull { it.classKind == ClassKind.INTERFACE }
            if (superType?.qualifiedName == null) {
                logger.error("@FeatureFlag class must implement an interface", declaration)
                continue
            }
            declaration.containingFile?.let { files.add(it) }
            bindings.add(
                Binding(
                    key = key,
                    enabled = enabled,
                    impl = qualified,
                    api = superType.qualifiedName!!.asString(),
                    apiName = superType.simpleName.asString()
                )
            )
        }

        val grouped = bindings.groupBy { it.key }
        for ((key, group) in grouped) {
            val apis = group.map { it.api }.toSet()
            if (apis.size != 1) {
                logger.error("@FeatureFlag(\"$key\") implementations must share one interface")
            }
            if (group.none { it.enabled } || group.none { !it.enabled }) {
                logger.error("@FeatureFlag(\"$key\") needs enabled=true and enabled=false classes")
            }
            if (group.count { it.enabled } != 1 || group.count { !it.enabled } != 1) {
                logger.error("@FeatureFlag(\"$key\") needs exactly one class for each enabled value")
            }
        }

        if (bindings.isEmpty()) return invalid
        generated = true
        write(bindings, files)
        return invalid
    }

    private fun write(bindings: List<Binding>, files: List<KSFile>) {
        val body = buildString {
            appendLine("package com.flagent.featureflags")
            appendLine()
            appendLine("object FeatureFlagBindings {")
            for ((key, group) in bindings.groupBy { it.key }) {
                val on = group.first { it.enabled }
                val off = group.first { !it.enabled }
                val method = methodName(on.apiName)
                appendLine("    const val ${constantName(key)}: String = \"$key\"")
                appendLine("    fun $method(enabled: Boolean): ${on.api} =")
                appendLine("        if (enabled) ${on.impl}() else ${off.impl}()")
                appendLine()
            }
            appendLine("}")
        }
        val file = codeGenerator.createNewFile(
            Dependencies(true, *files.toTypedArray()),
            "com.flagent.featureflags",
            "FeatureFlagBindings"
        )
        file.write(body.toByteArray())
        file.close()
    }

    private fun methodName(apiName: String): String =
        apiName.replaceFirstChar { it.lowercase() }

    private fun constantName(key: String): String =
        key.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_')

    private data class Binding(
        val key: String,
        val enabled: Boolean,
        val impl: String,
        val api: String,
        val apiName: String
    )

    companion object {
        const val ANNOTATION = "com.flagent.annotations.FeatureFlag"
    }
}
