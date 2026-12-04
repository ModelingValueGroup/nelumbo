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

import org.modelingvalue.collections.Map;
import org.modelingvalue.collections.Set;
import org.modelingvalue.nelumbo.Node;
import org.modelingvalue.nelumbo.NodeInfo;
import org.modelingvalue.nelumbo.lang.Type;
import org.modelingvalue.nelumbo.lang.Variable;

public abstract class Quantifier extends CompoundPredicate {

    @Serial
    private static final long serialVersionUID = -4838100281214165385L;

    protected Quantifier(NodeInfo nodeInfo, Object... args) {
        super(nodeInfo, args);
    }

    public final Predicate predicate() {
        return getVal(0, 1);
    }

    public final Lambda lambda() {
        return (Lambda) get(0);
    }

    @Override
    public InferResult infer(int nrOfUnbound, InferContext context) {
        return context.shallow() ? unknown() : resolve(context.toDeep());
    }

    @Override
    public final InferResult resolve(InferContext context) {
        Predicate declaration = predicate();
        Predicate predicate = this instanceof ExistentialQuantifier ? bindKnownLocals(declaration, context) : declaration;
        InferResult predResult = predicate.resolve(context);
        if (predResult.hasStackOverflow()) {
            return predResult;
        }
        // Substitution can canonicalize collections before all locals are ground. Facts still
        // belong to the original body, not to the differently ordered evaluation shape.
        predResult = predicate != declaration ? predResult.predicate(declaration) : predResult;
        if (predResult.isUnknownWithPossibleCyclesOrExceptions()) {
            return InferResult.of(this, Set.of(), false, Set.of(), false, predResult.cycles(), predResult.exceptions());
        }
        return resolve(context, predResult);
    }

    // Only existential locals are witnesses that may be substituted. Universal variables range
    // over all values, and non-local variables belong to the caller's remaining search space.
    // Grounding these witnesses first prevents recursive relations from memoizing open keys.
    private Predicate bindKnownLocals(Predicate predicate, InferContext context) {
        Set<Variable> localVars = lambda().localVars().asSet();
        for (int i = 0; i < localVars.size(); i++) {
            Predicate bound = bindKnownLocal(predicate, predicate, localVars, context);
            if (bound == null) {
                break;
            }
            predicate = bound;
        }
        return predicate;
    }

    private static Predicate bindKnownLocal(Predicate root, Predicate predicate, Set<Variable> localVars,
            InferContext context) {
        if (predicate instanceof NIs is && predicate.nrOfUnbound() == 1 && isDirectlyEvaluable(is)) {
            InferResult result = predicate.infer(context);
            Map<Variable, Object> binding = singleLocalFactBinding(result, localVars);
            if (binding != null) {
                Predicate bound = root.setBinding(root, binding);
                return bound.equals(root) ? null : bound;
            }
        } else if (predicate instanceof And and) {
            Predicate bound = bindKnownLocal(root, and.predicate1(), localVars, context);
            return bound != null ? bound : bindKnownLocal(root, and.predicate2(), localVars, context);
        }
        return null;
    }

    // One result branch with one complete fact and no falsehoods identifies one witness. Multiple
    // branches/facts or incomplete facts leave alternatives; falsehoods belong to other branches.
    // completeFalsehoods is unnecessary: a native factCI has no other true witness;
    // its absent, incomplete falsehood side cannot add one.
    static Map<Variable, Object> singleLocalFactBinding(InferResult result, Set<Variable> localVars) {
        if (!result.hasStackOverflow() && result.resultSet().size() == 1 && result.completeFacts()
                && result.allFacts().size() == 1 && result.allFalsehoods().isEmpty()) {
            Map<Variable, Object> binding = result.allFacts().findFirst().orElseThrow().getBinding(result.predicate())
                    .removeAll(e -> !localVars.contains(e.getKey())
                            || e.getValue() instanceof Variable || e.getValue() instanceof Type);
            return binding.isEmpty() ? null : binding;
        }
        return null;
    }

    // Closed literals and native calls need no user recursion. User-defined calls and open values
    // stay in normal inference, which owns stack-overflow and open-value handling. Rejected results
    // are recomputed there, so their cycles and exceptions survive instead of becoming a binding.
    private static boolean isDirectlyEvaluable(NIs is) {
        Node value;
        if (is.left() instanceof Variable && !(is.right() instanceof Variable)) {
            value = is.right();
        } else if (is.right() instanceof Variable && !(is.left() instanceof Variable)) {
            value = is.left();
        } else {
            return false;
        }
        return !value.hasOpenPart() && (Type.LITERAL.isAssignableFrom(value.type())
                || value.functor() != null && value.functor().method() != null);
    }

    protected abstract InferResult resolve(InferContext context, InferResult predResult);

}
