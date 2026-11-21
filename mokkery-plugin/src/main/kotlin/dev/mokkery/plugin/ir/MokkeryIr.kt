package dev.mokkery.plugin.ir

import dev.mokkery.plugin.Mokkery.dev_mokkery
import dev.mokkery.plugin.Mokkery.dev_mokkery_annotations
import dev.mokkery.plugin.Mokkery.dev_mokkery_configurer
import dev.mokkery.plugin.Mokkery.dev_mokkery_factory
import dev.mokkery.plugin.Mokkery.dev_mokkery_factory_configurer
import dev.mokkery.plugin.Mokkery.dev_mokkery_internal
import dev.mokkery.plugin.Mokkery.dev_mokkery_internal_context
import dev.mokkery.plugin.Mokkery.dev_mokkery_internal_contracts
import dev.mokkery.plugin.Mokkery.dev_mokkery_internal_factory
import dev.mokkery.plugin.Mokkery.dev_mokkery_internal_matcher
import dev.mokkery.plugin.Mokkery.dev_mokkery_internal_templating
import dev.mokkery.plugin.Mokkery.dev_mokkery_internal_utils
import dev.mokkery.plugin.Mokkery.dev_mokkery_matcher
import dev.mokkery.plugin.Mokkery.dev_mokkery_templating
import dev.mokkery.plugin.Mokkery.dev_mokkery_verify
import dev.mokkery.plugin.core.ir.IrClassById
import dev.mokkery.plugin.core.ir.IrClassReferencer
import dev.mokkery.plugin.core.ir.IrFunctionById
import dev.mokkery.plugin.core.ir.IrFunctionReferencer
import dev.mokkery.plugin.core.ir.IrPropertyById
import dev.mokkery.plugin.core.ir.IrPropertyReferencer
import dev.mokkery.plugin.ir.IrMokkeryKind.*
import dev.mokkery.plugin.nestedClassId
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

object MokkeryIr {
    object Class {
        val Matcher by dev_mokkery_annotations.refClass
        val MokkeryModuleInit by dev_mokkery_annotations.refClass
        val MokkeryConfigurer by dev_mokkery_configurer.refClass
        val MockMode by dev_mokkery.refClass
        val MokkeryScope by dev_mokkery.refClass
        val MokkeryMatcherScope by dev_mokkery_matcher.refClass
        val ArgMatcher by dev_mokkery_matcher.refClass
        val MockMany2 by dev_mokkery.refClass
        val MockMany3 by dev_mokkery.refClass
        val MockMany4 by dev_mokkery.refClass
        val MockMany5 by dev_mokkery.refClass

        val MokkerySuiteScope by dev_mokkery.refClass

        val MutableMokkeryInstanceScope by dev_mokkery_internal.refClass
        val MutableMokkeryMockScope by dev_mokkery_internal.refClass
        val MutableMokkerySpyScope by dev_mokkery_internal.refClass
        val VerifyModeInternals by dev_mokkery_verify.refClass

        val SuiteName by dev_mokkery_internal_context.refClass

        val MokkeryTemplatingScope by dev_mokkery_templating.refClass
        val RunTemplateResult by dev_mokkery_internal_templating.refClass

        val DefaultsContract by dev_mokkery_internal_contracts.refClass
        val CoreContract by dev_mokkery_internal_contracts.refClass
        val SpyCallsContract by dev_mokkery_internal_contracts.refClass
        val SuperCallsContract by dev_mokkery_internal_contracts.refClass
        val LambdaSpyCallsContract by dev_mokkery_internal_contracts.refClass
        val MissingDispatcherCall by dev_mokkery_internal.refClass
        val MockFactory by dev_mokkery_factory.refClass
        val SpyFactory by dev_mokkery_factory.refClass
        val InstanceFactoryConfigurer by dev_mokkery_factory_configurer.refClass

        fun mokkeryInstanceScope(kind: IrMokkeryKind) = when (kind) {
            Spy -> MutableMokkerySpyScope
            Mock -> MutableMokkeryMockScope
        }

        fun mockMany(value: Int): IrClassReferencer {
            return mockManyMap[value]
                ?: error("Unsupported types number! Expected value: in ${2..5}; Actual value: $value")
        }

        private val mockManyMap = mapOf(
            2 to MockMany2,
            3 to MockMany3,
            4 to MockMany4,
            5 to MockMany5,
        )
    }

