package com.indelvi.androidtest

import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method

/**
 * Runs the tests in the classes that [names] lists. The launcher of JUnit 6 needs Java modules, which Android does not
 * have, so this runs the two kinds of test that the libraries use, and refuses a class with anything else from JUnit.
 */
fun main(names: Array<String>) {
    val passed =
        try {
            check(names.isNotEmpty()) { "There are no tests." }
            names.sumOf { runTests(Class.forName(it)) } == 0
        } catch (problem: Throwable) {
            // Android stops a program that throws, and does not say why.
            problem.printStackTrace()
            false
        }
    // The build reads this line. An exit code would need a call to exit, which can crash Android 10 while it compiles.
    println(if (passed) "All tests passed." else "The tests failed.")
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
