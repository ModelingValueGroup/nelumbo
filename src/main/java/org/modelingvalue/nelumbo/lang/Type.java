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

package org.modelingvalue.nelumbo.lang;

import java.io.Serial;

import org.modelingvalue.collections.Collection;
import org.modelingvalue.collections.Entry;
import org.modelingvalue.collections.List;
import org.modelingvalue.collections.Map;
import org.modelingvalue.collections.Set;
import org.modelingvalue.collections.util.Pair;
import org.modelingvalue.nelumbo.AstElement;
import org.modelingvalue.nelumbo.ConstructionReason;
import org.modelingvalue.nelumbo.KnowledgeBase;
import org.modelingvalue.nelumbo.NelumboConstructor;
import org.modelingvalue.nelumbo.Node;
import org.modelingvalue.nelumbo.NodeInfo;
import org.modelingvalue.nelumbo.TypeMatcherState;
import org.modelingvalue.nelumbo.syntax.ParseContext;
import org.modelingvalue.nelumbo.syntax.ParseException;
import org.modelingvalue.nelumbo.syntax.ThrowingFunction;
import org.modelingvalue.nelumbo.syntax.TokenType;

public final class Type extends Node implements FunctorOrType {
    @Serial
    private static final long serialVersionUID = -4583279157841144493L;
    //
    public static final String DEFAULT_GROUP = "_";
    public static final String PATTERN_GROUP = "PATTERN";
    //
    private static final Object EQUALS_TYPE = new Object() {
        @Override
        public String toString() {
            return "Type";
        }

        @Override
        public int hashCode() {
            return 0;
        }
    };
    //
    public static final Type $NONE   = new Type("$NONE");
    public static final Type $OBJECT = new Type(Object.class);
    public static final Type $STRING = new Type(String.class, $OBJECT);
    //
    public static final Type  NATIVE          = new Type("NATIVE");
    public static final Type  OBJECT          = new Type("Object", $OBJECT);
    public static final Type  TYPE            = new Type("Type", OBJECT);
    public static final Type  WORLD           = new Type("World", OBJECT);
    public static final Type  NAMESPACE       = new Type("Namespace", OBJECT);
    public static final Type  FUNCTION        = new Type("Function", OBJECT);
    public static final Type  LITERAL         = new Type("Literal", OBJECT);
    public static final Type  ROOT            = new Type("Root", OBJECT);
    public static final Type  BOOLEAN         = new Type("Boolean", OBJECT);
    public static final Type  VARIABLE        = new Type("Variable", OBJECT);
    public static final Type  FUNCTOR         = new Type("Functor", ROOT);
    public static final Type  PATTERN_PART    = new Type("PatternPart", ROOT);
    public static final Type  PATTERN         = new Type("Pattern", PATTERN_GROUP, OBJECT);
    private static final Type ELEMENT_ARG_VAR = new Type(new Variable(List.of(), false, TYPE, "E"));
    public static final Type  COLLECTION      = new Type("Collection", OBJECT, List.of(ELEMENT_ARG_VAR), DEFAULT_GROUP);
    public static final Type  SET             = new Type("Set", COLLECTION, List.of(ELEMENT_ARG_VAR), DEFAULT_GROUP);
    public static final Type  LIST            = new Type("List", COLLECTION, List.of(ELEMENT_ARG_VAR), DEFAULT_GROUP);
    public static final Type  REPETITION      = new Type("Repetition", OBJECT, List.of(ELEMENT_ARG_VAR), DEFAULT_GROUP);
    public static final Type  LAMBDA          = new Type("Lambda", OBJECT);

    public static List<Type> predefined() {
        return List.of(//
                NATIVE, //
                OBJECT, //
                TYPE, //
                WORLD, //
                NAMESPACE, //
                FUNCTION, //
                LITERAL, //
                ROOT, //
                BOOLEAN, //
                VARIABLE, //
                FUNCTOR, //
                PATTERN_PART, //
                PATTERN, //
                COLLECTION, //
                SET, //
                LIST, //
                LAMBDA);
    }

    private final Type     original;
    private final TypeInfo typeInfo;

