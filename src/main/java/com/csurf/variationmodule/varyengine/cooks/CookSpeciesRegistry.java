package com.csurf.variationmodule.varyengine.cooks;

import com.csurf.variationmodule.varyengine.model.VariationGoal;
import com.csurf.variationmodule.varyengine.model.VariationGoalCatalog;


/**
 * The species registration site (the single extension point): building
 * the standard catalog is the one place a new species cook gets wired
 * in. Keeping registration in the cooks package preserves the
 * dependency direction — {@code varyengine.model} never names a
 * concrete species.
 */
public final class CookSpeciesRegistry {

    private CookSpeciesRegistry() {
    } // end private constructor

    /** The standard catalog with all implemented species registered. */
    public static VariationGoalCatalog standard() {
        VariationGoalCatalog catalog = new VariationGoalCatalog();
        catalog.register(new VariationGoalCatalog.Entry(
                VariationGoal.FROZEN_SHAPES_QUADRATIC_VARIETY,
                "FrozenShapes — Quadratic Variety",
                "FrozenShapes",
                new FrozenShapesCookQuadraticVariety()));
        catalog.register(new VariationGoalCatalog.Entry(
                VariationGoal.FROZEN_SHAPES_TUNEUP,
                "FrozenShapes — TuneUp",
                "FrozenShapes",
                new FrozenShapesCookTuneUp()));
        catalog.register(new VariationGoalCatalog.Entry(
                VariationGoal.FROZEN_SHAPES_CLOSE_SATUR,
                "FrozenShapes — Close-Saturation Variety",
                "FrozenShapes",
                new FrozenShapesCookCloseSatur()));
        return catalog;
    } // end method standard

} // end class CookSpeciesRegistry
