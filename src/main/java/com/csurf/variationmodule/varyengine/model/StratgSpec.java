package com.csurf.variationmodule.varyengine.model;

import java.util.*;


/**
 * A serializable Stratg descriptor, per DesignPlan §3.1: a {@link StratgType}
 * plus a named-parameter map in which each declared param is either bound or open.
 *
 * Validation is requiredness-only (light schema): {@link #isFullySpecified()} is
 * {@code required ⊆ bound keys}. Binding an undeclared param, or a value whose
 * Java type mismatches the param's {@link ParamKind}, fails fast.
 *
 * v1 param values: Numbers (Integer for INT/TABLE_KEY, Double for DOUBLE),
 * Strings (NAMED_KEY — a canonical name into a named catalog),
 * immutable {@code Set<Integer>}s (SHAPE_SET — a set of 1-based shape IDs),
 * immutable {@link AGAbstractPattern}s (AG_ABSTRACT_PATTERN — bound by value),
 * {@link InputRole} constants (INPUTS_MEMBER),
 * immutable {@link AnchorHueSet}s (ANCHOR_HUE_SET), and
 * immutable {@code List<Spread>}s (SPREAD_SET — exactly four, AG1..AG4).
 * All bound values are immutable — see {@link #copyForCooking()}.
 */
public class StratgSpec {

    private final StratgType stratgType;
    private final Map<StratgParam, Object> boundParams = new EnumMap<>(StratgParam.class);

    public StratgSpec(StratgType stratgType) {
        this.stratgType = Objects.requireNonNull(stratgType, "stratgType");
    } // end constructor

    public StratgType getStratgType() {
        return stratgType;
    } // end method getStratgType

    /** Unmodifiable view of the bound parameters (open params are absent). */
    public Map<StratgParam, Object> getBoundParams() {
        return Collections.unmodifiableMap(boundParams);
    } // end method getBoundParams

    public Set<StratgParam> getBoundParamKeys() {
        return Collections.unmodifiableSet(boundParams.keySet());
    } // end method getBoundParamKeys

    public boolean isBound(StratgParam param) {
        return boundParams.containsKey(param);
    } // end method isBound

    /** Cook output contract: every required param is bound. */
    public boolean isFullySpecified() {
        return boundParams.keySet().containsAll(stratgType.getRequiredParams());
    } // end method isFullySpecified

    public Object getParam(StratgParam param) {
        return boundParams.get(param);
    } // end method getParam

    public int getIntParam(StratgParam param) {
        return ((Number) requireBound(param)).intValue();
    } // end method getIntParam

    public double getDoubleParam(StratgParam param) {
        return ((Number) requireBound(param)).doubleValue();
    } // end method getDoubleParam

    public String getStringParam(StratgParam param) {
        return (String) requireBound(param);
    } // end method getStringParam

    /** Reads a bound SHAPE_SET param — the stored set is already unmodifiable. */
    @SuppressWarnings("unchecked")
    public Set<Integer> getIntSetParam(StratgParam param) {
        return (Set<Integer>) requireBound(param);
    } // end method getIntSetParam

