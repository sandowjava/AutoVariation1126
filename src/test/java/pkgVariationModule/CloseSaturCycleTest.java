package pkgVariationModule;

import com.csurf.core.ApplicationMediator;
import com.csurf.ostwald.domainmonotri.model.ColorPtOstDot;
import com.csurf.ostwald.domainmonotri.model.HueNumGUI;
import com.csurf.ostwald.domainmonotri.model.MonotriBook;
import com.csurf.templatecore.model.Template;
import com.csurf.templatecore.storage.TemplateStorage;
import com.csurf.templatecore.storage.config.StorageConfig;
import com.csurf.variationmodule.model.SmartPic;
import com.csurf.variationmodule.model.SmartPicFactory;
import com.csurf.variationmodule.varyengine.controller.VariationPaletteExtractor;
import com.csurf.variationmodule.varyengine.cooks.FrozenShapesCookCloseSatur;
import com.csurf.variationmodule.varyengine.model.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;


/**
 * FrozenShapesCookCloseSatur end-to-end: the Quadratic-lineage species
 * that picks each drawObj's ostDot by <b>nearest absolute saturation</b>
 * to the Template palette (stratg 256, {@code SATURATION_REFERENCE →
 * TEMPLATE_PALETTE}) and freezes <b>every</b> row — including row 1 —
 * against the Template palette (INDEPENDENT_FREEZE; no bootstrap base).
 *
 * <p>Exercises the full funnel: dialog spec → dispatcher boundary check
 * → INDEPENDENT_FREEZE cycle spec → boundary Template load → driver
 * verification → engine 256 + FREEZE_REFERENCE resolution.
 */
class CloseSaturCycleTest {

    private static final String TEMPLATE_NAME = "heroEye111726purplsFewBrwns-v1wAGs";
    private static final String AGPREFS_NAME = "authored-defaults-v1.json";
    private static final String HUE_SET = "04-05-02-07-legacyTableRowNum1";

    private static final Set<Integer> FROZEN = Set.of(2, 6, 9);


    @Test
    void closeSatur_frozenDrawObjsKeepTemplatePaletteColors_allRowsIncludingRow1() {
        TemplateStorage storage = new TemplateStorage(new ApplicationMediator());
        Template template = storage.loadTemplate(TEMPLATE_NAME);
        SmartPic smartPic = new SmartPicFactory().createSmartPic(
                template, StorageConfig.getAgPrefsPath().resolve(AGPREFS_NAME), "test-smartpic");
        RMatrixFacts rMatrixFacts = new SmartPicRMatrixFacts(smartPic);

        List<VariationResult> results = VariationPaletteExtractor.runCleanCycle(
                FrozenShapesCookCloseSatur.dialogSpec(HUE_SET, FROZEN, TEMPLATE_NAME),
                CookSpeciesInputs.empty(), rMatrixFacts);

        Assertions.assertEquals(VariationConstants.STANDARD_VARIATION_COUNT, results.size());

        for (int v = 0; v < results.size(); v++) {
            VariationResult result = results.get(v);
            // INDEPENDENT_FREEZE — even row 1 (slot 0) carries the frozen set
            Assertions.assertEquals(FROZEN, result.frozenShapes(),
                    "row " + (v + 1) + " frozen set (slot 0 = row 1, freezes like all rows)");
            for (int shape : FROZEN) {
                // frozen effective color = the Template palette's color, not this row's decided one
                Assertions.assertEquals(
                        loc(template.getAllDrawObjs().get(shape - 1).getCurrentColor()),
                        loc(result.ostDot(shape).get()),
                        "row " + (v + 1) + " frozen drawObj " + shape + " keeps the Template palette");
            } // end FOR shape
            // non-frozen drawObjs still get a full decided coloring
            Assertions.assertEquals(rMatrixFacts.numShapes(), result.effectiveColors().size(),
                    "row " + (v + 1) + " effective colors complete");
        } // end FOR row
    }


    @Test
    void closeSatur_picksNearestSaturationCandidateWithinValueRange() {
        TemplateStorage storage = new TemplateStorage(new ApplicationMediator());
        Template template = storage.loadTemplate(TEMPLATE_NAME);
        SmartPic smartPic = new SmartPicFactory().createSmartPic(
                template, StorageConfig.getAgPrefsPath().resolve(AGPREFS_NAME), "test-smartpic");
        RMatrixFacts rMatrixFacts = new SmartPicRMatrixFacts(smartPic);

        List<VariationResult> results = VariationPaletteExtractor.runCleanCycle(
                FrozenShapesCookCloseSatur.dialogSpec(HUE_SET, FROZEN, TEMPLATE_NAME),
                CookSpeciesInputs.empty(), rMatrixFacts);

        // recompute the two-step pick independently: same candidate window as 255,
        // then argmin |absSaturation − Template palette saturation|, first on ties
        for (int v = 0; v < results.size(); v++) {
            VariationResult result = results.get(v);
            for (int shape = 1; shape <= rMatrixFacts.numShapes(); shape++) {
                if (FROZEN.contains(shape)) {
                    continue;   // effective color is the palette's — the pick is shadowed
                } // end IF
                Optional<HueNumGUI> hue = result.hue(shape);
                if (hue.isEmpty()) {
                    continue;   // UNDECIDED hue → 256 skipped it (255 parity)
                } // end IF

                double saturTarget = template.getAllDrawObjs().get(shape - 1)
                        .getCurrentColor().getAbsColorSaturation();
                List<ColorPtOstDot> candidates = MonotriBook.getInstance()
                        .getOstDotsByValueRange(hue.get(), rMatrixFacts.valueTarget(shape),
                                VariationConstants.VALUE_RANGE);
                Assertions.assertFalse(candidates.isEmpty(),
                        "row " + (v + 1) + " shape " + shape + " should have candidates");

                ColorPtOstDot expected = candidates.get(0);
                double bestDist = Math.abs(expected.getAbsColorSaturation() - saturTarget);
                for (int i = 1; i < candidates.size(); i++) {
                    double dist = Math.abs(candidates.get(i).getAbsColorSaturation() - saturTarget);
                    if (dist < bestDist) {
                        expected = candidates.get(i);
                        bestDist = dist;
                    } // end IF
                } // end FOR

                Assertions.assertEquals(loc(expected), loc(result.ostDot(shape).get()),
                        "row " + (v + 1) + " shape " + shape
                                + " — 256 should pick the nearest-saturation candidate");
            } // end FOR shape
        } // end FOR row
    }


    /** Ostwald location: user-facing hue + fill order — the "same color" contract. */
    private static String loc(ColorPtOstDot dot) {
        return dot.getHueNumGUI().getUserFacingHueNum() + ":" + dot.getFillOrderNum();
    }

} // end class CloseSaturCycleTest
