package com.csurf.variationmodule.varyengine.model;

import com.csurf.ostwald.domainmonotri.model.ColorPtOstDot;
import com.csurf.ostwald.domainmonotri.model.HueNumGUI;

import java.util.Optional;


/**
 * The reference-coloring contract (baseline D2): a read-only coloring
 * readable per drawObj id, supplyable to a row as an {@code Inputs}
 * member or produced by a cook as a {@code producedColorings} value
 * (D-COOK-14). Implementations: {@link VariationResult} (in-cycle
 * results, e.g. the bootstrap base) and {@code TemplateReferenceColoring}
 * (a saved Template instance's palette).
 *
 * <p>This is a member <b>type</b> under the "input color-schematic"
 * umbrella — not every {@code Inputs} member is a ReferenceColoring
 * (a RelationMatrix member, a {@code PaletteArray} member, are not;
 * D-COOK-15).
 */
public interface ReferenceColoring {

    /** The coloring's AG assignment for a drawObj — empty when undefined (e.g. a Template palette). */
    Optional<Integer> ag(int shape);

    /** The coloring's decided hue for a drawObj — empty when undefined. */
    Optional<HueNumGUI> hue(int shape);

    /** The coloring's effective color for a drawObj — the channel frozen reads reinstate. */
    Optional<ColorPtOstDot> ostDot(int shape);

} // end interface ReferenceColoring
