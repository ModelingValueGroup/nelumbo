// Regression test (fixed 2026-12-02; was bugs/set-builder-abs-equality-undecided.nl).
// The independent extension of |i|=10 is {-10,10}, with 0 a proven non-member.
// Since |a| is defined as (a<0 then -a else a), this also exercises matching with a shared variable.
import nelumbo.collections

Integer      i
Set<Integer> s

{[i](|i|=10)}=s        ? [(s={-10,10})][(s={0,..}),..]
{[i](|i|=10)}={-10,10} ? [()][]
{[i](|i|=10)}={10}     ? [][()]
{[i](|i|=10)}={0}      ? [][()]
