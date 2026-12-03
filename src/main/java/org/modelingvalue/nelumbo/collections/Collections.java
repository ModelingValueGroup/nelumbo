//~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
// (C) Copyright 2018-2026 Modeling Value Group B.V. (http://modelingvalue.org)                                        ~
//                                                                                                                     ~
// Licensed under the GNU Lesser General Public License v3.0 (the 'License'). You may not use this file except in      ~
// compliance with the License. You may obtain a copy of the License at: https://choosealicense.com/licenses/lgpl-3.0  ~
// Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on ~
// an 'AS IS' BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the  ~
// specific language governing permissions and limitations under the License.                                          ~
//                                                                                                                     ~
// Maintainers:                                                                                                        ~
//     Wim Bast, Tom Brus, Victor Lap                                                                                  ~
//~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

package org.modelingvalue.nelumbo.collections;

import java.io.Serial;
import java.math.BigInteger;

import org.modelingvalue.collections.Collection;
import org.modelingvalue.collections.List;
import org.modelingvalue.collections.Set;
import org.modelingvalue.nelumbo.NelumboConstructor;
import org.modelingvalue.nelumbo.NelumboMethod;
import org.modelingvalue.nelumbo.Node;
import org.modelingvalue.nelumbo.NodeInfo;
import org.modelingvalue.nelumbo.integers.NInteger;
import org.modelingvalue.nelumbo.lang.Type;
import org.modelingvalue.nelumbo.logic.InferResult;
import org.modelingvalue.nelumbo.logic.Lambda;
import org.modelingvalue.nelumbo.logic.Predicate;

public class Collections extends Predicate {
    @Serial
    private static final long serialVersionUID = -2609193511212262794L;

    @NelumboConstructor
    public Collections(NodeInfo nodeInfo, Object... args) {
        super(nodeInfo, args);
    }

    @NelumboMethod
    protected InferResult size(NCollection collection, NInteger size) {
        if (collection == null || !collection.complete()) {
            return unknown();
        }
        BigInteger found = BigInteger.valueOf(collection.size());
        if (size == null) {
            return set(1, NInteger.of(found)).factCI();
        }
        return size.value().equals(found) ? factCC() : falsehoodCC();
    }

    // intValue() would silently wrap large indexes onto unrelated elements.
    // Keep the exception message-free: native diagnostics then name the class and call.
    private static int checkedIndex(NInteger index, List<?> list) {
        BigInteger value = index.value();
        int result;
        try {
            result = value.intValueExact();
        } catch (ArithmeticException e) {
            throw new IndexOutOfBoundsException();
        }
        if (result < 0 || result >= list.size()) {
            throw new IndexOutOfBoundsException();
        }
        return result;
    }

    @NelumboMethod
    protected InferResult index(NList list, Node element, NInteger index) {
        if (list == null || !list.complete()) {
            return unknown();
        }
        if (element == null && index == null) {
            return unknown();
        }
        List<?> coll = list.collection();
        if (index != null) {
            Object e = coll.get(checkedIndex(index, coll));
            if (element != null) {
                return element.equals(e) ? factCC() : falsehoodCC();
            }
            return e != null ? set(1, e).factCI() : falsehoodCI();
        }
        Set<NInteger> indexes = Set.of();
        for (int i : coll.indexesOf(element)) {
            indexes = indexes.add(NInteger.of(BigInteger.valueOf(i)));
        }
        Set<Predicate> facts = Set.of();
        for (NInteger i : indexes) {
            facts = facts.add(set(2, i));
        }
        return InferResult.factsCI(this, facts);
    }

    @NelumboMethod
    protected InferResult firstIndex(NList list, Node element, NInteger index) {
        if (list == null || !list.complete()) {
            return unknown();
        }
        if (element == null && index == null) {
            return unknown();
        }
        List<?> coll = list.collection();
        if (element != null) {
            int i = coll.firstIndexOf(element);
            if (index != null) {
                int in = checkedIndex(index, coll);
                return i >= 0 && i == in ? factCC() : falsehoodCC();
            }
            return i >= 0 ? set(2, NInteger.of(BigInteger.valueOf(i))).factCI() : falsehoodCI();
        }
        int in = checkedIndex(index, coll);
        Object e = coll.get(in);
        int i = coll.firstIndexOf(e);
        return i == in ? set(1, e).factCI() : falsehoodCI();
    }

