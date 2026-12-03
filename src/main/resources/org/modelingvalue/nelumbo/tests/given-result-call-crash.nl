// Regression test (fixed 2026-12-02; was bugs/given-result-call-crash.nl).
// Function calls used as arguments to reflective native predicates are evaluated
// first, including given results, nested calls and guards. Direct and explicitly
// bound forms agree. Equality and set builders that override inference are separate.
import org.modelingvalue.nelumbo.sudoku.csp4x4

List<List<Integer>> ::= solution(<Integer>)
Integer             ::= g(<Integer>), h(<Integer>)
Boolean             ::= sameSize(<List<Integer>>,<List<Integer>>)

Integer       i, n, r
List<Integer> l, m

solution(i)  == [[1,2,4,3],[3,4,1,2],[4,3,2,1],[2,1,3,4]]
g(i)         == i+1
h(i)         == i*2
sameSize(l,m) <=> true if |l|=|m|

g(1) = h(1)       ? [()][]
g(1) = h(2)       ? [][()]
E[n](g(1)=n & h(1)=n) ? [()][]
g(h(1))           ? [(3)][..]
E[n](h(1)=n & g(n)=3) ? [()][]
|[1,2]| = |[3,4]| ? [()][]
sameSize([1,2],[3,4]) ? [()][]
E[n](|[1,2]|=n & |[3,4]|=n) ? [()][]
// The generated relational native rule lets the surrounding equality bind the call result,
// after which g(i)=0 solves for i. Direct and explicitly bound open forms must both backtrack.
g(i) + 0 = 0 ? [(i=-1)][..]
E[r](g(i)=r & r+0=0) ? [(i=-1)][..]
sudoku([[1,0,0,0],[0,0,1,0],[0,3,0,0],[0,0,0,4]]) = solution(0) ? [()][]
