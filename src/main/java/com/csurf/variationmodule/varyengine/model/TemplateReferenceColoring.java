package com.csurf.variationmodule.varyengine.model;

import com.csurf.ostwald.domainmonotri.model.ColorPtOstDot;
import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.templatecore.model.DrawObj;
import com.csurf.templatecore.model.Template;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


/**
 * A saved Template instance's palette as a {@link ReferenceColoring}
 * (baseline D2 adapter): drawObj ids are the Template's drawObj order
 * (1-based); {@code ostDot} returns the drawObj's current color.
 *
 * <p>{@code ag} and {@code hue} are <b>undefined</b> on a Template
 * palette — the user's assumption is that an AG/hue read against a
 * frozen drawObj is not meaningful for the species that consume this
 * member (the analyzer works on the hue pattern, not per-drawObj AGs).
 */
public final class TemplateReferenceColoring implements ReferenceColoring {

    private final List<ColorPtOstDot> colors;   // index 0 = drawObj 1

    public TemplateReferenceColoring(Template template) {
        List<ColorPtOstDot> extracted = new ArrayList<>();
        for (DrawObj drawObj : template.getAllDrawObjs()) {
            extracted.add(drawObj.getCurrentColor());
        } // end FOR
        this.colors = List.copyOf(extracted);
    } // end constructor

    @Override
    public Optional<Integer> ag(int shape) {
        return Optional.empty();   // undefined on a Template palette
    } // end method ag

    @Override
    public Optional<HueNumGUI> hue(int shape) {
        return Optional.empty();   // undefined on a Template palette
    } // end method hue

    @Override
    public Optional<ColorPtOstDot> ostDot(int shape) {
        return (shape >= 1 && shape <= colors.size())
                ? Optional.of(colors.get(shape - 1))
                : Optional.empty();
    } // end method ostDot

} // end class TemplateReferenceColoring
