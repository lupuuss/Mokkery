// LANGUAGE: +ContextParameters

import dev.mokkery.verify
import dev.mokkery.templating.MokkeryTemplatingScope

<!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>fun MokkeryTemplatingScope.fooFun() = Unit<!>

<!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>fun barFun(param: MokkeryTemplatingScope) = Unit<!>

<!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>context(ctx: MokkeryTemplatingScope)
fun buzzFun() = Unit<!>

val foo: MokkeryTemplatingScope.() -> Unit = <!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>{ }<!>

val bar: (MokkeryTemplatingScope) -> Unit = <!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>{ }<!>

val buzz: context(MokkeryTemplatingScope) () -> Unit = <!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>{ }<!>


val MokkeryTemplatingScope.fooProperty: Int
    <!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>get() = 1<!>

context(ctx: MokkeryTemplatingScope)
val buzzProperty: Int
    <!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>get() = 1<!>

var MokkeryTemplatingScope.mutableProperty: Int
    <!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>get() = 1<!>
    <!TEMPLATING_CANNOT_BE_EXTRACTED_TO_FUNCTIONS!>set(value) {}<!>

var templatingScopeVariable: MokkeryTemplatingScope? = null
