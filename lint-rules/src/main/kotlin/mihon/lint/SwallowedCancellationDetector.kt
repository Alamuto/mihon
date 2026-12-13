package mihon.lint

import com.android.tools.lint.client.api.JavaEvaluator
import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UCatchClause
import org.jetbrains.uast.UElement
import org.jetbrains.uast.ULambdaExpression
import org.jetbrains.uast.UTryExpression
import org.jetbrains.uast.getParentOfType
import org.jetbrains.uast.visitor.AbstractUastVisitor

/**
 * Finds broad catch clauses around suspend calls that also catch the [CancellationException] of a cancelled
 * coroutine and don't rethrow it, so the cancelled work carries on or gets reported as an error.
 */
class SwallowedCancellationDetector : Detector(), SourceCodeScanner {

    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(UCatchClause::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitCatchClause(node: UCatchClause) {
            val caughtTypes = node.types.map { it.canonicalText }
            if (caughtTypes.none { it in CANCELLATION_SUPERTYPES }) return

            val tryExpression = node.uastParent as? UTryExpression ?: return
            val earlierClauses = tryExpression.catchClauses.takeWhile { it != node }
            val cancellationCaughtEarlier = earlierClauses.any { clause ->
                clause.types.any { it.canonicalText == CANCELLATION_EXCEPTION }
            }
            if (cancellationCaughtEarlier) return
            if (node.rethrowsCancellation()) return
            if (!tryExpression.tryClause.callsSuspendFunction(context.evaluator)) return

            context.report(
                ISSUE,
                node,
                context.getLocation(node.parameters.firstOrNull() ?: node),
                "This also catches the cancellation of the coroutine; rethrow it first with " +
                    "`if (e is CancellationException) throw e`",
            )
        }
    }

    private fun UCatchClause.rethrowsCancellation(): Boolean {
        val bodyText = body.sourcePsi?.text ?: return false
        val parameterName = parameters.firstOrNull()?.name
        val rethrowsParameter = parameterName != null &&
            Regex("""\bthrow\s+${Regex.escape(parameterName)}\b""").containsMatchIn(bodyText)
        return rethrowsParameter ||
            "CancellationException" in bodyText ||
            "ensureActive" in bodyText
    }

    private fun UElement.callsSuspendFunction(evaluator: JavaEvaluator): Boolean {
        var found = false
        accept(
            object : AbstractUastVisitor() {
                override fun visitCallExpression(node: UCallExpression): Boolean {
                    val method = node.resolve()
                    if (method != null && evaluator.isSuspend(method)) found = true
                    return found
                }

                // A lambda passed to a function that neither inlines nor suspends runs elsewhere, so this catch
                // doesn't see its exceptions
                override fun visitLambdaExpression(node: ULambdaExpression): Boolean {
                    val receivingMethod = node.getParentOfType(UCallExpression::class.java)?.resolve()
                        ?: return false
                    val runsHere = evaluator.isInline(receivingMethod) || evaluator.isSuspend(receivingMethod)
                    return !runsHere
                }
            },
        )
        return found
    }

    companion object {
        private const val CANCELLATION_EXCEPTION = "java.util.concurrent.CancellationException"

        private val CANCELLATION_SUPERTYPES = setOf(
            "java.lang.Throwable",
            "java.lang.Exception",
            "java.lang.RuntimeException",
            "java.lang.IllegalStateException",
        )

        val ISSUE = Issue.create(
            id = "SwallowedCancellation",
            briefDescription = "Catch clause swallows coroutine cancellation",
            explanation = """
                Catching `Exception` or `Throwable` around a suspend call also catches the \
                `CancellationException` thrown when the coroutine is cancelled. Unless it is rethrown, \
                the cancelled work carries on or is reported as an error.
            """,
            category = Category.CORRECTNESS,
            priority = 6,
            severity = Severity.ERROR,
            implementation = Implementation(SwallowedCancellationDetector::class.java, Scope.JAVA_FILE_SCOPE),
        )
    }
}
