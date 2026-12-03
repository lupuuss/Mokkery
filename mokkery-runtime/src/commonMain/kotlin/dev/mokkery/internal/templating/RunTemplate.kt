@file:Suppress("unused")

package dev.mokkery.internal.templating

import dev.mokkery.MokkeryInstanceScope
import dev.mokkery.context.Function
import dev.mokkery.internal.FunctionCannotBeMockedException
import dev.mokkery.internal.MockCallExpectedException
import dev.mokkery.internal.MockCallInReceiverException
import dev.mokkery.internal.MockFinalMemberCallException
import dev.mokkery.internal.MockMemberCallResultAccessException
import dev.mokkery.internal.context.functions
import dev.mokkery.internal.isMock
import dev.mokkery.internal.rendering.descriptor.FunctionRenderDescriptor
import dev.mokkery.internal.rendering.functionRenderer
import dev.mokkery.internal.rendering.withRenderingScope
import dev.mokkery.internal.requireInstanceScope
import dev.mokkery.internal.shortInstanceIdString
import dev.mokkery.matcher.ArgMatcher
import dev.mokkery.templating.MokkeryTemplatingScope
import kotlin.reflect.KClass

@PublishedApi
internal sealed interface RunTemplateResult<out T> {

    val value: T

    data class Original<T>(override val value: T) : RunTemplateResult<T>

    data class Empty(val obj: Any, val rawFunctionName: String) : RunTemplateResult<Nothing> {
        override val value: Nothing
            get() {
                val scope = obj.requireInstanceScope()
                throw MockMemberCallResultAccessException(
                    receiver = scope.shortInstanceIdString,
                    functionName = rawFunctionName.renderRawFunctionName(scope),
                )
            }
    }
}

@PublishedApi
internal fun <T : Any> MokkeryTemplatingScope.checkMockMemberCallResultAccess(obj: T, rawFunctionName: String): T {
    if (!isClosed && obj.isMock) {
        val scope = obj.requireInstanceScope()
        throw MockMemberCallResultAccessException(
            receiver = scope.shortInstanceIdString,
            functionName = rawFunctionName.renderRawFunctionName(scope),
        )
    }
    return obj
}

@PublishedApi
internal fun <T : Any> MokkeryTemplatingScope.checkMockCallInReceiver(obj: T, rawFunctionName: String): T {
    if (!isClosed && obj.isMock) {
        val scope = obj.requireInstanceScope()
        throw MockCallInReceiverException(
            receiver = scope.shortInstanceIdString,
            functionName = rawFunctionName.renderRawFunctionName(scope),
        )
    }
    return obj
}

@PublishedApi
internal fun <T : Any> MokkeryTemplatingScope.checkMockFinalMemberCall(obj: T, functionName: String): T {
    if (!isClosed && obj.isMock) {
        val scope = obj.requireInstanceScope()
        throw MockFinalMemberCallException(
            receiver = scope.shortInstanceIdString,
            functionName = functionName.renderRawFunctionName(scope),
        )
    }
    return obj
}

@PublishedApi
internal inline fun <R> MokkeryTemplatingScope.tryTemplate(
    mock: Any,
    functionId: Long,
    functionName: String,
    matchers: () -> List<ArgMatcher<Any?>>,
    original: () -> R,
): RunTemplateResult<R> = when {
    isTemplateCall(mock) -> registerTemplate(mock, functionId, functionName, matchers())
    else -> RunTemplateResult.Original(original())
}

@PublishedApi
internal inline fun MokkeryTemplatingScope.requireTemplate(
    mock: Any,
    mockedType: KClass<*>,
    functionId: Long,
    functionName: String,
    matchers: () -> List<ArgMatcher<Any?>>,
): RunTemplateResult<Nothing> = registerTemplate(
    mock = requireMock(mock, mockedType, functionName),
    functionId = functionId,
    functionName = functionName,
    matchers = matchers()
)

@PublishedApi
internal fun MokkeryTemplatingScope.isTemplateCall(mock: Any): Boolean = !isClosed && mock.isMock

@PublishedApi
internal fun requireMock(mock: Any, mockedType: KClass<*>, functionName: String): Any = when {
    mock.isMock -> mock
    else -> mockCallExpectedError(mock, mockedType, functionName)
}

@PublishedApi
internal fun MokkeryTemplatingScope.registerTemplate(
    mock: Any,
    functionId: Long,
    functionName: String,
    matchers: List<ArgMatcher<Any?>>,
): RunTemplateResult<Nothing> {
    val scope = mock.requireInstanceScope()
    val functions = scope.functions
    val id = functions.normalizeId(Function.Id(functionId))
    functions
        .getOrNull(id)
        ?: throw FunctionCannotBeMockedException(functionName = functionName.renderRawFunctionName(scope))
    templatingRegistry.register(scope, id, matchers)
    return RunTemplateResult.Empty(mock, functionName)
}

private fun mockCallExpectedError(
    mock: Any,
    mockedType: KClass<*>,
    functionName: String,
): Nothing = throw MockCallExpectedException(
    mock = mock,
    mockedType = mockedType,
    call = functionName
)

private fun String.renderRawFunctionName(scope: MokkeryInstanceScope): String {
    val descriptor = FunctionRenderDescriptor.parse(this)
    return scope.withRenderingScope { functionRenderer.render(descriptor) }
}
