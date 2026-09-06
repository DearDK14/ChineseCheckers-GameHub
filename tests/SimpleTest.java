package tests;

import java.util.ArrayList;
import java.util.List;

/**
 * A tiny, dependency-free test harness. There's no build tool in
 * this project (plain javac), and Maven/Gradle central repos aren't
 * reachable from the environment this was built in, so this stands
 * in for JUnit: each test class exposes public void methods that
 * take no arguments and throw on failure; AllTests discovers and
 * runs them via reflection.
 */
public final class SimpleTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> failures = new ArrayList<>();

    private SimpleTest() {}

    public static void assertTrue(String message, boolean condition) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertFalse(String message, boolean condition) {
        assertTrue(message, !condition);
    }

    public static void assertEquals(String message, Object expected, Object actual) {
        boolean equal = (expected == null && actual == null)
                || (expected != null && expected.equals(actual));
        if (!equal) {
            throw new AssertionError(message + " -- expected <" + expected + "> but was <" + actual + ">");
        }
    }

    public static void assertNull(String message, Object value) {
        assertTrue(message, value == null);
    }

    public static void assertNotNull(String message, Object value) {
        assertTrue(message, value != null);
    }

    /** Runs every public no-arg method on the given test class instance, reporting results. */
    public static void run(Class<?> testClass) {

        Object instance;

        try {
            instance = testClass.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            System.out.println("Could not instantiate " + testClass.getSimpleName() + ": " + e);
            return;
        }

        for (java.lang.reflect.Method method : testClass.getDeclaredMethods()) {

            if (method.getParameterCount() != 0 || !method.getName().startsWith("test")) {
                continue;
            }

            String name = testClass.getSimpleName() + "." + method.getName();

            try {
                method.setAccessible(true);
                method.invoke(instance);
                passed++;
                System.out.println("  PASS  " + name);
            } catch (Exception e) {
                failed++;
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                failures.add(name + ": " + cause.getMessage());
                System.out.println("  FAIL  " + name + " -- " + cause.getMessage());
            }
        }
    }

    public static void printSummary() {

        System.out.println();
        System.out.println("=================================");
        System.out.println("Results: " + passed + " passed, " + failed + " failed");
        System.out.println("=================================");

        if (!failures.isEmpty()) {
            System.out.println("Failures:");
            for (String f : failures) {
                System.out.println("  - " + f);
            }
        }
    }

    public static boolean anyFailures() {
        return failed > 0;
    }
}
