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

package org.modelingvalue.nelumbo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.modelingvalue.collections.List;
import org.modelingvalue.collections.Map;
import org.modelingvalue.collections.mutable.MutableMap;
import org.modelingvalue.nelumbo.collections.NList;
import org.modelingvalue.nelumbo.lang.Type;
import org.modelingvalue.nelumbo.lang.Variable;
import org.modelingvalue.nelumbo.logic.Lambda;
import org.modelingvalue.nelumbo.test.NelumboTestBase;

/** Rule-head bindings retain proven subtype restrictions without deciding unproven variable intersections. */
public class NodeTest extends NelumboTestBase {

    @Test
    public void ruleBindingKeepsTheNarrowerSubtypeInBothDirections() {
        run(() -> {
            Types types = new Types();
            Variable ruleFemale = variable(types.female, "f");
            Variable queryPerson = variable(types.person, "Who");
            Map<Variable, Object> binding = binding(node(queryPerson), node(ruleFemale));
            assertNotNull(binding);
            assertEquals(types.female, ((Variable) binding.get(ruleFemale)).type());

            Variable rulePerson = variable(types.person, "p");
            Variable queryFemale = variable(types.female, "f");
            binding = binding(node(queryFemale), node(rulePerson));
            assertNotNull(binding);
            assertEquals(types.female, ((Variable) binding.get(rulePerson)).type());
        });
    }

    @Test
    public void ruleBindingRejectsOnlyIncompatibleConcreteValues() {
        run(() -> {
            Types types = new Types();
            Variable ruleFemale = variable(types.female, "f");
            assertNull(binding(node(value(types.male)), node(ruleFemale)));

            Map<Variable, Object> binding = binding(node(value(types.female)), node(ruleFemale));
            assertNotNull(binding);
            assertEquals(value(types.female), binding.get(ruleFemale));
        });
    }

    @Test
    public void ruleBindingDistinguishesMismatchFromAnEmptyMatch() {
        run(() -> {
            Map<Variable, Object> binding = binding(node(), node());
            assertNotNull(binding);
            assertTrue(binding.isEmpty());
        });
    }

    @Test
    public void repeatedRuleVariableRejectsAnIncompatibleConcreteValue() {
        run(() -> {
            Types types = new Types();
            Variable ruleFemale = variable(types.female, "f");
            Variable queryPerson = variable(types.person, "Who");
            assertNull(binding(node(queryPerson, value(types.male)), node(ruleFemale, ruleFemale)));
            assertNotNull(binding(node(queryPerson, value(types.female)), node(ruleFemale, ruleFemale)));

            Variable rulePerson = variable(types.person, "p");
            Variable queryFemale = variable(types.female, "f");
            assertNull(binding(node(queryFemale, value(types.male)), node(rulePerson, rulePerson)));
            assertNull(binding(node(value(types.female), variable(types.male, "m")), node(rulePerson, rulePerson)));
        });
    }

    @Test
    public void collectionMismatchStopsBeforeTheNextElement() {
        run(() -> {
            Types types = new Types();
            Variable ruleFemale = variable(types.female, "f");
            assertNull(binding(node(List.of(value(types.male), value(types.female))),
                    node(List.of(ruleFemale, ruleFemale))));
        });
    }

    @Test
    public void nodeWithFreeTermVariableIsNotConcreteMismatch() {
        run(() -> {
            Types types = new Types();
            Variable queryPerson = variable(types.person, "Who");
            NList query = new NList(types.person, List.of(queryPerson), true);
            Type femaleList = Type.LIST.setArguments(List.of(types.female));
            assertTrue(query.type().typeVariables().isEmpty());
            assertFalse(query.allVars().isEmpty());
            assertNotNull(binding(node(query), node(variable(femaleList, "f"))));
        });
    }

    @Test
    public void unprovenVariableIntersectionsKeepTheExistingQueryType() {
        run(() -> {
            Types types = new Types();
            Variable ruleFemale = variable(types.female, "f");
            Variable queryMale = variable(types.male, "m");
            Map<Variable, Object> binding = binding(node(queryMale), node(ruleFemale));
            assertNotNull(binding);
            assertEquals(types.male, ((Variable) binding.get(ruleFemale)).type());
        });
    }

    @Test
    public void ruleBindingMeetsGenericAndLiteralTypes() {
        run(() -> {
            Types types = new Types();
            Type personList = Type.LIST.setArguments(List.of(types.person));
            Type femaleList = Type.LIST.setArguments(List.of(types.female));
            Type maleList = Type.LIST.setArguments(List.of(types.male));
            Variable ruleFemaleList = variable(femaleList, "f");
            Variable queryPersonList = variable(personList, "p");
            Map<Variable, Object> binding = binding(node(queryPersonList), node(ruleFemaleList));
            assertNotNull(binding);
            assertEquals(femaleList, ((Variable) binding.get(ruleFemaleList)).type());
            assertNull(binding(node(new Node(NodeInfo.of(maleList))), node(ruleFemaleList)));

            Type literalFemale = types.female.toLiteral();
            Variable ruleLiteralFemale = variable(literalFemale, "f");
            Variable queryPerson = variable(types.person, "Who");
            binding = binding(node(queryPerson), node(ruleLiteralFemale));
            assertNotNull(binding);
            assertEquals(literalFemale, ((Variable) binding.get(ruleLiteralFemale)).type());
            assertNull(binding(node(value(types.male)), node(ruleLiteralFemale)));
            assertEquals(value(types.female), binding(node(value(types.female)), node(ruleLiteralFemale)).get(ruleLiteralFemale));
        });
    }

    @Test
    public void lambdaWithOpenTypeArgumentsIsNotAConcreteMismatch() {
        run(() -> {
            Types types = new Types();
            Variable typeParameter = variable(Type.TYPE, "T");
            Type openList = Type.LIST.setArguments(List.of(new Type(typeParameter)));
            Type lambdaType = new Type(List.of(), "LambdaTest", List.of(Type.LAMBDA), Type.DEFAULT_GROUP,
                    List.of(new Type(typeParameter)));
            Type openLambda = lambdaType.setArguments(List.of(openList)).toLiteral();
            Type closedList = Type.LIST.setArguments(List.of(types.person));
            Type closedLambda = lambdaType.setArguments(List.of(closedList)).toLiteral();
            Node lambda = new Lambda(NodeInfo.of(openLambda));
            assertFalse(lambda.type().typeVariables().isEmpty());
            assertNotNull(binding(node(lambda), node(variable(closedLambda, "l"))));
        });
    }

    private static Variable variable(Type type, String name) {
        return new Variable(List.of(), false, type, name);
    }

    private static Node value(Type type) {
        return new Node(NodeInfo.of(type.toLiteral()));
    }

    private static Node node(Object... args) {
        return new Node(NodeInfo.of(Type.BOOLEAN), args);
    }

    private static Map<Variable, Object> binding(Node query, Node declaration) {
        return query.getBinding(declaration, MutableMap.of(Map.of()));
    }

    private static final class Types {
        private final Type person = new Type("Person", Type.OBJECT);
        private final Type female = new Type("Female", person);
        private final Type male   = new Type("Male", person);
    }
}
