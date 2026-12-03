// Regression test (fixed 2026-12-02; was bugs/rational-zero-factor.nl).
// A zero factor does not determine the other factor. Invalid raw fractions never denote a rational.
// RegressionTest.rationalZeroFactor checks the two per-query errors and all other query outcomes.
import nelumbo.rationals

Rational a
Integer  x, y

0.0 * a = 0.0 ? [..][..]
a * 0.0 = 0.0 ? [..][..]
0.0 * a = 1.0 ? [][..]
a * 0.0 = 1.0 ? [][..]

0.0 * 2.0 = a ? [(a=0.0)][..]
2.0 * 0.0 = a ? [(a=0.0)][..]
0.0 * 2.0 = 0.0 ? [()][]
0.0 * 2.0 = 1.0 ? [][()]

r(1/0) = 0.0 ? [][()]
r(0/0) = 0.0 ? [][()]
0.0 = r(0/0) ? [][()]
r(x/0) = 0.0 ? [][..]
r(0/y) = 1.0 ? [][..]
r(0/y) = 0.0 ? [..][..]

r(1/0) = a ?
1.0 * a = 2.0 ? [(a=2.0)][..]
r(0/0) = a ?
2.0 * a = 1.0 ? [(a=0.5)][..]
