package dev.mokkery.plugin.ir.compat

import org.jetbrains.kotlin.ir.expressions.IrAnnotation
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol

actual val IrAnnotation.classSymbolCompat: IrClassSymbol
    get() = classSymbol
