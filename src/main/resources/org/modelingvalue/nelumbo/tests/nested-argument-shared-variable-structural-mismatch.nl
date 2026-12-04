// A shared-variable fallback must compare the complete structure after substitution.
import nelumbo.logic

Nest :: Object
Boolean ::= wraps(<Nest>,<Nest>)
struct Nest ::= nest(<Nest>)
struct Nest ::= wide(<Nest>,<Nest>)
Nest ::= unit

Nest x

fact wraps(nest(unit),unit)
fact wraps(unit,wide(unit,unit))

wraps(x,nest(x)) ? [..][..]
