// Regression test (fixed 2026-12-02; was bugs/then-else-shared-variable-npe.nl).
// The condition and then-branch share one source variable. Its solution is -1;
// 0 is a representative falsehood for the nonnegative else-branch.
import nelumbo.integers

Integer a

(a<0 then a else 2)=-1   ? [(a=-1)][(a=0),..]
(-1<0 then -1 else 2)=-1 ? [()][]
(0<0 then 0 else 2)=-1   ? [][()]
