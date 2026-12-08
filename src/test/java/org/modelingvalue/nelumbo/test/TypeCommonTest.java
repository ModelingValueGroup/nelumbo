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

package org.modelingvalue.nelumbo.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.modelingvalue.collections.List;
import org.modelingvalue.collections.Set;
import org.modelingvalue.nelumbo.KnowledgeBase;
import org.modelingvalue.nelumbo.Node;
import org.modelingvalue.nelumbo.lang.Type;
import org.modelingvalue.nelumbo.lang.Variable;
import org.modelingvalue.nelumbo.logic.NIs;
import org.modelingvalue.nelumbo.syntax.Parser;
import org.modelingvalue.nelumbo.syntax.Tokenizer;

public class TypeCommonTest extends NelumboTestBase {

    @Test
    public void subtypeIsSymmetricAndIdempotent() {
        fresh(() -> {
            Type animal = new Type("Animal", Type.OBJECT);
            Type dog = new Type("Dog", animal);
            assertCommon(animal, dog, animal);
        });
    }

    @Test
    public void listAndSetShareOnlyTheirGenericCollection() {
        fresh(() -> {
            Type integer = new Type("Integer", Type.OBJECT);
            Type collection = Type.COLLECTION.setArguments(List.of(integer));
            assertCommon(collection, Type.LIST.setArguments(List.of(integer)), Type.SET.setArguments(List.of(integer)));
        });
    }

    @Test
    public void nestedBoxDropsObjectNextToSpecificBox() {
        fresh(() -> {
            Type integer = new Type("Integer", Type.OBJECT);
            Type literalInteger = many(integer, Type.LITERAL);
            Type functionInteger = many(Type.FUNCTION, integer);
            assertCommon(box(integer), box(literalInteger), box(functionInteger));
        });
    }

    @Test
    public void nestedBoxArgumentsFormExactRecursiveCandidate() {
        fresh(() -> {
            NIs equality = parsedEquality(2);
            Type integer = new Type("Integer", Type.OBJECT);
            assertCommon(box(box(integer)), equality.left().type(), equality.right().type());
        });
    }

    @Test
    public void threeNestedBoxArgumentsFormExactRecursiveCandidate() {
        fresh(() -> {
            NIs equality = parsedEquality(3);
            Type integer = new Type("Integer", Type.OBJECT);
            assertCommon(box(box(box(integer))), equality.left().type(), equality.right().type());
        });
    }

    @Test
    public void identicalTypeReturnsItself() {
        fresh(() -> {
            Type type = box(many(new Type("Integer", Type.OBJECT), Type.LITERAL));
            assertSame(type, type.common(type));
        });
    }

    @Test
    public void arityDifferenceFormsNoRecursiveCandidate() {
        fresh(() -> {
            Type integer = new Type("Integer", Type.OBJECT);
            Type oneArgument = box(integer);
            Type twoArguments = oneArgument.setArguments(List.of(integer, integer));
            assertCommon(Type.OBJECT, oneArgument, twoArguments);
        });
    }

    @Test
    public void siblingsAreNotCombinedIntoAUnion() {
        fresh(() -> {
            Type smart = new Type("SmartSibling", Type.OBJECT);
            Type living = new Type("LivingSibling", Type.OBJECT);
            assertCommon(Type.OBJECT, smart, living);
        });
    }

    @Test
    public void markerArgumentsAreNotCoercedToEachOther() {
        fresh(() -> {
            assertCommon(box(Type.OBJECT), box(Type.LITERAL), box(Type.FUNCTION));
        });
    }

    @Test
    public void differentGenericOriginalsFormNoRecursiveCandidate() {
        fresh(() -> {
            Type integer = new Type("Integer", Type.OBJECT);
            Type variable = new Type(new Variable(List.of(), false, Type.TYPE, "T"));
            Type crate = new Type(List.of(), "Crate", Set.of(Type.OBJECT), Type.DEFAULT_GROUP, List.of(variable));
            assertCommon(Type.OBJECT, box(integer), crate.setArguments(List.of(integer)));
        });
    }