    /**
     * Binds an int param (INT or TABLE_KEY kind). Returns this for chaining.
     * The cook binds open params; binding over a bound key replaces the value.
     */
    public StratgSpec bind(StratgParam param, int value) {
        checkDeclared(param);
        if (param.getKind() == ParamKind.DOUBLE) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a DOUBLE param on " + stratgType.getExternalId());
        } // end IF
        boundParams.put(param, value);
        return this;
    } // end method bind

    /** Binds a double param (DOUBLE kind). Returns this for chaining. */
    public StratgSpec bind(StratgParam param, double value) {
        checkDeclared(param);
        if (param.getKind() != ParamKind.DOUBLE) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a " + param.getKind()
                            + " param on " + stratgType.getExternalId());
        } // end IF
        boundParams.put(param, value);
        return this;
    } // end method bind

    /** Binds a String param (NAMED_KEY kind). Returns this for chaining. */
    public StratgSpec bind(StratgParam param, String value) {
        checkDeclared(param);
        if (param.getKind() != ParamKind.NAMED_KEY) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a " + param.getKind()
                            + " param on " + stratgType.getExternalId());
        } // end IF
        boundParams.put(param, Objects.requireNonNull(value, "value"));
        return this;
    } // end method bind

    /**
     * Binds a shape-set param (SHAPE_SET kind) — e.g. {@code FROZEN_SHAPES},
     * an explicit set of 1-based shape IDs. Stores an immutable copy so the
     * bound-value immutability contract holds. Returns this for chaining.
     */
    public StratgSpec bind(StratgParam param, Set<Integer> value) {
        checkDeclared(param);
        if (param.getKind() != ParamKind.SHAPE_SET) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a " + param.getKind()
                            + " param on " + stratgType.getExternalId());
        } // end IF
        boundParams.put(param, Set.copyOf(Objects.requireNonNull(value, param.getExternalName())));
        return this;
    } // end method bind

    /**
     * Binds an {@link AGAbstractPattern} param (AG_ABSTRACT_PATTERN kind) by value; the class is
     * immutable, so the bound-value immutability contract holds. Returns this for chaining.
     */
    public StratgSpec bind(StratgParam param, AGAbstractPattern value) {
        checkDeclared(param);
        if (param.getKind() != ParamKind.AG_ABSTRACT_PATTERN) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a " + param.getKind()
                            + " param on " + stratgType.getExternalId());
        } // end IF
        boundParams.put(param, Objects.requireNonNull(value, param.getExternalName()));
        return this;
    } // end method bind

    /** Reads a bound AG_ABSTRACT_PATTERN param. */
    public AGAbstractPattern getAbstractPatternParam(StratgParam param) {
        return (AGAbstractPattern) requireBound(param);
    } // end method getAbstractPatternParam

    /**
     * Binds an {@link AnchorHueSet} param (ANCHOR_HUE_SET kind) by value; the class is
     * immutable, so the bound-value immutability contract holds. Returns this for chaining.
     */
    public StratgSpec bind(StratgParam param, AnchorHueSet value) {
        checkDeclared(param);
        if (param.getKind() != ParamKind.ANCHOR_HUE_SET) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a " + param.getKind()
                            + " param on " + stratgType.getExternalId());
        } // end IF
        boundParams.put(param, Objects.requireNonNull(value, param.getExternalName()));
        return this;
    } // end method bind

    /** Reads a bound ANCHOR_HUE_SET param. */
    public AnchorHueSet getAnchorHueSetParam(StratgParam param) {
        return (AnchorHueSet) requireBound(param);
    } // end method getAnchorHueSetParam

    /**
     * Binds a {@code List<Spread>} param (SPREAD_SET kind): exactly four non-null
     * {@link Spread}s in AG1..AG4 order — validated at bind (fail fast beats a
     * row-run failure). Stores {@code List.copyOf} so the bound-value
     * immutability contract holds. Returns this for chaining.
     */
    public StratgSpec bind(StratgParam param, List<Spread> value) {
        checkDeclared(param);
        if (param.getKind() != ParamKind.SPREAD_SET) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a " + param.getKind()
                            + " param on " + stratgType.getExternalId());
        } // end IF
        Objects.requireNonNull(value, param.getExternalName());
        if (value.size() != 4) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " must have exactly 4 spreads (AG1..AG4); got "
                            + value.size());
        } // end IF
        for (int i = 0; i < value.size(); i++) {
            Objects.requireNonNull(value.get(i), param.getExternalName() + "[" + i + "]");
        } // end FOR
        boundParams.put(param, List.copyOf(value));
        return this;
    } // end method bind

    /** Reads a bound SPREAD_SET param — the stored list is already unmodifiable. */
    @SuppressWarnings("unchecked")
    public List<Spread> getSpreadsParam(StratgParam param) {
        return (List<Spread>) requireBound(param);
    } // end method getSpreadsParam

    /**
     * Binds an {@link InputRole} param (INPUTS_MEMBER kind) — e.g.
     * {@code FREEZE_REFERENCE}, naming which per-cycle {@code Inputs}
     * member the stratg reads. Enum constants are immutable, so the
     * bound-value immutability contract holds. Returns this for chaining.
     */
    public StratgSpec bind(StratgParam param, InputRole value) {
        checkDeclared(param);
        if (param.getKind() != ParamKind.INPUTS_MEMBER) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is a " + param.getKind()
                            + " param on " + stratgType.getExternalId());
        } // end IF
        boundParams.put(param, Objects.requireNonNull(value, param.getExternalName()));
        return this;
    } // end method bind

    /** Reads a bound INPUTS_MEMBER param. */
    public InputRole getInputRoleParam(StratgParam param) {
        return (InputRole) requireBound(param);
    } // end method getInputRoleParam

    /**
     * Deep-enough copy for cooking: bound param values are immutable
     * (Numbers, Strings, and {@code Set.copyOf} shape sets), so a new map
     * over the same values is a safe copy.
     */
    public StratgSpec copyForCooking() {
        StratgSpec copy = new StratgSpec(stratgType);
        copy.boundParams.putAll(this.boundParams);
        return copy;
    } // end method copyForCooking

    private void checkDeclared(StratgParam param) {
        if (!stratgType.declares(param)) {
            throw new IllegalArgumentException(
                    param.getExternalName() + " is not a declared param of "
                            + stratgType.getExternalId() + " (" + stratgType + ")");
        } // end IF
    } // end method checkDeclared

    private Object requireBound(StratgParam param) {
        Object value = boundParams.get(param);
        if (value == null) {
            throw new IllegalStateException(
                    param.getExternalName() + " is open on " + stratgType.getExternalId()
                            + " spec — read only after isFullySpecified()");
        } // end IF
        return value;
    } // end method requireBound

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } // end IF
        if (!(o instanceof StratgSpec)) {
            return false;
        } // end IF
        StratgSpec other = (StratgSpec) o;
        return stratgType == other.stratgType
                && boundParams.equals(other.boundParams);
    } // end method equals

    @Override
    public int hashCode() {
        return Objects.hash(stratgType, boundParams);
    } // end method hashCode

    @Override
    public String toString() {
        return stratgType.getExternalId() + boundParams;
    } // end method toString

} // end class StratgSpec
