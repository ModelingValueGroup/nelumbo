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

import java.io.Serial;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Function;

import org.modelingvalue.collections.Entry;
import org.modelingvalue.collections.List;
import org.modelingvalue.collections.Map;
import org.modelingvalue.collections.Set;
import org.modelingvalue.nelumbo.KnowledgeBase;
import org.modelingvalue.nelumbo.NelumboConstructor;
import org.modelingvalue.nelumbo.NelumboException;
import org.modelingvalue.nelumbo.NelumboTimeoutException;
import org.modelingvalue.nelumbo.Node;
import org.modelingvalue.nelumbo.NodeInfo;
import org.modelingvalue.nelumbo.lang.Functor;
import org.modelingvalue.nelumbo.lang.FunctorOrType;
import org.modelingvalue.nelumbo.lang.Type;
import org.modelingvalue.nelumbo.lang.Variable;
import org.modelingvalue.nelumbo.syntax.ParseContext;
import org.modelingvalue.nelumbo.syntax.ParseException;

public class Predicate extends Node {
    @Serial
    private static final long serialVersionUID = -1605559565948158856L;

    protected static final boolean CHECK_SINGLE_FUNCTION_RESULT = Boolean.getBoolean("CHECK_SINGLE_FUNCTION_RESULT");

    public static Node INCOMPLETE = new Predicate(NodeInfo.of(Type.BOOLEAN), "..");

    // cash
    private int           nrOfUnbound    = -1;
    private Set<Variable> localVariables = null;
    private Set<Variable> variables      = null;

    @NelumboConstructor
    public Predicate(NodeInfo nodeInfo, Object... args) {
        super(nodeInfo, args);
    }

    protected final int nrOfUnbound() {
        if (nrOfUnbound < 0) {
            nrOfUnbound = allVars().removeAll(allLocalVars()).size();
        }
        return nrOfUnbound;
    }

    @Override
    public Set<Variable> allVars() {
        if (variables == null) {
            variables = super.allVars();
        }
        return variables;
    }

    @Override
    public Set<Variable> allLocalVars() {
        if (localVariables == null) {
            localVariables = super.allLocalVars();
        }
        return localVariables;
    }

    public final boolean isFullyBound() {
        return nrOfUnbound() == 0;
    }

    public static Map<Variable, Object> literals(Map<Variable, Object> vars) {
        return vars.replaceAll(e -> Entry.of(e.getKey(), e.getKey().literal()));
    }

    protected static Map<Variable, Object> literals(Map<Variable, Object> vars, Function<String, String> rename) {
        return vars.replaceAll(e -> Entry.of(e.getKey(), e.getKey().literal().rename(rename)));
    }

    public Predicate setVariables(KnowledgeBase kb, Map<Variable, Object> vars, ParseContext ctx)
            throws ParseException {
        Predicate predicate = setBinding(this, vars);
        return (Predicate) predicate.replace(o -> {
            if (o instanceof Node n) {
                Functor functor = n.functor();
                if (functor != null) {
                    Functor lit = functor.toLiteral();
                    if (lit != null) {
                        List<Object> args = n.args();
                        List<Variable> localVariables = n.localVars();
                        if (args.allMatch(a -> a instanceof Node node ? node.type().isLiteral() : true)) {
                            return lit.construct(n.astElements(), args.toArray(), localVariables, kb, ctx);
                        }
                    }
                }
                return n;
            }
            return o;
        });
    }

    public Predicate setBinding(Predicate declaration, Map<Variable, Object> vars) {
        return (Predicate) super.setBinding(declaration, vars);
    }

    @Override
    public Predicate set(Variable var, Object val) {
        return (Predicate) super.set(var, val);
    }

    @Override
    protected Predicate set(NodeInfo nodeInfo, Object[] args) {
        if (getClass() == Predicate.class) {
            return new Predicate(nodeInfo, args);
        } else {
            return (Predicate) super.set(nodeInfo, args);
        }
    }

    public Type getType(int i) {
        Object v = get(i);
        return v instanceof Type ? (Type) v : v instanceof Node ? ((Node) v).type() : null;
    }