    @Override
    public FunctorOrType functorOrType() {
        return TYPE;
    }

    @Override
    public Object functorOrTypeForEquals() {
        return EQUALS_TYPE;
    }

    @NelumboConstructor
    public Type(NodeInfo nodeInfo, Object... args) {
        this(nodeInfo, null, args);
    }

    private Type(NodeInfo nodeInfo, Type original, Object... args) {
        super(nodeInfo, args);
        if (args.length > 1 && get(1) instanceof Set) {
            this.original = original != null ? original : this;
            KnowledgeBase knowledgeBase = KnowledgeBase.current();
            Type canonical = knowledgeBase.getType(this);
            if (canonical == null) {
                this.typeInfo = new TypeInfo();
                knowledgeBase.register(this);
            } else {
                this.typeInfo = canonical.typeInfo;
            }
        } else {
            this.original = null;
            this.typeInfo = null;
        }
    }

    public Type(Class<?> clss, Type... supers) {
        this(NodeInfo.of(TYPE), null, clss, Set.of(supers), group(supers));
    }

    public Type(String name, String group, Type... supers) {
        this(NodeInfo.of(TYPE), null, name, Set.of(supers), group);
    }

    public Type(String name, Type... supers) {
        this(NodeInfo.of(TYPE), null, name, Set.of(supers), group(supers));
    }

    public Type(TokenType type) {
        this(NodeInfo.of(TYPE), null, type, Set.of(), DEFAULT_GROUP);
    }

    public Type(Variable var) {
        this(NodeInfo.of(TYPE, List.of(var)), null, var, Set.of(OBJECT), DEFAULT_GROUP);
        assert Type.TYPE.isAssignableFrom(var.type());
    }

    public Type(List<AstElement> elements, String name, Collection<Type> supers, String group) {
        this(NodeInfo.of(TYPE, elements), null, name, supers.asSet(), group);
    }

    public Type(List<AstElement> elements, String name, Collection<Type> supers, String group, List<Type> args) {
        this(NodeInfo.of(TYPE, elements), null, name, supers.asSet(), group, args);
    }

    private Type(String name, Type sup, List<Type> args, String group) {
        this(List.of(), name, Set.of(sup), group, args);
    }

    public Type(List<AstElement> elements, Set<Type> all) {
        this(NodeInfo.of(TYPE, elements), null, all, Set.of(), all.get(0).group());
    }

    private Type(Set<Type> all, String group) {
        this(all, manyOriginal(all, group), group);
    }

    private Type(Set<Type> all, Type original, String group) {
        this(NodeInfo.of(TYPE), original, all, Set.of(), group);
    }

    protected static Type manyOriginal(Set<Type> all, String group) {
        Set<Type> orig = all.replaceAll(Type::original);
        return all.equals(orig) ? null : new Type(orig, null, group);
    }

    private static Object group(Type... supers) {
        return supers.length > 0 ? supers[0].group() : DEFAULT_GROUP;
    }

    @Override
    protected Type set(NodeInfo nodeInfo, Object[] args) {
        return new Type(nodeInfo, original(), args);
    }

    @Override
    public Type setAstElements(List<AstElement> elements) {
        return (Type) super.setAstElements(elements);
    }

    public boolean isMany() {
        return get(0) instanceof Set;
    }

    @SuppressWarnings("unchecked")
    public Set<Type> many() {
        return get(0) instanceof Set set ? set : Set.of(this);
    }

    public boolean hasArguments() {
        if (isMany()) {
            for (Type m : many()) {
                if (m.hasArguments()) {
                    return true;
                }
            }
            return false;
        }
        return length() == 4;
    }

    @SuppressWarnings("unchecked")
    public List<Type> arguments() {
        if (isMany()) {
            for (Type m : many()) {
                if (m.hasArguments()) {
                    return m.arguments();
                }
            }
        }
        return (List<Type>) get(3);
    }

    public Type original() {
        return original;
    }

    public Type setArguments(List<Type> arguments) {
        if (arguments().equals(arguments)) {
            return this;
        } else if (isMany()) {
            return set(0, many().replaceAll(t -> t.hasArguments() ? t.setArguments(arguments) : t));
        }
        return set(1, original().actualSupers(arguments), group(), arguments);
    }

