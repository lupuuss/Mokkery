package dev.mokkery.plugin.ir.compat

import org.jetbrains.kotlin.ir.expressions.IrAnnotation
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.util.parentAsClass

actual val IrAnnotation.classSymbolCompat: IrClassSymbol
    get() = symbol.owner.parentAsClass.symbol
