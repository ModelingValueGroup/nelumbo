// Unknown and cyclic functions used as native arguments stay undecided, equal to their
// explicitly bound forms. A recursive argument deeper than MAX_LOGIC_DEPTH still flattens
// to its mathematical value. Result-position calls force the reflective native boundary.
import nelumbo.integers

Integer ::= missing
Integer ::= cycle(<Integer>), down(<Integer>), g(<Integer>)
Integer i, r, x

cycle(i)=r <=> cycle(i)=r
down(i) == 0 if i=0, down(i-1) if i>0
g(i) == i+1

missing + 0 = x ? [..][..]
E[r](missing=r & r+0=x) ? [..][..]
// Exact division 1/2 has no Integer value. A fully bound comparison is therefore false;
// with an open result no falsehood is fully bound, so that side remains incomplete.
g(1) = 1/2 ? [][()]
E[r](1/2=r & r+0=0) ? [][()]
1/2 + 0 = x ? [][..]
E[r](1/2=r & r+0=x) ? [][..]
g(1) = cycle(0) ? [..][..]
E[r](cycle(0)=r & r+0=x) ? [..][..]
g(-1) = down(100) ? [()][]
