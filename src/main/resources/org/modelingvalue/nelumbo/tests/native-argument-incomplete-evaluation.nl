// Unknown and cyclic functions used as native arguments stay undecided, equal to their
// explicitly bound forms. A recursive argument deeper than MAX_LOGIC_DEPTH still flattens
// to its mathematical value. Re-dispatching an unevaluated result would overflow the JVM.
import nelumbo.integers

Integer ::= missing
Integer ::= cycle(<Integer>), down(<Integer>)
Integer i, r, x

cycle(i)=r <=> cycle(i)=r
down(i) == 0 if i=0, down(i-1) if i>0

missing + 0 = x ? [..][..]
E[r](missing=r & r+0=x) ? [..][..]
// Exact division 1/2 has no Integer value. A fully bound comparison is therefore false;
// with an open result no falsehood is fully bound, so that side remains incomplete.
1/2 + 0 = 0 ? [][()]
E[r](1/2=r & r+0=0) ? [][()]
1/2 + 0 = x ? [][..]
E[r](1/2=r & r+0=x) ? [][..]
cycle(0) + 0 = x ? [..][..]
E[r](cycle(0)=r & r+0=x) ? [..][..]
down(100) + 0 = x ? [(x=0)][..]
