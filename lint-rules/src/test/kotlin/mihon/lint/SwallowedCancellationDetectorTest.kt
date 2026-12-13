package mihon.lint

import com.android.tools.lint.checks.infrastructure.LintDetectorTest
import com.android.tools.lint.checks.infrastructure.TestFile
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Issue

class SwallowedCancellationDetectorTest : LintDetectorTest() {

    override fun getDetector(): Detector = SwallowedCancellationDetector()

    override fun getIssues(): List<Issue> = listOf(SwallowedCancellationDetector.ISSUE)

    private val suspendStub: TestFile = kotlin(
        """
        package test

        suspend fun load(): String = ""
        fun launchLater(block: suspend () -> Unit) {}
        """,
    ).indented()

    private fun check(source: String) = lint()
        .allowMissingSdk()
        .files(suspendStub, kotlin(source).indented())
        .run()

    fun testBroadCatchAroundSuspendCallIsReported() {
        check(
            """
            package test

            suspend fun caller() {
                try {
                    load()
                } catch (e: Exception) {
                    println(e)
                }
            }
            """,
        ).expectErrorCount(1)
    }

    fun testThrowableCatchIsReported() {
        check(
            """
            package test

            suspend fun caller() {
                try {
                    load()
                } catch (e: Throwable) {
                }
            }
            """,
        ).expectErrorCount(1)
    }

    fun testRethrowingCancellationIsClean() {
        check(
            """
            package test

            import kotlin.coroutines.cancellation.CancellationException

            suspend fun caller() {
                try {
                    load()
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println(e)
                }
            }
            """,
        ).expectClean()
    }

    fun testEarlierCancellationCatchIsClean() {
        check(
            """
            package test

            import kotlin.coroutines.cancellation.CancellationException

            suspend fun caller() {
                try {
                    load()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    println(e)
                }
            }
            """,
        ).expectClean()
    }

    fun testCatchWithoutSuspendCallIsClean() {
        check(
            """
            package test

            fun caller() {
                try {
                    "1".toInt()
                } catch (e: Exception) {
                    println(e)
                }
            }
            """,
        ).expectClean()
    }

    fun testSuspendCallInLambdaRunElsewhereIsClean() {
        check(
            """
            package test

            fun caller() {
                try {
                    launchLater { load() }
                } catch (e: Exception) {
                    println(e)
                }
            }
            """,
        ).expectClean()
    }

    fun testNarrowCatchIsClean() {
        check(
            """
            package test

            import java.io.IOException

            suspend fun caller() {
                try {
                    load()
                } catch (e: IOException) {
                    println(e)
                }
            }
            """,
        ).expectClean()
    }
}
