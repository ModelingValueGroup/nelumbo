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

import org.modelingvalue.collections.Entry;
import org.modelingvalue.collections.Map;
import org.modelingvalue.collections.Set;
import org.modelingvalue.nelumbo.ConstructionReason;
import org.modelingvalue.nelumbo.KnowledgeBase;
import org.modelingvalue.nelumbo.NelumboConstructor;
import org.modelingvalue.nelumbo.NelumboFunctorField;
import org.modelingvalue.nelumbo.Node;
import org.modelingvalue.nelumbo.NodeInfo;
import org.modelingvalue.nelumbo.lang.Functor;
import org.modelingvalue.nelumbo.lang.Type;
import org.modelingvalue.nelumbo.lang.Variable;
import org.modelingvalue.nelumbo.logic.InferContext;
import org.modelingvalue.nelumbo.logic.InferResult;
import org.modelingvalue.nelumbo.logic.Predicate;
import org.modelingvalue.nelumbo.logic.Quantifier;
import org.modelingvalue.nelumbo.syntax.ParseContext;
import org.modelingvalue.nelumbo.syntax.ParseException;

public final class BuildSet extends Quantifier {
    @Serial
    private static final long serialVersionUID = -4380336025471527061L;

    @NelumboFunctorField
    private static Functor FUNCTOR;

    @NelumboConstructor
    public BuildSet(NodeInfo nodeInfo, Object... args) {
        super(nodeInfo, args);
    }

    public NSet set() {
        return (NSet) get(1);
    }

    @Override
    protected InferResult resolve(InferContext context, InferResult predResult) {
        Predicate predicate = predResult.predicate();
        Variable localVar = lambda().localVars().first();
        Type type = localVar.type().nonVariable().toLiteral();
        Map<Variable, Object> clearLocal = Map.of(Entry.of(localVar, localVar));
        boolean completeFacts = predResult.completeFacts(), completeFalsehoods = predResult.completeFalsehoods();
        Set<Predicate> facts = Set.of(), falsehoods = Set.of();
        Map<Predicate, Set<Object>> trueMap = Map.of();
        if (predResult.facts().isEmpty()) {
            facts = facts.add(set(1, new NSet(type, Set.of(), completeFacts)));
        } else {
            for (Predicate predFact : predResult.facts()) {
                Node val = (Node) predFact.getBinding(predicate).get(localVar);
                Predicate fact = predFact.setBinding(predicate, clearLocal);
                Set<Object> set = trueMap.get(fact);
                trueMap = trueMap.put(fact, set != null ? set.add(val) : Set.of(val));
            }
            for (Entry<Predicate, Set<Object>> e : trueMap) {
                facts = facts.add(setBinding(this, e.getKey().getBinding(predicate)).set(1,
                        new NSet(Collections.elementType(type, e.getValue()), e.getValue(), completeFacts)));
            }
            for (Predicate predFalsehood : predResult.falsehoods()) {
                Node val = (Node) predFalsehood.getBinding(predicate).get(localVar);
                Predicate falshood = predFalsehood.setBinding(predicate, clearLocal);
                falsehoods = falsehoods.add(setBinding(this, falshood.getBinding(predicate)).set(1,
                        new NSet(val.type(), Set.of(val), false)));
            }
        }
        Node given = (Node) get(1);
        // The given result constrains the computed set; a match keeps the computed fact for variable binding,
        // while a falsehood keeps the original comparison. Undecided sets are only completeness bookkeeping
        // until non-member constraints have been resolved.
        Set<Predicate> validFacts = Set.of(), validFalsehoods = Set.of();
        Set<Predicate> undecidedFacts = Set.of(), undecidedFalsehoods = Set.of();
        for (Predicate fact : facts) {
            NSet computed = ((BuildSet) fact).set();
            Predicate original = fact.set(1, given);
            Boolean same = given.same(computed);
            if (same == null) {
                undecidedFacts = undecidedFacts.add(original);
                undecidedFalsehoods = undecidedFalsehoods.add(original);
            } else if (same) {
                validFacts = validFacts.add(fact);
            } else {
                validFalsehoods = validFalsehoods.add(original);
            }
        }
        for (Predicate falsehood : falsehoods) {
            if (given instanceof Variable) {
                validFalsehoods = validFalsehoods.add(falsehood);
                continue;
            }
            if (given instanceof NSet givenSet) {
                NSet nonMembers = ((BuildSet) falsehood).set();
                Predicate original = falsehood.set(1, given);
                if (nonMembers.collection().allMatch(givenSet.collection()::contains)) {
                    validFalsehoods = validFalsehoods.add(original);
                } else if (givenSet.hasOpenPart()) {
                    undecidedFalsehoods = undecidedFalsehoods.add(original);
                }
            }
        }
        undecidedFacts = undecidedFacts.removeAll(validFalsehoods);
        undecidedFalsehoods = undecidedFalsehoods.removeAll(validFalsehoods);
        return InferResult.of(this, validFacts, undecidedFacts.isEmpty(), validFalsehoods,
                completeFalsehoods && undecidedFalsehoods.isEmpty(), predResult.cycles(), predResult.exceptions());
    }

    @Override
    public Node init(KnowledgeBase knowledgeBase, ParseContext ctx, ConstructionReason reason) throws ParseException {
        return this;
    }

}
