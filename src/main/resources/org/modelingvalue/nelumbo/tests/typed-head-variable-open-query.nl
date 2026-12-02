// Regression test (fixed 2026-12-02; was bugs/typed-head-variable-open-query.nl).
// A rule head variable restricts the query variable in either subtype direction.
// Concrete values outside that restriction do not match, whatever the query order.
import nelumbo.logic

Person  :: Object
Male    :: Person
Female  :: Person
Male    ::= Jan, Piet
Female  ::= Marie
Person  ::= mother(<Boolean>), father(<Boolean>)
Boolean ::= <Person> is a sibling of <Person> #30,
            <Person> is a sister of <Person>  #30
Person  x, Who
Female  f

fact Jan is a sibling of Piet, Marie is a sibling of Piet

f is a sister of x <=> f is a sibling of x
mother(true)     == Marie
father(true)     == Jan

Who is a sister of Piet   ? [(Who=Marie),..][..]
Jan is a sister of Piet   ? [..][..]
Marie is a sister of Piet ? [()][]
// Function calls remain open until evaluation; a compatible result may match.
mother(true) is a sister of Piet ? [()][]
father(true) is a sister of Piet ? [..][..]
