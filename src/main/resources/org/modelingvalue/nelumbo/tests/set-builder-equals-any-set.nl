// Regression test (fixed 2026-12-02; was bugs/set-builder-equals-any-set.nl).
// Expected truth values follow directly from the finite set extensions. Open sets
// stay unknown while their unlisted elements can make the extensions equal.
import nelumbo.collections

Integer      i
Set<Integer> s

// Closed builders and closed givens, in both operand orders.
{[i](i in {1,2,3})}={1,2,3} ? [()][]
{[i](i in {1,2,3})}={1,2}   ? [][()]
{[i](i in {1,2,3})}={4}     ? [][()]
{1,2,3}={[i](i in {1,2,3})} ? [()][]
{1,2}={[i](i in {1,2,3})}   ? [][()]
{4}={[i](i in {1,2,3})}     ? [][()]

{[i](i in {})}={}  ? [()][]
{}={[i](i in {})}  ? [()][]
{[i](i in {})}={1} ? [][()]

{[i](i in {-10,10})}={-10,10} ? [()][]
{[i](i in {-10,10})}={10}     ? [][()]
{[i](i in {-10,10})}={0}      ? [][()]
{10}={[i](i in {-10,10})}     ? [][()]
{[i](|-10|=i)}={10}           ? [()][]
{10}={[i](|-10|=i)}           ? [()][]
{[i](|-10|=i)}={-10,10}       ? [][()]
{[i](|-10|=i)}={0}            ? [][()]
{[i](|i|=10 & i in {-10,10})}={-10,10} ? [()][]
{[i](|i|=10 & i in {-10,10})}={10}     ? [][()]
{[i](|i|=10 & i in {-10,10})}={0}      ? [][()]

// An open given can still have the computed extension, unless it lists an
// element outside that extension. The last two use a proven non-member and a
// proven member of the computed set, respectively.
{[i](i in {1,2,3})}={1,2,..} ? [..][..]
{[i](i in {1,2,3})}={4,..}   ? [][()]
{1,2,..}={[i](i in {1,2,3})} ? [..][..]
{4,..}={[i](i in {1,2,3})}   ? [][()]
{[i](i in {1,2,3} & i>1)}={1,..} ? [][()]
{[i](i in {1,2,3} & i>1)}={2,..} ? [..][..]

// An open computed extension leaves equality undecided where its unlisted
// elements can decide it; a closed given without a listed element is false.
{[i](i in {1,2,..})}={1,2} ? [..][..]
{[i](i in {1,2,..})}={3}   ? [][()]
{1,2}={[i](i in {1,2,..})} ? [..][..]
{3}={[i](i in {1,2,..})}   ? [][()]
{[i](i in {1,2,..})}={1,2,..} ? [..][..]
{1,2,..}={[i](i in {1,2,..})} ? [..][..]
{[i](i in {1,2,..})}={3,..}   ? [..][..]
{[i](i in {1,2,3,..} & i>1)}={1,..} ? [][()]
{1,..}={[i](i in {1,2,3,..} & i>1)} ? [][()]
{[i](i in {1,2,3,..} & i>1)}={2,..} ? [..][..]

// Variable results still bind the computed value, including its open flag and
// the independently proven non-member constraints.
{[i](i in {1,2,3})}=s ? [(s={1,2,3})][..]
{[i](i in {1,2,..})}=s ? [(s={1,2,..})][..]
{[i](i in {1,2,3} & i>1)}=s ? [(s={2,3})][(s={1,..}),..]
