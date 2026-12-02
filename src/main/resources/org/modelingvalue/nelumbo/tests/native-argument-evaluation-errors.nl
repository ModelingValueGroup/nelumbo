// Errors while evaluating a native argument remain model errors: multiple function
// values violate uniqueness and division by zero is reported. Neither invents a binding.
import nelumbo.integers

Integer ::= multi, boom
Integer x

multi == 1
multi == 2
boom == 1/0

multi + 0 = x ?
boom + 0 = x ?
1 + 0 = x ? [(x=1)][..]