    public Set<Type> actualSupers(List<Type> actArgs) {
        List<Type> origArgs = hasArguments() ? arguments() : List.of();
        return supersDeclaration().replaceAll(s -> {
            if (s.hasArguments()) {
                List<Type> supArgs = s.arguments();
                for (int i = 0; i < supArgs.size(); i++) {
                    Type arg = supArgs.get(i);
                    if (arg.variable() != null) {
                        int idx = origArgs.firstIndexOf(arg);
                        if (idx >= 0) {
                            supArgs = supArgs.replace(i, actArgs.get(idx));
                        }
                    }
                }
                return s.setArguments(supArgs);
            }
            return s;
        });
    }

    public Set<Variable> typeVariables() {
        if (isMany()) {
            Set<Variable> tv = Set.of();
            for (Type m : many()) {
                tv = tv.addAll(m.typeVariables());
            }
            return tv;
        }
        if (hasArguments()) {
            Set<Variable> tv = Set.of();
            for (Type a : arguments()) {
                tv = tv.addAll(a.typeVariables());
            }
            return tv;
        }
        Object type = get(0);
        return type instanceof Variable var ? Set.of(var) : Set.of();
    }

    @Override
    public Variable variable() {
        if (isMany()) {
            for (Type m : many()) {
                Variable var = m.variable();
                if (var != null) {
                    return var;
                }
            }
            return null;
        }
        Object type = get(0);
        return type instanceof Variable var ? var : null;
    }

    public String group() {
        return (String) get(2);
    }

    public Type setGroup(String group) {
        return group.equals(group()) ? this : set(2, group);
    }

    @Override
    public Type setBinding(Node declaration, Map<Variable, Object> vars, boolean setFunctorOrType) {
        Variable var = variable();
        if (var != null && vars.get(var) instanceof Type elt) {
            return rewrite(elt);
        }
        return (Type) super.setBinding(this, vars, setFunctorOrType);
    }

    public class TypeInfo {
        private Set<Type>        supers;
        private TypeMatcherState typeMatcher;
        private Type             objectArgsOnly;
        private Type             numberArgs;

        public Set<Type> supers() {
            if (supers == null) {
                supers = initSupers();
            }
            return supers;
        }

        public TypeMatcherState typeMatcher() {
            if (typeMatcher == null) {
                typeMatcher = initTypeMatcher();
            }
            return typeMatcher;
        }

        public Type objectArgsOnly() {
            if (objectArgsOnly == null) {
                objectArgsOnly = initObjectArgsOnly();
            }
            return objectArgsOnly;
        }

        public Type numberArgs() {
            if (numberArgs == null) {
                numberArgs = initNumberArgs();
            }
            return numberArgs;
        }
    }

    private Type initNumberArgs() {
        int[] i = new int[1];
        return hasArguments() ? setArguments(arguments().replaceAll(
                a -> OBJECT.isAssignableFrom(a) ? new Type(new Variable(List.of(), false, TYPE, "" + i[0]++)) : a))
                : this;
    }

    private Type initObjectArgsOnly() {
        return hasArguments() ? setArguments(arguments().replaceAll(a -> OBJECT.isAssignableFrom(a) ? OBJECT : a))
                : this;
    }

    private Set<Type> initSupers() {
        if (isMany()) {
            Set<Type> result = Set.of();
            Set<Type> many = many();
            for (Type sub : many) {
                for (Type sup : sub.supers()) {
                    Set<Type> rem = many.remove(sub);
                    if (rem.anyMatch(sup::isAssignableFrom)) {
                        result = result.add(rem.size() == 1 ? rem.get(0) : new Type(rem, group()));
                    } else {
                        result = result.add(new Type(many.replace(sub, sup), group()));
                    }
                }
            }
            return result;
        }
        Set<Type> supers = supersDeclaration();
        if (hasArguments()) {
            List<Type> args = arguments();
            int i = 0;
            for (Type arg : args) {
                for (Type sup : arg.supers()) {
                    supers = supers.add(setArguments(args.replace(i, sup)));
                }
                i++;
            }
            return supers;
        }
        return supers.size() > 1 ? Set.of(new Type(supers, group())) : supers;
    }