    public InferResult infer() {
        KnowledgeBase knowledgeBase = KnowledgeBase.current();
        InferContext context = knowledgeBase.context();
        if (context.trace()) {
            context.trace(() -> toString());
        }
        InferResult result = resolve(context);
        if (context.trace()) {
            context.trace(() -> toString() + " " + result);
        }
        return result;
    }

    @Override
    public Predicate setFunctorOrType(FunctorOrType functorOrType) {
        return (Predicate) super.setFunctorOrType(functorOrType);
    }

    @Override
    public Predicate setArgs(Object... args) {
        return (Predicate) super.setArgs(args);
    }

    @Override
    public Predicate set(int i, Object... a) {
        return (Predicate) super.set(i, a);
    }

    protected Predicate replace(Predicate from, Predicate to) {
        if (equals(from)) {
            return to;
        } else {
            Object[] array = null;
            for (int i = 0; i < length(); i++) {
                Object thisVal = get(i);
                if (thisVal instanceof Predicate fromDecl) {
                    Predicate toDecl = fromDecl.replace(from, to);
                    if (toDecl != fromDecl) {
                        if (array == null) {
                            array = toArray();
                        }
                        array[i] = toDecl;
                    }
                }
            }
            return array != null ? setArgs(array) : this;
        }
    }

    @Override
    public Predicate set(int[] idx, Object val) {
        return (Predicate) super.set(idx, val);
    }

    public Predicate copy(int from, int to) {
        return (Predicate) super.set(to, get(from));
    }

    protected final Predicate setPredicates(int from, Predicate... a) {
        Object[] predArray = toArray();
        System.arraycopy(a, 0, predArray, from, a.length);
        return set(nodeInfo(), predArray);
    }

    public final InferResult unknown() {
        return InferResult.unknown(this, Set.of(), Map.of());
    }

    public final InferResult unknown(Set<Predicate> cycles, Map<Predicate, RuntimeException> exceptions) {
        return InferResult.unknown(this, cycles, exceptions);
    }

    public final InferResult unknown(RuntimeException exception) {
        return InferResult.unknown(this, Set.of(), Map.of(Entry.of(this, exception)));
    }

    public final InferResult factCC() {
        return InferResult.factsCC(this, singleton());
    }

    public final InferResult falsehoodCC() {
        return InferResult.falsehoodsCC(this, singleton());
    }

    public final InferResult factCI() {
        return InferResult.factsCI(this, singleton());
    }

    public final InferResult falsehoodIC() {
        return InferResult.falsehoodsIC(this, singleton());
    }

    public final InferResult factIC() {
        return InferResult.factsIC(this, singleton());
    }

    public final InferResult falsehoodCI() {
        return InferResult.falsehoodCI(this);
    }

    public final InferResult falsehoodsII() {
        return InferResult.falsehoodsII(this, singleton());
    }

    public final Set<Predicate> singleton() {
        return Set.of(this);
    }

    @Override
    public Predicate setType(int i, Type type) {
        Object[] array = setArray(i, type);
        return array != null ? setArgs(array) : this;
    }

    @Override
    protected Predicate setTyped(int i, Node typed) {
        Object[] array = setArray(i, typed);
        return array != null ? setArgs(array) : this;
    }

    public InferResult resolve(InferContext context) {
        return doInfer(nrOfUnbound(), context);
    }

    protected InferResult infer(InferContext context) {
        int nrOfUnbound = nrOfUnbound();
        if (nrOfUnbound > 0 == context.reduce()) {
            return unknown();
        }
        InferResult result = doInfer(nrOfUnbound, context);
        if (!result.hasStackOverflow() && context.trace() && context.deep() && getClass() != Predicate.class
                && !isSyntatic()) {
            context.trace(() -> "  " + this + " " + result.predicate(this));
        }
        return result;
    }

