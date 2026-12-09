// Regression test (fixed 2026-12-09; was bugs/datetime-bare-binding-value.nl).
// A date-time value with a time can be written bare in an expected result, as the result
// prints it (the bug: `[(2024-01-15T11:30)]` did not parse, "Unexpected token 'T11'"; only
// the named form `= a ? [(a=2024-01-15T11:30)]` worked).
import nelumbo.datetime

DateTime a

2024-01-15T10:00 + PT1H30M              ? [(2024-01-15T11:30)][..]
2024-01-15T10:00 + PT1H30M = a          ? [(a=2024-01-15T11:30)][..]
2024-01-15T10:00:00.30 + PT1H30M        ? [(2024-01-15T11:30:00.300)][..]
2024-01-15T10:00 - PT1H                 ? [(2024-01-15T09:00)][..]

// the date-time stays one value next to the operators around it
2024-01-16T00:00 - 2024-01-15T00:00     ? [(PT24H)][..]
2024-01-15T10:00 > 2024-01-15T09:00 + PT30M ? [()][]