    object Function {
        val internalEvery by dev_mokkery_internal.refFunction
        val internalEverySuspend by dev_mokkery_internal.refFunction
        val internalVerify by dev_mokkery_internal.refFunction
        val internalVerifySuspend by dev_mokkery_internal.refFunction
        val internalVerifyNoMoreCalls by dev_mokkery_internal.refFunction
        val tryTemplate by dev_mokkery_internal_templating.refFunction
        val requireTemplate by dev_mokkery_internal_templating.refFunction
        val checkMockMemberCallResultAccess by dev_mokkery_internal_templating.refFunction
        val checkMockFinalMemberCall by dev_mokkery_internal_templating.refFunction
        val checkMockCallInReceiver by dev_mokkery_internal_templating.refFunction
        val instanceFactoryScope by dev_mokkery_internal_factory.refFunction
        val suiteScope by dev_mokkery_internal.refFunction
        val suiteContext by dev_mokkery_internal.refFunction
        val typeArgumentAt by dev_mokkery_internal.refFunction
        val matches by dev_mokkery_matcher.refFunction { it.owner.parameters.size == 2 }
        val materialize by dev_mokkery_matcher.refFunction { fn -> fn.owner.parameters.none { it.varargElementType != null } }
        val materializeVararg = IrFunctionById(CallableId(dev_mokkery_matcher, Name.identifier("materialize"))) { fn ->
            fn.owner.parameters.any { it.varargElementType != null }
        }
        val internalMaterialize by dev_mokkery_internal_matcher.refFunction
        val eq by dev_mokkery_internal_matcher.refFunction
        val spread by dev_mokkery_internal_matcher.refFunction
        val spreadArray by dev_mokkery_internal_matcher.refFunction
        val internalSpreadArray by dev_mokkery_internal_matcher.refFunction
        val varArgs by dev_mokkery_internal_matcher.refFunction
        val defaultValue by dev_mokkery_internal_matcher.refFunction
        val mokkeryRuntimeError by dev_mokkery_internal.refFunction
        val setupMokkeryInstanceForCommon by dev_mokkery_internal.refFunction
        val setupMokkeryInstanceForDefaults by dev_mokkery_internal.refFunction
        val setupMokkeryInstanceForJsFunction by dev_mokkery_internal.refFunction
        val createModuleScope by dev_mokkery_internal.refFunction
        val interceptCall by dev_mokkery_internal.refFunction
        val interceptCallSuspend by dev_mokkery_internal.refFunction
        val getTypeArgumentClassOrNull by dev_mokkery_internal_utils.refFunction
        val createFunction by dev_mokkery_internal_context.refFunction
        val createFunctionParameter by dev_mokkery_internal_context.refFunction
        val moduleScopeLazy by dev_mokkery_internal.refFunction
        val runModuleInitializer by dev_mokkery_internal.refFunction
    }

    object Property {

        val instanceIdString by dev_mokkery_internal.refProperty
        val spiedObject by dev_mokkery.refProperty
        val jsFunctionMokkeryScope by dev_mokkery_internal.refProperty
    }

    val Origin = IrDeclarationOrigin.GeneratedByPlugin(Key)

    object Key : GeneratedDeclarationKey() {
        override fun toString(): String = "MokkeryPlugin"
    }
}

val FqName.refClass: PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, IrClassReferencer>>
    get() = PropertyDelegateProvider { _: Any?, property ->
        val resolver = IrClassById(ClassId(this, Name.identifier(property.name)))
        ReadOnlyProperty { _, _ -> resolver }
    }

fun FqName.refNestedClass(vararg segments: String): IrClassReferencer {
    return IrClassById(this.nestedClassId(*segments))
}
val FqName.refFunction: PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, IrFunctionReferencer>>
    get() = PropertyDelegateProvider { _: Any?, property ->
        val resolver = IrFunctionById(CallableId(this, Name.identifier(property.name)))
        ReadOnlyProperty { _, _ -> resolver }
    }

val FqName.refProperty: PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, IrPropertyReferencer>>
    get() = PropertyDelegateProvider { _: Any?, property ->
        val resolver = IrPropertyById(CallableId(this, Name.identifier(property.name)))
        ReadOnlyProperty { _, _ -> resolver }
    }

fun FqName.refFunction(
    predicate: (IrSimpleFunctionSymbol) -> Boolean
): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, IrFunctionReferencer>> {
    return PropertyDelegateProvider { _: Any?, property ->
        val resolver = IrFunctionById(CallableId(this, Name.identifier(property.name)), predicate)
        ReadOnlyProperty { _, _ -> resolver }
    }
}