    private TypeMatcherState initTypeMatcher() {
        return typeMatcher(this, new TypeMatcherState(Map.of(), this));
    }

    private TypeMatcherState typeMatcher(Type type, TypeMatcherState next) {
        if (type.hasArguments()) {
            for (Type arg : type.arguments().reverse()) {
                next = typeMatcher(arg, next);
            }
        }
        return new TypeMatcherState(Map.of(Entry.of(type.objectArgsOnly(), next)), null);
    }

    public TypeInfo typeInfo() {
        return typeInfo;
    }

    public Set<Type> supers() {
        return typeInfo().supers();
    }

    public TypeMatcherState typeMatcher() {
        return typeInfo().typeMatcher();
    }

    public Type objectArgsOnly() {
        return typeInfo().objectArgsOnly();
    }

    public Type numberArgs() {
        return typeInfo().numberArgs();
    }

    public boolean isFunction() {
        return FUNCTION.isAssignableFrom(this);
    }

    public Type toFunction() {
        return equals(OBJECT) ? FUNCTION : isFunction() ? this : new Type(nonLiteral().many().add(FUNCTION), group());
    }

    public Type nonFunction() {
        if (equals(FUNCTION)) {
            return OBJECT;
        } else if (isFunction()) {
            Set<Type> set = many().remove(FUNCTION);
            return set.size() == 1 ? set.get(0) : new Type(set, group());
        } else {
            return this;
        }
    }

    public boolean isLiteral() {
        return LITERAL.isAssignableFrom(this);
    }

    public Type toLiteral() {
        return equals(OBJECT) ? LITERAL : isLiteral() ? this : new Type(nonFunction().many().add(LITERAL), group());
    }

    public Type nonLiteral() {
        if (equals(LITERAL)) {
            return OBJECT;
        } else if (isLiteral()) {
            Set<Type> set = many().remove(LITERAL);
            return set.size() == 1 ? set.get(0) : new Type(set, group());
        } else {
            return this;
        }
    }

    public boolean isVariable() {
        return VARIABLE.isAssignableFrom(this);
    }

    public Type toVariable() {
        return equals(OBJECT) ? VARIABLE : isVariable() ? this : new Type(many().add(VARIABLE), group());
    }

    public Type nonVariable() {
        if (equals(VARIABLE)) {
            return OBJECT;
        } else if (isVariable()) {
            Set<Type> set = many().remove(VARIABLE);
            return set.size() == 1 ? set.get(0) : new Type(set, group());
        } else {
            return this;
        }
    }

    public Type toLiteralDeep() {
        if (hasArguments()) {
            return setArguments(arguments().replaceAll(Type::toLiteralDeep)).toLiteral();
        }
        return toLiteral();
    }

    public Type toList() {
        return LIST.setArguments(List.of(this)).setGroup(group());
    }

    public Type toSet() {
        return SET.setArguments(List.of(this)).setGroup(group());
    }

    public Type toRepetition() {
        return REPETITION.setArguments(List.of(this)).setGroup(group());
    }

    public Type nonRepetition() {
        return REPETITION.equals(original()) ? arguments().first() : this;
    }

    public TokenType tokenType() {
        Object type = get(0);
        if (type instanceof Variable var) {
            type = var.type().tokenType();
        }
        return type instanceof TokenType ? ((TokenType) type) : null;
    }

    public String name() {
        String name = rawName();
        if (length() == 4) {
            String args = arguments().map(Type::name).reduce("", (a, b) -> a.length() > 0 ? (a + "," + b) : b);
            return name + "<" + args + ">";
        }
        return name;
    }

    @SuppressWarnings("unchecked")
    public String rawName() {
        Object type = get(0);
        if (type instanceof Set<?> s) {
            return "{" + ((Set<Type>) s).map(Type::name).sorted().sequential().reduce("",
                    (a, b) -> a.isEmpty() ? b : a + "," + b) + "}";
        } else if (type instanceof TokenType tt) {
            return tt.name();
        } else if (type instanceof Variable var) {
            return var.name();
        } else if (type instanceof Class<?> cls) {
            return "$" + cls.getSimpleName();
        }
        return (String) type;
    }

