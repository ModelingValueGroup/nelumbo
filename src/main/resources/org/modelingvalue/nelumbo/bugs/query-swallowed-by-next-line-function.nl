// Bug: a line that starts with `first in` or `last in`, after a query without an expected
// result, gives "Unexpected token 'in', expected 'index'", and that query gets no result: it is
// read as the left operand of `<E> first index <List<E>>`. After a query with an expected
// result, a fact or a rule the line parses.
import nelumbo.collections

6 in {6} ?
first in [5,6] ? [(5)][..]
