package pkgVariationModule;

import com.csurf.core.ApplicationMediator;
import com.csurf.ostwald.domainmonotri.model.ColorPtOstDot;
import com.csurf.templatecore.model.Template;
import com.csurf.templatecore.storage.TemplateStorage;
import com.csurf.templatecore.storage.config.StorageConfig;
import com.csurf.variationmodule.model.RelationMatrix;
import com.csurf.variationmodule.model.SmartPic;
import com.csurf.variationmodule.model.SmartPicFactory;
import com.csurf.variationmodule.varyengine.controller.VariationPaletteExtractor;
import com.csurf.variationmodule.varyengine.cooks.FrozenShapesCookTuneUp;
import com.csurf.variationmodule.varyengine.model.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;


/**
 * FrozenShapesCookTuneUp end-to-end (Phase 5): the palette-based,
 * no-bootstrap species — every row, including the congruity row,
 * freezes its frozen drawObjs against the loaded
 * {@code TEMPLATE_PALETTE} member. Exercises the full funnel: dialog
 * spec → desk bag (RELATION_MATRIX) → dispatcher boundary check →
 * INDEPENDENT_FREEZE cycle spec → boundary Template load → driver
 * verification → engine FREEZE_REFERENCE resolution.
 */
class TuneUpCycleTest {

    private static final String TEMPLATE_NAME = "heroEye111726purplsFewBrwns-v1wAGs";
    private static final String AGPREFS_NAME = "authored-defaults-v1.json";

    private static final AGAbstractPattern ABSTRACT_PATTERN = new AGAbstractPattern(0, 2, 4, 6);
    private static final int FIRST_ANCHOR_HUE = 10;       // user-facing 1-36 (594 param)
    private static final Set<Integer> FROZEN = Set.of(2, 6, 9);


    @Test
    void tuneUp_frozenDrawObjsKeepTemplatePaletteColors_everyRowIncludingCongruity() {
        TemplateStorage storage = new TemplateStorage(new ApplicationMediator());
        Template template = storage.loadTemplate(TEMPLATE_NAME);
        SmartPic smartPic = new SmartPicFactory().createSmartPic(
                template, StorageConfig.getAgPrefsPath().resolve(AGPREFS_NAME), "test-smartpic");
        RMatrixFacts rMatrixFacts = new SmartPicRMatrixFacts(smartPic);

        // the desk bag: TuneUp's declared required cook input (D-COOK-10)
        CookSpeciesInputs desk = CookSpeciesInputs.empty()
                .withMember(InputRole.RELATION_MATRIX, new RelationMatrix(smartPic));

        List<VariationResult> results = VariationPaletteExtractor.runCleanCycle(
                FrozenShapesCookTuneUp.dialogSpec(ABSTRACT_PATTERN, FIRST_ANCHOR_HUE, FROZEN, TEMPLATE_NAME),
                desk, rMatrixFacts);

        Assertions.assertEquals(VariationConstants.STANDARD_VARIATION_COUNT, results.size());

        for (int v = 0; v < results.size(); v++) {
            VariationResult result = results.get(v);
            // INDEPENDENT_FREEZE — even the congruity row (slot 1) carries the frozen set
            Assertions.assertEquals(FROZEN, result.frozenShapes(),
                    "row " + (v + 1) + " frozen set (slot 1 = congruity row, freezes like all rows)");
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
    void tuneUp_dispatchFailsWithoutRelationMatrixInDesk() {
        // the desk bag understocked: TuneUp declares RELATION_MATRIX required — the
        // dispatcher's boundary check must fail before cook() runs
        Assertions.assertThrows(IllegalStateException.class,
                () -> VariationPaletteExtractor.runCleanCycle(
                        FrozenShapesCookTuneUp.dialogSpec(ABSTRACT_PATTERN, FIRST_ANCHOR_HUE,
                                FROZEN, TEMPLATE_NAME),
                        CookSpeciesInputs.empty(),
                        AuthoredRMatrixFactsTable.instance()));
    }


    /** Ostwald location: user-facing hue + fill order — the "same color" contract. */
    private static String loc(ColorPtOstDot dot) {
        return dot.getHueNumGUI().getUserFacingHueNum() + ":" + dot.getFillOrderNum();
    }

} // end class TuneUpCycleTest