    @Test
    public void manyGenericAncestorsFormNoInvalidCandidate() {
        fresh(() -> {
            Type i = new Type("I", Type.OBJECT);
            Type j = new Type("J", Type.OBJECT);
            Type left = new Type("Left", generic("A", i), generic("B", i));
            Type right = new Type("Right", generic("A", i), generic("B", j));
            Type forward = left.common(right);
            Type backward = right.common(left);
            assertEquals(forward, backward, "common must be symmetric");
            if (forward != null) {
                assertTrue(forward.isAssignableFrom(left), () -> forward + " must accept " + left);
                assertTrue(forward.isAssignableFrom(right), () -> forward + " must accept " + right);
                assertEquals(forward, forward.common(left), "common must absorb the left input");
                assertEquals(forward, forward.common(right), "common must absorb the right input");
            }
        });
    }

    @Test
    public void genuineMultipleCommonSupertypesAreAllKept() {
        fresh(() -> {
            Type smart = new Type("Smart", Type.OBJECT);
            Type living = new Type("Living", Type.OBJECT);
            Type left = many(new Type("SmartLeft", smart), new Type("LivingLeft", living));
            Type right = many(new Type("SmartRight", smart), new Type("LivingRight", living));
            assertCommon(many(smart, living), left, right);
        });
    }

    @Test
    public void diamondKeepsBothNecessaryBranches() {
        fresh(() -> {
            Type left = new Type("Left", Type.OBJECT);
            Type right = new Type("Right", Type.OBJECT);
            Type diamondA = new Type("DiamondA", left, right);
            Type diamondB = new Type("DiamondB", left, right);
            assertCommon(many(left, right), diamondA, diamondB);
        });
    }

    @Test
    public void objectAloneRemainsTheCommonSupertype() {
        fresh(() -> {
            Type left = new Type("ObjectOnlyLeft", Type.OBJECT);
            Type right = new Type("ObjectOnlyRight", Type.OBJECT);
            assertCommon(Type.OBJECT, left, right);
        });
    }

    private static void fresh(Runnable test) {
        new KnowledgeBase(KnowledgeBase.BASE).invoke(test);
    }

    private static void assertCommon(Type expected, Type left, Type right) {
        Type forward = left.common(right);
        Type backward = right.common(left);
        assertEquals(expected, forward, () -> left + " common " + right);
        assertEquals(expected, backward, () -> right + " common " + left);
        assertEquals(forward, forward.common(left), "common must absorb the left input");
        assertEquals(forward, forward.common(right), "common must absorb the right input");
    }

    private static Type box(Type argument) {
        return generic("Box", argument);
    }

    private static Type generic(String name, Type argument) {
        Type variable = new Type(new Variable(List.of(), false, Type.TYPE, "T"));
        Type box = new Type(List.of(), name, Set.of(Type.OBJECT), Type.DEFAULT_GROUP, List.of(variable));
        return box.setArguments(List.of(argument));
    }

    private static Type many(Type... types) {
        return new Type(List.of(), Set.of(types));
    }

    private static NIs parsedEquality(int depth) {
        String left = "box(".repeat(depth) + "3" + ")".repeat(depth);
        String right = "box(".repeat(depth) + "1+2" + ")".repeat(depth);
        String source = """
                import nelumbo.integers
                Type T
                Box<T>        :: Object
                struct Box<T> ::= box(<T>)
                """ + left + "=" + right + " ?\n";
        var result = new Parser(new Tokenizer(source, "TypeCommonTest").tokenize()).parseNonThrowing();
        assertEquals(0, result.exceptions().size(), () -> "parse errors: " + result.exceptions());
        List<Node> roots = result.roots().asList();
        return (NIs) roots.get(roots.size() - 1).get(0);
    }
}