    @NelumboMethod
    protected InferResult lastIndex(NList list, Node element, NInteger index) {
        if (list == null || !list.complete()) {
            return unknown();
        }
        if (element == null && index == null) {
            return unknown();
        }
        List<?> coll = list.collection();
        if (element != null) {
            int i = coll.lastIndexOf(element);
            if (index != null) {
                int in = checkedIndex(index, coll);
                return i >= 0 && i == in ? factCC() : falsehoodCC();
            }
            return i >= 0 ? set(2, NInteger.of(BigInteger.valueOf(i))).factCI() : falsehoodCI();
        }
        int in = checkedIndex(index, coll);
        Object e = coll.get(in);
        int i = coll.lastIndexOf(e);
        return i == in ? set(1, e).factCI() : falsehoodCI();
    }

    @NelumboMethod
    protected InferResult first(NList list, Node element) {
        if (list == null || !list.complete()) {
            return unknown();
        }
        List<?> coll = list.collection();
        Object e = coll.first();
        if (element != null) {
            return element.equals(e) ? factCC() : falsehoodCC();
        }
        return e != null ? set(1, e).factCI() : falsehoodCI();
    }

    @NelumboMethod
    protected InferResult last(NList list, Node element) {
        if (list == null || !list.complete()) {
            return unknown();
        }
        List<?> coll = list.collection();
        Object e = coll.last();
        if (element != null) {
            return element.equals(e) ? factCC() : falsehoodCC();
        }
        return e != null ? set(1, e).factCI() : falsehoodCI();
    }

    @NelumboMethod
    protected InferResult elementOf(NSet set, Node element) {
        if (set == null) {
            return unknown();
        }
        Set<?> coll = set.collection();
        if (element != null) {
            return coll.contains(element) ? factCC() : set.complete() ? falsehoodCC() : unknown();
        }
        Set<Predicate> facts = Set.of();
        for (Object e : coll) {
            facts = facts.add(set(1, e));
        }
        return set.complete() ? InferResult.factsCI(this, facts) : InferResult.factsII(this, facts);
    }

    @NelumboMethod
    protected InferResult subset(NSet a, NSet b) {
        if (a == null || b == null) {
            return unknown();
        }
        if (b.collection().containsAll(a.collection())) {
            return a.complete() ? factCC() : unknown();
        }
        return b.complete() ? falsehoodCC() : unknown();
    }

    // a is a subset of b and not equal to it. With the known elements of a all in b: an element only b has decides it
    // for a complete a; with as many known elements, a complete b has no room for another one (a is b, or more).
    @NelumboMethod
    protected InferResult properSubset(NSet a, NSet b) {
        if (a == null || b == null) {
            return unknown();
        }
        if (b.collection().containsAll(a.collection())) {
            boolean more = b.size() > a.size();
            if (a.complete()) {
                return more ? factCC() : b.complete() ? falsehoodCC() : unknown();
            }
            return !more && b.complete() ? falsehoodCC() : unknown();
        }
        return b.complete() ? falsehoodCC() : unknown();
    }

    @NelumboMethod
    protected InferResult intersection(NSet a, NSet b, NSet i) {
        if (a == null || b == null) {
            return unknown();
        }
        Set<Object> set = a.collection().retainAll(b.collection());
        // an element of a closed operand that an open one does not list may still be in it
        boolean complete = a.complete() ? b.complete() || b.collection().containsAll(a.collection())
                : b.complete() && a.collection().containsAll(b.collection());
        if (i != null) {
            return given(i, set, complete, a.complete() ? a.collection() : b.complete() ? b.collection() : null);
        }
        Type type = elementType(common(a, b), set);
        return set(2, new NSet(type, set, complete)).factCI();
    }

    @NelumboMethod
    protected InferResult union(NSet a, NSet b, NSet u) {
        if (a == null || b == null) {
            return unknown();
        }
        Set<Object> set = a.collection().addAll(b.collection());
        boolean complete = a.complete() && b.complete();
        if (u != null) {
            return given(u, set, complete);
        }
        Type type = common(a, b);
        return set(2, new NSet(type, set, complete)).factCI();
    }

    @NelumboMethod
    protected InferResult diff(NSet a, NSet b, NSet d) {
        if (a == null || b == null) {
            return unknown();
        }
        boolean open = !b.complete() && !a.collection().isEmpty();
        Set<Object> set = open ? Set.of() : a.collection().removeAll(b.collection());
        boolean complete = !open && a.complete();
        if (d != null) {
            return given(d, set, complete, a.complete() ? a.collection().removeAll(b.collection()) : null);
        }
        Type type = elementType(common(a, b), set);
        return set(2, new NSet(type, set, complete)).factCI();
    }