    private InferResult doInfer(int nrOfUnbound, InferContext context) {
        Functor functor = functor();
        Method method = functor.method();
        if (method != null) {
            return callMethod(method, context);
        }
        if (functor.overridesInfer()) {
            try {
                return infer(nrOfUnbound, context);
            } catch (NelumboException ne) {
                throw ne;
            } catch (RuntimeException re) {
                return unknown(re);
            }
        }
        return infer(nrOfUnbound, context);
    }

    private enum NativeArgumentKind {
        VALUE, NO_VALUE, UNDECIDED, OVERFLOW
    }

    private record NativeArgumentResult(NativeArgumentKind kind, Node value, InferResult result) {
    }

    private InferResult callMethod(Method method, InferContext context) {
        return CURRENT_CONTEXT.get(context.withResult(), () -> {
            try {
                Object[] args = toArray();
                Class<?>[] parameterTypes = method.getParameterTypes();
                for (int i = 0; i < args.length; i++) {
                    Node node = nativeArgumentToEvaluate(args[i], parameterTypes[i]);
                    if (node != null) {
                        NativeArgumentResult argument = evaluateNativeArgument(node, parameterTypes[i], context);
                        return switch (argument.kind()) {
                        case OVERFLOW   -> argument.result();
                        case NO_VALUE   -> noNativeArgumentValue(argument.result());
                        case UNDECIDED  -> unknown(argument.result().cycles(), argument.result().exceptions());
                        case VALUE      -> {
                            Predicate call = set(i, argument.value());
                            yield nativeResult(call.resolve(context), call, argument.result());
                        }
                        };
                    }
                }
                for (int i = 0; i < args.length; i++) {
                    if (args[i] instanceof Type || args[i] instanceof Variable) {
                        args[i] = null;
                    }
                }
                return (InferResult) method.invoke(this, args);
            } catch (IllegalAccessException e) {
                throw new IllegalArgumentException(e);
            } catch (InvocationTargetException e) {
                if (e.getTargetException() instanceof NelumboException ne) {
                    throw ne;
                }
                if (e.getTargetException() instanceof RuntimeException re) {
                    return unknown(re);
                }
                throw new IllegalArgumentException(e);
            }
        });

    }

    // Native arguments must be values accepted by the reflected parameter. Function-typed nodes also
    // need inference when that parameter is Node itself; otherwise reflection receives an unevaluated call.
    private static Node nativeArgumentToEvaluate(Object argument, Class<?> parameterType) {
        return !(argument instanceof Type) && !(argument instanceof Variable) && argument instanceof Node node
                && (node.type().isFunction() || !parameterType.isInstance(node)
                        || parameterType.equals(Node.class) && node.length() == 0 && hasValueRule(node)) ? node : null;
    }

    private static boolean hasValueRule(Node node) {
        // Only an explicit value rule makes a 0-arity literal open; generic equality rules
        // must not cause ordinary constants to be evaluated again.
        return KnowledgeBase.current().rules().anyMatch(rule -> rule.consequence() instanceof NIs is && is.left().equals(node));
    }

    private NativeArgumentResult evaluateNativeArgument(Node node, Class<?> parameterType, InferContext context) {
        // Literal functors and their equality rules require a literal-typed result variable. Without
        // toLiteral, nested generic calls can find no equality rule and incorrectly remain unknown.
        Variable var = new Variable(List.of(), false, node.type().nonFunction().toLiteral(), "r$" + uniqueId());
        // NIs is the regular function-evaluation route. It supplies the binding while preserving rule
        // inference, cycles and incompleteness, equivalent to explicitly binding the call first.
        NIs is = new NIs(List.of(), node, var);
        InferResult result = is.resolve(context);
        if (result.hasStackOverflow()) {
            return new NativeArgumentResult(NativeArgumentKind.OVERFLOW, null, result);
        }
        if (result.facts().isEmpty()) {
            NativeArgumentKind kind = result.completeFacts() ? NativeArgumentKind.NO_VALUE : NativeArgumentKind.UNDECIDED;
            return new NativeArgumentResult(kind, null, result);
        }
        Predicate fact = result.facts().size() == 1 ? result.facts().findFirst().orElse(null) : null;
        Map<Variable, Object> binding = fact != null ? fact.getBinding(result.predicate()) : null;
        if (binding == null || !(binding.get(var) instanceof Node value) || value.type().isFunction()
                || value.equals(node) || !parameterType.isInstance(value)) {
            // Multiple, missing, function-valued or identical results are no native argument value.
            // Unknown avoids order-dependent selection and re-dispatch of the same unevaluated call.
            return new NativeArgumentResult(NativeArgumentKind.UNDECIDED, null, result);
        }
        return new NativeArgumentResult(NativeArgumentKind.VALUE, value, result);
    }

