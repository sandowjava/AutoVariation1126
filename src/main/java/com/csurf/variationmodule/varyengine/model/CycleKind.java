package com.csurf.variationmodule.varyengine.model;


/**
 * The declared cycle contract carried by {@code VariationCycleSpec} —
 * replaces driver-side content-sniffing with an explicit kind the driver
 * dispatches on and verifies coherence against (baseline design:
 * {@code VariationCycleSpec{CycleKind kind, 12 rows, requiredInputs,
 * producedColorings}}).
 */
public enum CycleKind {

    /**
     * FrozenShapes-style cycle: row 1 is the bootstrap row (no base
     * consumed, no freeze stratg); its result becomes the shared base,
     * restocked into the pantry for rows 2–12, each of which carries a
     * freeze stratg.
     */
    BOOTSTRAP_THEN_FREEZE,

    /**
     * AGPattern-style cycle: rows are self-contained — no base is produced
     * or consumed and no freeze stratg rides any row.
     */
    INDEPENDENT,

    /**
     * Independent rows that still carry a freeze stratg (e.g., a
     * palette-based frozen-drawObj species with no bootstrap base).
     */
    INDEPENDENT_FREEZE

} // end enum CycleKind
