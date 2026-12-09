// Regression test (fixed 2026-12-09; was bugs/datetime-year-360.nl).
// Period comparison counts a year as 365 days (the bug: as 12 months of 30 days, 360, so
// P1Y > P364D was false). Every 12 months count as a year, the months left as 30 days each.
import nelumbo.datetime

P1Y > P364D    ? [()][]
P1Y > P365D    ? [][()]
P366D > P1Y    ? [()][]

// 12 months are a year, however it is written
P12M > P364D   ? [()][]
P1Y > P12M     ? [][()]
P12M > P1Y     ? [][()]
P14M > P1Y1M   ? [()][]
P1Y2M > P14M   ? [][()]
P2Y > P729D    ? [()][]

// a month is still 30 days
P1M > P29D     ? [()][]
P31D > P1M     ? [()][]
P11M > P329D   ? [()][]
P331D > P11M   ? [()][]
