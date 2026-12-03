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

package org.modelingvalue.nelumbo.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.modelingvalue.collections.Entry;
import org.modelingvalue.collections.List;
import org.modelingvalue.collections.Map;
import org.modelingvalue.collections.Set;
import org.modelingvalue.nelumbo.NodeInfo;
import org.modelingvalue.nelumbo.lang.Type;
import org.modelingvalue.nelumbo.lang.Variable;
import org.modelingvalue.nelumbo.test.NelumboTestBase;

public class QuantifierTest extends NelumboTestBase {

    @Test
    public void competingCompleteFactsDoNotChooseAWitness() {
        run(() -> {
            Fixture fixture = new Fixture();
            InferResult result = fixture.result(Set.of(fixture.trueFact, fixture.competingFact), true, Set.of(), true);
            assertNull(Quantifier.singleLocalFactBinding(result, Set.of(fixture.local)));
        });
    }

    @Test
    public void falsehoodsPreventWitnessPropagation() {
        run(() -> {
            Fixture fixture = new Fixture();
            InferResult result = fixture.result(Set.of(fixture.trueFact), true, Set.of(fixture.competingFact), true);
            assertNull(Quantifier.singleLocalFactBinding(result, Set.of(fixture.local)));
        });
    }

    @Test
    public void incompleteFactsDoNotChooseAWitness() {
        run(() -> {
            Fixture fixture = new Fixture();
            InferResult result = fixture.result(Set.of(fixture.trueFact), false, Set.of(), false);
            assertNull(Quantifier.singleLocalFactBinding(result, Set.of(fixture.local)));
        });
    }

    @Test
    public void uniqueFactCIChoosesAWitnessWithoutCompleteFalsehoods() {
        run(() -> {
            Fixture fixture = new Fixture();
            InferResult result = fixture.result(Set.of(fixture.trueFact), true, Set.of(), false);
            Map<Variable, Object> expected = Map.of(Entry.of(fixture.local, fixture.trueValue));
            assertEquals(expected, Quantifier.singleLocalFactBinding(result, Set.of(fixture.local)));
        });
    }

    private static final class Fixture {
        private final NBoolean trueValue = new NBoolean(NodeInfo.of(Type.BOOLEAN), true);
        private final NBoolean falseValue = new NBoolean(NodeInfo.of(Type.BOOLEAN), false);
        private final Variable local = new Variable(List.of(), false, Type.OBJECT, "local");
        private final NIs declaration = new NIs(List.of(), local, trueValue);
        private final NIs trueFact = new NIs(List.of(), trueValue, trueValue);
        private final NIs competingFact = new NIs(List.of(), falseValue, trueValue);

        private InferResult result(Set<Predicate> facts, boolean completeFacts, Set<Predicate> falsehoods,
                boolean completeFalsehoods) {
            return InferResult.of(declaration, facts, completeFacts, falsehoods, completeFalsehoods, Set.of(), Map.of());
        }
    }

}
