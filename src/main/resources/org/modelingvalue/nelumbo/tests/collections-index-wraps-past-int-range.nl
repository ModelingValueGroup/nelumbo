// expect-error-per-query
// Regression test (was bugs/collections-index-wraps-past-int-range.nl): an index outside
// the int range must not wrap to its low 32 bits. Where the element at the index is read
// or replaced, it is an error without a result, like any index outside the list. With a
// given element it is false: tests/collections-index-past-int-range-given-element.nl.
import nelumbo.collections

Integer i
List<Integer> l2

at 4294967296 in [1,2,3] = i           ?
at 4294967297 in [1,2,3] = i           ?
at -4294967295 in [1,2,3] = i          ?
at 18446744073709551617 in [1,2,3] = i ?
at 4294967296 in [1,2,3] = 1           ?
i first index [1,2] = 4294967296       ?
i last index [1,2] = -4294967295       ?
set 5 at 4294967296 in [1,2,3] = l2    ?
