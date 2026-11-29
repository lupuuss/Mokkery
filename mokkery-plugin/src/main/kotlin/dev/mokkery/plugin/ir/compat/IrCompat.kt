package dev.mokkery.plugin.ir.compat

import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrAnnotation
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol

expect fun IrExpression.extractTemplatingReference(): Pair<IrExpression, IrSimpleFunction>?

expect val IrAnnotation.classSymbolCompat: IrClassSymbol