    private InferResult noNativeArgumentValue(InferResult argument) {
        // Only complete facts prove that no argument value exists. With variables left in this native
        // predicate no falsehood is fully bound; returning one would close it on missing evidence.
        // Absence of a value closes facts, but cannot repair an incomplete falsehood side.
        Set<Predicate> falsehoods = isFullyBound() ? singleton() : Set.of();
        return InferResult.of(this, Set.of(), true, falsehoods,
                !falsehoods.isEmpty() && argument.completeFalsehoods(), argument.cycles(), argument.exceptions());
    }

    private InferResult nativeResult(InferResult result, Predicate evaluatedCall, InferResult argumentResult) {
        if (result.hasStackOverflow()) {
            return result;
        }
        Set<Predicate> facts = Set.of(), falsehoods = Set.of();
        // If other argument values may still exist, the outcome for this one value cannot close either side.
        // In particular, a falsehood for one value is not a falsehood for every possible native call.
        boolean completeFacts = result.completeFacts() && argumentResult.completeFacts();
        boolean completeFalsehoods = result.completeFalsehoods() && argumentResult.completeFacts();
        // Bind against the evaluated call, then restore this original predicate so its function syntax and external
        // variables survive, while the temporary NIs result variable stays local to argument evaluation.
        // A result that cannot be translated back is incomplete evidence, not an absent fact or falsehood;
        // dropping it while retaining completeness would falsely close the corresponding side.
        for (Predicate fact : result.facts()) {
            Map<Variable, Object> binding = fact.getBinding(evaluatedCall);
            if (binding != null) {
                facts = facts.add(setBinding(this, binding));
            } else {
                completeFacts = false;
            }
        }
        for (Predicate falsehood : result.falsehoods()) {
            Map<Variable, Object> binding = falsehood.getBinding(evaluatedCall);
            if (binding != null) {
                falsehoods = falsehoods.add(setBinding(this, binding));
            } else {
                completeFalsehoods = false;
            }
        }
        return InferResult.of(this, facts, completeFacts, falsehoods, completeFalsehoods,
                result.cycles().addAll(argumentResult.cycles()), result.exceptions().addAll(argumentResult.exceptions()));
    }

    public InferResult infer(int nrOfUnbound, InferContext context) {
        Functor functor = functor();
        if (nrOfUnbound > 1 || (nrOfUnbound == 1 && nrOfUnbound >= functor.argTypes().size())
                || (context.shallow() && !isShallow(nrOfUnbound, functor))) {
            return unknown();
        }

        KnowledgeBase knowledgebase = context.knowledgebase();

        InferResult result = knowledgebase.getMemoiz(this);
        if (result != null) {
            return result;
        }

        List<Predicate> stack = context.stack();
        int maxDepth = knowledgebase.getMaxLogicDepth();
        if (stack.size() >= maxDepth) {
            return InferResult.overflow(stack.append(this));
        }

        result = knowledgebase.getFacts(this, context);
        result = fixpoint(context.pushOnStack(this), result);

        if (stack.size() >= maxDepth / 2) {
            List<Predicate> overflow = result.stackOverflow();
            if (overflow != null) {
                if (stack.size() == maxDepth / 2) {
                    result = flatten(result, overflow, context);
                }
                return result;
            }
        }

        checkSingleResult(nrOfUnbound, result);
        knowledgebase.memoization(this, result);

        return result;
    }