    @NelumboMethod
    protected InferResult concat(NList a, NList b, NList c) {
        if (a == null || b == null) {
            return unknown();
        }
        List<Object> list = a.collection().addAll(b.collection());
        boolean complete = a.complete() && b.complete();
        if (c != null) {
            return given(c, list, complete);
        }
        Type type = common(a, b);
        return set(2, new NList(type, list, complete)).factCI();
    }

    @NelumboMethod
    protected InferResult setFilter(NSet a, Lambda l, NSet b) {
        if (a == null || l == null) {
            return unknown();
        }
        Set<Object> set = a.collection().filter(l::test).asSet();
        if (hasIncompleteResult()) {
            return incompleteResult();
        }
        if (b != null) {
            return given(b, set, a.complete());
        }
        Type type = a.isEmpty() ? l.localVars().get(0).type() : elementType(a.elementType(), set);
        return set(2, new NSet(type, set, a.complete())).factCI();
    }

    @NelumboMethod
    protected InferResult listFilter(NList a, Lambda l, NList b) {
        if (a == null || l == null) {
            return unknown();
        }
        List<Object> list = a.collection().filter(l::test).asList();
        if (hasIncompleteResult()) {
            return incompleteResult();
        }
        if (b != null) {
            return given(b, list, a.complete());
        }
        Type type = a.isEmpty() ? l.localVars().get(0).type() : elementType(a.elementType(), list);
        return set(2, new NList(type, list, a.complete())).factCI();
    }

    @NelumboMethod
    protected InferResult map(NCollection a, Lambda l, NList b) {
        if (a == null || l == null) {
            return unknown();
        }
        List<Object> list = a.collection().map(l::apply).asList();
        if (hasIncompleteResult()) {
            return incompleteResult();
        }
        if (b != null) {
            return given(b, list, a.complete());
        }
        Type type = elementType(l.expression().type(), list);
        return set(2, new NList(type, list, a.complete())).factCI();
    }

    @NelumboMethod
    protected InferResult sort(NCollection a, Lambda l, NList b) {
        if (a == null || l == null) {
            return unknown();
        }
        List<Object> list = a.collection().sorted((x, y) -> l.test(x, y) ? -1 : l.test(y, x) ? 1 : 0).asList();
        if (hasIncompleteResult()) {
            return incompleteResult();
        }
        if (b != null) {
            return given(b, list, a.complete());
        }
        Type type = a.isEmpty() ? l.localVars().get(0).type() : a.elementType();
        return set(2, new NList(type, list, a.complete())).factCI();
    }

    @NelumboMethod
    protected InferResult set(NList a, NInteger i, Node e, NList b) {
        if (a == null || !a.complete() || i == null || e == null) {
            return unknown();
        }
        List<Object> coll = a.collection();
        List<Object> list = coll.replace(checkedIndex(i, coll), e);
        if (hasIncompleteResult()) {
            return incompleteResult();
        }
        if (b != null) {
            return given(b, list, true);
        }
        Type type = a.elementType().common(e.type());
        return set(3, new NList(type, list, true)).factCI();
    }

    protected static Type common(NCollection a, NCollection b) {
        return a.isEmpty() && !b.isEmpty() ? b.elementType()
                : b.isEmpty() && !a.isEmpty() ? a.elementType() : a.elementType().common(b.elementType());
    }

    protected static Type elementType(Type type, Collection<?> coll) {
        Type result = null;
        for (Object e : coll) {
            if (e instanceof Node n && !(n instanceof NCollection nc && nc.isEmpty())) {
                if (result == null) {
                    result = n.type();
                } else {
                    result = result.common(n.type());
                }
            }
        }
        return result != null ? result : type;
    }

    // The computed result against a given one: unknown when an open collection (given or computed) leaves undecided
    // whether they are the same.
    private InferResult given(NCollection given, Collection<Object> coll, boolean complete) {
        return given(given, coll, complete, null);
    }

    // As above, for an operation whose result can only have elements of the set within (null when that is not known):
    // a given set that lists another element is certainly not the result.
    private InferResult given(NCollection given, Collection<Object> coll, boolean complete, Set<Object> within) {
        Boolean same = given.same(coll, complete);
        if (same == null && within != null && !isOpen(within) && !isOpen(given.collection())
                && !given.collection().allMatch(within::contains)) {
            same = Boolean.FALSE;
        }
        return same == null ? unknown() : same ? factCC() : falsehoodCC();
    }

}
