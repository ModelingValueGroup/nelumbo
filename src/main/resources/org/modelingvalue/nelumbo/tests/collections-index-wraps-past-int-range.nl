// expect-error-per-query
// Regression: an index outside the int range must not wrap to its low 32 bits.
// Every query reports an index error and has no result, in every native route.
import nelumbo.collections

Integer i
List<Integer> l2

at 4294967296 in [1,2,3] = i           ?
at 4294967297 in [1,2,3] = i           ?
at -4294967295 in [1,2,3] = i          ?
at 18446744073709551617 in [1,2,3] = i ?
at 4294967296 in [1,2,3] = 1           ?
1 first index [1,2] = 4294967296       ?
i first index [1,2] = 4294967296       ?
1 last index [1,2] = -4294967295       ?
i last index [1,2] = -4294967295       ?
set 5 at 4294967296 in [1,2,3] = l2    ?
