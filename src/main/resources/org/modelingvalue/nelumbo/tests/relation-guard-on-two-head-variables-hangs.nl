// Regression test (fixed 2026-12-03; was bugs/relation-guard-on-two-head-variables-hangs.nl)
// A recursive relation whose guards compare two head variables must propagate the literal
// bridge bindings before entering the recursive call. Constant bounds, function rules,
// binding-producing guards and an open recursive result are independent controls.
import nelumbo.integers
import nelumbo.collections

Boolean ::= ok(<Integer>, <Integer>), constantOk(<Integer>, <Integer>),
            boundGuard(<Integer>, <Integer>), openOk(<Integer>, <Integer>)
Integer ::= okFunction(<Integer>, <Integer>)
Set<Integer> ::= openValues(<Integer>)
Integer n, d
Set<Integer> s

ok(n, d) <=> true if d>=n, ok(n, d+1) if d<n
constantOk(n, d) <=> true if d>=3, constantOk(n, d+1) if d<3
okFunction(n, d) == 1 if d>=n, okFunction(n, d+1) if d<n
boundGuard(n, d) <=> true if n=d
openOk(n, d) <=> d=0 if n=0, openOk(n-1, d) if n>0
fact openValues(0)={1,..}

ok(3, 3) ? [()][]
ok(3, 2) ? [()][]
ok(3, 1) ? [()][]
ok(3, 0) ? [()][]
constantOk(3, 3) ? [()][]
constantOk(3, 0) ? [()][]
okFunction(3, 3) ? [(1)][..]
okFunction(3, 0) ? [(1)][..]
boundGuard(3, d) ? [(d=3)][..]
openOk(3, d) ? [(d=0)][..]

// Only closed literals and native calls are prepassed; user-defined functions and open values
// stay in normal inference, and universal variables are not witnesses. Membership of 1 remains
// true through both open-set paths because its presence is explicit.
E[s](s={1,..} & 1 in s) ? [()][]
E[s](openValues(0)=s & 1 in s) ? [()][]
A[n](n=3) ? [..][..]
E[n](n=3) ? [()][]
