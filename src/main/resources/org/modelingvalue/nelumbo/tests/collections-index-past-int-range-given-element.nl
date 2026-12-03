// Regression test: an index outside the int range, compared with the index of a given
// element, is false like any index outside the list. It was true when its low 32 bits
// happened to be the element's index (4294967296 wraps to 0, 4294967297 and -4294967295 to 1).
import nelumbo.collections

1 first index [1,2] = 4294967296           ? [][()]
2 first index [1,2] = 4294967297           ? [][()]
2 first index [1,2] = -4294967295          ? [][()]
2 first index [1,2] = 18446744073709551617 ? [][()]
1 last index [1,2] = 4294967296            ? [][()]
2 last index [1,2] = 4294967297            ? [][()]
2 last index [1,2] = -4294967295           ? [][()]
2 last index [1,2] = 18446744073709551617  ? [][()]
1 index [1,2] = 4294967296                 ? [][()]

1 first index [1,2] = 5                    ? [][()]
1 first index [1,2] = -1                   ? [][()]
2 last index [1,2] = 2                     ? [][()]

1 first index [1,2] = 0                    ? [()][]
2 last index [1,2] = 1                     ? [()][]
