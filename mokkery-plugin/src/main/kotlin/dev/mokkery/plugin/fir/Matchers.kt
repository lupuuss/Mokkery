package dev.mokkery.plugin.fir

import dev.mokkery.plugin.Mokkery
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertyAccessorSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isMarkedNullable

val contextFunctionIds = setOf(Mokkery.Callable.ctx, Mokkery.Callable.ext)

val FirFunctionSymbol<*>.signatureOwner: FirCallableSymbol<*>
    get() = (this as? FirPropertyAccessorSymbol)?.propertySymbol ?: this

fun FirFunctionSymbol<*>.signatureParameters(): List<Pair<FirBasedSymbol<*>, ConeKotlinType>> = buildList {
    val owner = signatureOwner
    owner.receiverParameterSymbol?.let { add(it to it.resolvedType) }
    owner.contextParameterSymbols.forEach { add(it to it.resolvedReturnType) }
    valueParameterSymbols.forEach { add(it to it.resolvedReturnType) }
}

fun FirFunctionSymbol<*>.hasMatcherScope(): Boolean = hasScope { it.isMokkeryMatcherScope() && !it.isMarkedNullable }

fun FirFunctionSymbol<*>.hasTemplatingScope(): Boolean = hasScope { it.isMokkeryTemplatingScope() }

private inline fun FirFunctionSymbol<*>.hasScope(isScope: (ConeKotlinType) -> Boolean): Boolean {
    return signatureOwner.dispatchReceiverType?.let(isScope) == true || scopeParameters().any { isScope(it.second) }
}

// a setter's value parameter carries the value of the property, so it is never a scope
private fun FirFunctionSymbol<*>.scopeParameters(): List<Pair<FirBasedSymbol<*>, ConeKotlinType>> = when {
    this is FirPropertyAccessorSymbol && isSetter -> signatureParameters().filter { it.first !in valueParameterSymbols }
    else -> signatureParameters()
}

fun FirBasedSymbol<*>.acceptsMatcher(session: FirSession): Boolean = hasAnnotation(matcherAnnotation, session)

fun FirBasedSymbol<*>.getMatcherAnnotation(session: FirSession): FirAnnotation? = getAnnotationByClassId(matcherAnnotation, session)

fun ConeKotlinType?.isMokkeryMatcherScope(): Boolean = this?.classId == mokkeryMatcherScopeClassId

fun ConeKotlinType?.isMokkeryTemplatingScope(): Boolean = this?.classId == mokkeryTemplatingScopeClassId

private val matcherAnnotation = Mokkery.ClassId.Matcher
private val mokkeryMatcherScopeClassId = Mokkery.ClassId.MokkeryMatcherScope
private val mokkeryTemplatingScopeClassId = Mokkery.ClassId.MokkeryTemplatingScope