    @SuppressWarnings("unchecked")
    public Class<? extends Node> clss() {
        Object type = get(0);
        return type instanceof Class<?> clss ? (Class<? extends Node>) clss : null;
    }

    public Type rewrite(Type type) {
        if (isLiteral()) {
            // the arguments of a literal are literals
            return type.isLiteral() ? type : type.toLiteralDeep();
        } else if (isFunction()) {
            return type.toFunction();
        } else if (isVariable()) {
            return type.toVariable();
        } else {
            return type;
        }
    }

    @Override
    public String toString(RenderOptions options) {
        if (options.prefix(TokenType.NAME)) {
            return " " + name();
        }
        return name();
    }

    @SuppressWarnings("unchecked")
    public Set<Type> supersDeclaration() {
        return (Set<Type>) get(1);
    }

    @Override
    public Type set(int i, Object... a) {
        return (Type) super.set(i, a);
    }

    public boolean isAssignableFrom(Type subType) {
        return getAssigned(subType) != null;
    }

    public Type getAssigned(Type subType) {
        if (equals(subType)) {
            return subType;
        }
        KnowledgeBase knowledgeBase = KnowledgeBase.current();
        Pair<Type, Type> superSub = Pair.of(this, subType);
        Type assigned = knowledgeBase.isSuperSubType(superSub);
        if (assigned == null) {
            for (Type sup : subType.supers()) {
                Type inner = getAssigned(sup);
                if (inner != null) {
                    if (original().equals(subType.original())) {
                        assigned = subType;
                        break;
                    } else {
                        inner = original().equals(sup.original()) ? sup : inner;
                        assigned = assigned != null && inner.isAssignableFrom(assigned) ? assigned : inner;
                    }
                }
            }
            knowledgeBase.register(superSub, assigned == null ? Type.$NONE : assigned);
        }
        return assigned == Type.$NONE ? null : assigned;
    }

    public boolean isAssignableFrom(Class<?> type) {
        Class<?> clss = clss();
        return clss != null && clss.isAssignableFrom(type);
    }

    public Type common(Type other) {
        if (isAssignableFrom(other)) {
            return this;
        } else if (other.isAssignableFrom(this)) {
            return other;
        } else if (isMany() && other.isMany()) {
            Set<Type> common = Set.of();
            for (Type t : many()) {
                for (Type o : other.many()) {
                    Type c = t.common(o);
                    if (c != null && !OBJECT.equals(c)) {
                        common = common.add(c);
                    }
                }
            }
            return minimalCommon(common);
        } else if (!TYPE.equals(this) && !TYPE.equals(other) && //
                variable() == null && other.variable() == null) {
            Set<Type> supers = Set.of();
            for (Type t : supers()) {
                for (Type o : other.supers()) {
                    if (t.equals(o)) {
                        supers = supers.add(t);
                    } else {
                        Type recursive = recursiveCommon(t, o);
                        if (recursive != null) {
                            supers = supers.add(recursive);
                        }
                    }
                }
            }
            return minimalCommon(supers);
        }
        return null;
    }

    private static Type recursiveCommon(Type left, Type right) {
        // Many ancestors have independent arguments per member, so one argument-wise result is not a safe supertype.
        if (left.isMany() || right.isMany() || !left.hasArguments() || !right.hasArguments() || !left.original().equals(right.original())
                || left.arguments().size() != right.arguments().size()) {
            return null;
        }
        // Differing ancestors can hide a more specific argument-wise common type needed to match nested terms.
        List<Type> arguments = List.of();
        for (int i = 0; i < left.arguments().size(); i++) {
            Type argument = left.arguments().get(i).common(right.arguments().get(i));
            if (argument == null) {
                return null;
            }
            arguments = arguments.add(argument);
        }
        return left.setArguments(arguments);
    }

