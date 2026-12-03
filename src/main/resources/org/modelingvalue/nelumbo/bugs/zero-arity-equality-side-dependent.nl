// Bug: equality with a 0-arity function depends on the operand side.
import nelumbo.integers

Integer ::= five

five == 5

five = 5 ? [()][]
5 = five ? [()][]