    private void checkSingleResult(int nrOfUnbound, InferResult result) {
        Variable unique = unique();
        if (unique != null) {
            if (nrOfUnbound == 1) {
                if (result.facts().size() > 1 || (!result.completeFacts() && result.facts().size() == 1)) {
                    throw new InconsistencyException(result);
                }
            } else {
                Map<Map<Variable, Object>, Predicate> map = Map.of();
                for (Predicate fact : result.facts()) {
                    Map<Variable, Object> rest = fact.getBinding(this).removeKey(unique);
                    if (map.containsKey(rest)) {
                        throw new InconsistencyException(result);
                    } else {
                        map = map.put(rest, fact);
                    }
                }
            }
        }
    }

    public final Variable unique() {
        List<Integer> indexes = functor().unique();
        Variable unique = null;
        for (int i : indexes) {
            if (get(i) instanceof Variable var) {
                if (unique == null) {
                    unique = var;
                } else {
                    unique = null;
                    break;
                }
            }
        }
        return unique;
    }

    protected boolean isShallow(int nrOfUnbound, Functor functor) {
        return false;
    }

    private static InferResult flatten(InferResult result, List<Predicate> overflow, InferContext context) {
        int stackSize = context.stack().size();
        List<Predicate> todo = overflow.sublist(stackSize, overflow.size());
        KnowledgeBase knowledgebase = context.knowledgebase();
        while (!todo.isEmpty()) {
            Predicate predicate = todo.last();
            result = knowledgebase.getFacts(predicate, context);
            result = predicate.fixpoint(context.pushOnStack(predicate), result);
            overflow = result.stackOverflow();
            if (overflow != null) {
                todo = todo.appendList(overflow.sublist(stackSize + 1, overflow.size()));
            } else {
                knowledgebase.memoization(predicate, result);
                todo = todo.removeLast();
            }
        }
        return result;
    }

    private InferResult fixpoint(InferContext context, InferResult previousResult) {
        InferResult nextResult,
                cycleResult = InferResult.cycle(previousResult.facts(), previousResult.falsehoods(), this, singleton());
        do {
            context.knowledgebase().memoization(this, cycleResult);
            nextResult = inferRules(context, previousResult);
            if (nextResult.hasStackOverflow() || nextResult.cycles().isEmpty()) {
                return nextResult;
            }
            if (nextResult.equals(previousResult)) {
                return InferResult.of(this, nextResult.facts(), nextResult.completeFacts(), //
                        nextResult.falsehoods(), nextResult.completeFalsehoods(), //
                        Set.of(), nextResult.exceptions());
            } else {
                previousResult = nextResult;
                cycleResult = nextResult;
            }
        } while (true);
    }

    private InferResult inferRules(InferContext context, InferResult result) {
        KnowledgeBase knowledgebase = context.knowledgebase();
        if (knowledgebase.isPastDeadline()) {
            throw new NelumboTimeoutException();
        }
        Set<Rule> rules = knowledgebase.getRules(this);
        for (Rule rule : knowledgebase.isReverseOrder() ? rules.reverse()
                : knowledgebase.isRandomOrder() ? rules.random() : rules) {
            InferResult ruleResult = rule.infer(this, context);
            if (ruleResult != null) {
                if (ruleResult.hasStackOverflow()) {
                    return ruleResult;
                }
                result = result.biimply(ruleResult);
            }
        }
        return result;
    }

    public Predicate replaveVars(Map<String, Variable> map) {
        try {
            return (Predicate) replace(from -> (from instanceof Variable || from instanceof BooleanVariable)
                    && map.get(from.toString()) instanceof Node to ? to : from);
        } catch (ParseException e) {
            return null;
        }
    }

    @Override
    public Predicate setTypeArgs(Map<Variable, Type> typeArgs) {
        return (Predicate) super.setTypeArgs(typeArgs);
    }

    protected final InferResult incompleteResult() {
        return CURRENT_CONTEXT.get().incompleteResult(this);
    }

    protected final boolean hasIncompleteResult() {
        return CURRENT_CONTEXT.get().hasIncompleteResult();
    }

    @Override
    public Predicate castFrom(Node from) {
        return (Predicate) super.castFrom(from);
    }

}
