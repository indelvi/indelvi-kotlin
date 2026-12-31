package com.indelvi.androidtest

import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import kotlin.system.exitProcess

/**
 * Runs the tests in the classes that [names] lists. The launcher of JUnit 6 needs Java modules, which Android does not
 * have, so this runs the two kinds of test that the libraries use, and refuses a class with anything else from JUnit.
 */
fun main(names: Array<String>) {
    val failures =
        try {
            check(names.isNotEmpty()) { "There are no tests." }
            names.sumOf { runTests(Class.forName(it)) }
        } catch (problem: Throwable) {
            // Android stops a program that throws, and does not say why.
            problem.printStackTrace()
            1
        }
    exitProcess(if (failures == 0) 0 else 1)
}

private fun runTests(type: Class<*>): Int {
    var passed = 0
    var failed = 0
    for (method in type.declaredMethods.filter { isTest(it) }) {
        for ((name, test) in testsOf(type, method)) {
            try {
                test()
                passed++
            } catch (problem: Throwable) {
                failed++
                println("FAILED ${type.simpleName}.$name")
                println((problem as? InvocationTargetException)?.targetException ?: problem)
            }
        }
    }
    println("${type.name}: $passed passed, $failed failed")
    return if (passed == 0) failed + 1 else failed
}

private fun testsOf(
    type: Class<*>,
    method: Method,
): List<Pair<String, () -> Unit>> {
    // JUnit also makes an object for each method.
    val target = type.getDeclaredConstructor().newInstance()
    if (method.isAnnotationPresent(Test::class.java)) return listOf(method.name to { method.invoke(target) })
    return (method.invoke(target) as List<*>).map { test ->
        test as DynamicTest
        "${method.name}: ${test.displayName}" to { test.executable.execute() }
    }
}

private fun isTest(method: Method): Boolean {
    val annotations = method.annotations.map { it.annotationClass.java }.filter { it.name.startsWith("org.junit.") }
    check(annotations.all { it == Test::class.java || it == TestFactory::class.java }) {
        "This cannot run ${method.name}, which has $annotations."
    }
    return annotations.isNotEmpty()
}