    private static Type minimalCommon(Set<Type> candidates) {
        Set<Type> minimal = candidates;
        for (Type candidate : candidates) {
            for (Type other : candidates) {
                // A broader candidate beside its own subtype makes reduction depend on evaluation order.
                if (!candidate.equals(other) && candidate.isAssignableFrom(other)) {
                    minimal = minimal.remove(candidate);
                    break;
                }
            }
        }
        if (minimal.size() == 1) {
            return minimal.get(0);
        } else if (minimal.size() > 1) {
            return new Type(List.of(), minimal);
        }
        return null;
    }

    // The binding of type variables of this type that makes it assignable to the given type, null if there is none.
    public Map<Variable, Type> coerceTo(Type to, Map<Variable, Type> binding) {
        Variable var = variable();
        if (var != null) {
            Type bound = binding.get(var);
            if (bound != null) {
                to = $NONE.equals(bound) ? null : bound.common(to);
            }
            if (to == null || var.equals(to.variable())) {
                return to == null ? null : binding;
            }
            return to.typeVariables().contains(var) ? null : binding.put(var, to);
        }
        to = to.nonLiteral().nonFunction().nonVariable();
        if (to.isAssignableFrom(this)) {
            return binding;
        } else if (hasArguments() && to.hasArguments()) {
            Type as = to.objectArgsOnly().getAssigned(this);
            if (as != null) {
                List<Type> fArgs = as.arguments();
                List<Type> tArgs = to.arguments();
                for (int i = 0; i < tArgs.size(); i++) {
                    binding = fArgs.get(i).coerceTo(tArgs.get(i), binding);
                    if (binding == null) {
                        return null;
                    }
                }
                return binding;
            }
        }
        return null;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public Node init(KnowledgeBase knowledgeBase, ParseContext ctx, ConstructionReason reason) throws ParseException {
        if (reason == ConstructionReason.parsing) {
            if (super.functorOrType() instanceof Functor functor
                    && functor.astElements().first() instanceof Type type) {
                type = type.setAstElements(astElements());
                if (type.hasArguments()) {
                    List<Type> args = (List) args();
                    if (type.arguments().size() != args.size()) {
                        knowledgeBase.addException(new ParseException(
                                "Number of type arguments is " + args.size() + " must be " + type.arguments().size(),
                                this));
                    }
                    type = type.setArguments(args);
                }
                return type.setFunctorOrType(functor);
            }
            if (get(0) instanceof Type t) {
                Set<Type> all = Set.of(t);
                for (int i = 1; i < length(); i++) {
                    all = all.add((Type) get(i));
                }
                if (all.size() == 1) {
                    return all.get(0).setAstElements(astElements());
                } else {
                    return new Type(astElements(), all);
                }
            }
            List<Type> supers = (List<Type>) get(2);
            String group = (String) get(3);
            if (group == null) {
                for (Type sup : supers) {
                    group = sup.group();
                    if (!group.equals(DEFAULT_GROUP)) {
                        break;
                    }
                }
                if (group == null) {
                    group = DEFAULT_GROUP;
                }
            }
            String name = (String) get(0);
            List<Type> args = (List<Type>) get(1);
            Type type;
            if (args != null) {
                for (Type arg : args) {
                    Variable var = arg.variable();
                    if (var != null && !Type.TYPE.equals(var.type())) {
                        knowledgeBase.addException(
                                new ParseException("Type argument " + arg + " must be a Variable of type <Type>", arg));
                    }
                }
                type = new Type(astElements(), name, supers, group, args);
            } else {
                type = new Type(astElements(), name, supers, group);
            }
            return knowledgeBase.addType(type, ctx);
        }
        return this;
    }

    @Override
    public Type resultType() {
        return this;
    }

    @Override
    public Type setTypeArgs(Map<Variable, Type> typeArgs) {
        return (Type) super.setTypeArgs(typeArgs);
    }

    @Override
    public Type makeVariablesUnique(ParseContext ctx, String id) throws ParseException {
        return (Type) super.makeVariablesUnique(ctx, id);
    }

    @Override
    public Type replace(ThrowingFunction<Object, Object> replacer) throws ParseException {
        return (Type) super.replace(replacer);
    }

}
