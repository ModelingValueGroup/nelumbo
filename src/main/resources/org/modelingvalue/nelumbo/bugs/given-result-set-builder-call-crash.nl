// Bug: a function call as the given result of a set builder crashes in the reverse operand order.
import nelumbo.collections

Set<Integer> ::= k(<Integer>)
Integer i, x
k(i) == {i}

k(1) = {[x](x in {1})} ? [()][]
{[x](x in {1})} = k(1) ? [()][]
