package com.csurf.variationmodule.controller;

import com.csurf.core.ApplicationMediator;
import com.csurf.core.NameRegistry;
import com.csurf.ostwald.domainmonotri.model.ColorPtOstDot;
import com.csurf.templatecore.model.DrawObj;
import com.csurf.templatecore.model.PaletteWName;
import com.csurf.templatecore.model.Template;
import com.csurf.templatecore.storage.TemplateStorage;
import com.csurf.templatecore.storage.TemplateStorageException;
import com.csurf.templatecore.storage.config.StorageConfig;
import com.csurf.templatecore.view.TemplateWorkFrame;
import com.csurf.variationmodule.model.SmartPic;
import com.csurf.variationmodule.model.SmartPicContext;
import com.csurf.variationmodule.model.TemplateVariationsResult;
import com.csurf.variationmodule.varyengine.controller.PalettesThe12Variations;
import com.csurf.variationmodule.varyengine.controller.VariationPaletteExtractor;
import com.csurf.variationmodule.varyengine.cooks.CookInputsMaterializer;
import com.csurf.variationmodule.varyengine.cooks.FrozenShapesCookCloseSatur;
import com.csurf.variationmodule.varyengine.cooks.FrozenShapesCookQuadraticVariety;
import com.csurf.variationmodule.varyengine.model.AGHuePatterns;
import com.csurf.variationmodule.varyengine.model.BroadCategorySpec;
import com.csurf.variationmodule.varyengine.model.FrozenSets;
import com.csurf.variationmodule.varyengine.model.RMatrixFacts;
import com.csurf.variationmodule.varyengine.model.SmartPicRMatrixFacts;
import com.csurf.variationmodule.varyengine.model.VariationGoal;
import com.csurf.variationmodule.varyengine.model.VariationResult;
import com.csurf.variationmodule.view.AGHuePatternSaveDialog;
import com.csurf.variationmodule.view.SmartPicAGCtrsFrozenSetFrame;
import com.csurf.variationmodule.view.SmartPicTopUIFrame;
import com.csurf.variationmodule.view.TemplateDrawObjListFrame;
import com.csurf.variationmodule.view.UserSelectFrozenFrame;
import com.csurf.variationmodule.view.VariationDisplayFrame;

import javax.swing.*;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Session controller for one SmartPic usage session: owns the
 * {@link SmartPicContext} — the SmartPic ↔ currentTemplate pairing and
 * the session's usage state — and all usage actions behind
 * {@link SmartPicTopUIFrame}.
 *
 * <p>Spawned by {@link CreateSmartPicController#createSmartPic()} at the
 * moment a SmartPic is created. There is NO ongoing linkage to the
 * creation controller or frame: this controller never references its
 * creator, and closing the CreateSmartPicFrame does not affect this
 * session. Multiple usage sessions may be open simultaneously.
 *
 * <p>The session pins its own currentTemplate object (in the context) —
 * a later Template re-selection in the creation window cannot disturb it.
 */
public class SmartPicTopUIController implements SmartPicTopUIFrame.Actions {

    private static final Logger LOG = Logger.getLogger(SmartPicTopUIController.class.getName());

    /** Initial selections for the run-parameters dialog and the info frame. */
    private static final String DEFAULT_AGHUE_PATTERN = "13-10-06-08-legacyTableRowNum18";
    private static final int DEFAULT_FROZEN_SET = 4;

    /**
     * frozenSet sentinel meaning "the run used the user-selected set":
     * {@link RunParams} and the context's lastFrozenSet carry it whenever
     * the user-selected set is the frozen-set key (exactly-one-of,
     * mirroring the engine's frozenSet/frozenShapes XOR).
     */
    private static final int USER_FROZEN = -1;

    /**
     * Shared registry of open usage sessions keyed by SmartPic name — the
     * single namespace enforcing unique session names app-wide (sessions
     * outlive and cross CreateSmartPicController instances, so the
     * registry cannot live there). A session's name is leased at
     * construction and released when its SmartPicTopUIFrame closes.
     */
    private static final NameRegistry<SmartPicTopUIController> OPEN_SESSIONS =
            new NameRegistry<>();

    /**
     * True if a SmartPic usage session named {@code name} is currently
     * open. The creation controller checks this before creating so it can
     * prompt for a different name instead of colliding.
     */
    public static boolean isNameInUse(String name) {
        return OPEN_SESSIONS.isNameInUse(name);
    }

    private final ApplicationMediator mediator;
    private final TemplateStorage storage;
    private final SmartPicTopUIFrame frame;

    /**
     * The reified session composition (D-CTX): SmartPic ↔ currentTemplate
     * pairing, RelationMatrix in effect, frozen selection, and last-run
     * parameters. Also the materializer's supplier of cook inputs.
     */
    private final SmartPicContext context;

    /**
     * The selected species for the next run — a varyengine-typed value,
     * so it stays on the controller (the package direction forbids
     * variationmodule.model → varyengine). The species chooser sets it;
     * defaults to the one species with a working dialog today.
     */
    private VariationGoal variationGoalId = VariationGoal.FROZEN_SHAPES_QUADRATIC_VARIETY;

    /**
     * Creates the usage session and its SmartPicTopUIFrame (not yet shown —
     * call {@link #launch(Point)}).
     *
     * @param smartPic           the SmartPic this session operates on
     * @param chosenTemplate     the Template the SmartPic was built from
     * @param chosenTemplateFile the file the Template was loaded from
     * @param mediator           the shared application mediator
     */
    public SmartPicTopUIController(SmartPic smartPic, Template chosenTemplate,
                                   File chosenTemplateFile, ApplicationMediator mediator) {
        this.mediator = mediator;
        this.storage = new TemplateStorage(mediator);
        this.context = new SmartPicContext(smartPic, chosenTemplate, chosenTemplateFile);
        context.setLastAgHuePattern(DEFAULT_AGHUE_PATTERN);
        context.setLastFrozenSet(DEFAULT_FROZEN_SET);
        if (!OPEN_SESSIONS.tryRegister(smartPic.name(), this)) {
            // Defensive: the creation controller pre-checks isNameInUse, so
            // reaching this means a racing or unmanaged duplicate name.
            throw new IllegalStateException(
                    "a SmartPic session named '" + smartPic.name() + "' is already open");
        }
        this.frame = new SmartPicTopUIFrame(this, smartPic);
        frame.setTemplate(context.currentTemplate());
        // Closing the frame ends the usage session — release the name.
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                OPEN_SESSIONS.deregister(smartPic.name(), SmartPicTopUIController.this);
            }
        });
    }

    /** Opens the SmartPicTopUIFrame at the given location. */
    public void launch(Point openLocation) {
        frame.setLocation(openLocation);
        frame.setVisible(true);
    }

    // ---------- SmartPicTopUIFrame.Actions ----------

    @Override
    public void createVariations() {
        createVariationsFor(VariationGoal.FROZEN_SHAPES_QUADRATIC_VARIETY);
    } // end method createVariations

    @Override
    public void createCloseSaturVariations() {
        createVariationsFor(VariationGoal.FROZEN_SHAPES_CLOSE_SATUR);
    } // end method createCloseSaturVariations

    /**
     * One menu entry's run: pins the species so consecutive menu runs are
     * deterministic (the {@code variationGoalId} field also serves the
     * future species chooser's setVariationGoal→run flow).
     */
    private void createVariationsFor(VariationGoal goal) {
        this.variationGoalId = goal;
        RunParams params = chooseRunParameters();
        if (params == null) {
            return; // user cancelled
        }
        String agHuePattern = params.agHuePattern();
        Set<Integer> frozenShapes = params.frozenShapes();
        context.setLastAgHuePattern(agHuePattern);
        context.setLastFrozenSet(frozenShapes != null ? USER_FROZEN : params.frozenSet());

        RMatrixFacts RMatrixFacts = new SmartPicRMatrixFacts(context.smartPic());
        PalettesThe12Variations palettes;
        try {
            BroadCategorySpec dialogSpec = dialogSpecFor(variationGoalId, params);
            List<VariationResult> results = VariationPaletteExtractor.runCleanCycle(
                    dialogSpec,
                    new CookInputsMaterializer(context).forSpecies(variationGoalId),
                    RMatrixFacts);
            palettes = new VariationPaletteExtractor().extract12VariationPalettes(results);
        } catch (RuntimeException e) {
            LOG.warning("Variation run failed: " + e);
            showError("Variation run failed: " + e.getMessage());
            return;
        }

        String templateName = context.currentTemplateIdentity();
        List<Template> variationTemplates;
        try {
            variationTemplates = loadPaletteColoredTemplates(templateName, palettes);
        } catch (RuntimeException e) {
            LOG.warning("Could not apply variation palettes: " + e);
            showError("Could not apply variation palettes: " + e.getMessage());
            return;
        }

        String displayName = context.currentTemplate().getTheTemplateName();
        if (displayName == null || displayName.isEmpty()) {
            displayName = templateName;
        }
        String frozenLabel = frozenShapes != null ? "Frzn:user" : "Frzn:" + params.frozenSet();
        VariationDisplayFrame display = new VariationDisplayFrame(
                new TemplateVariationsResult(variationTemplates),
                UUID.randomUUID(), frozenLabel
                +" (" + agHuePattern + ") " + displayName );
        display.setVariationSelectionListener(
                slot -> openVariationInWorkFrame(display, slot));
        display.setLocation(frame.getX() + frame.getWidth() + 10, frame.getY());
        display.setVisible(true);

        frame.setStatus("Created 12 variations: agHuePattern '" + agHuePattern
                + "', " + (frozenShapes != null
                        ? "frozen set = user (" + frozenShapes.size() + " shapes)"
                        : "frozenSet " + params.frozenSet()));
    }

    /** Opens the clicked variation's Template in a new TemplateWorkFrame. */
    private void openVariationInWorkFrame(VariationDisplayFrame display, int slot) {
        Template template = display.getVariationsResult().templateAt(slot);
        new TemplateWorkFrame(mediator, template); // constructor self-shows
        frame.setStatus("Opened variation " + (slot + 1) + " in TemplateWorkFrame");
    }

    @Override
    public void showTemplateDrawObjList() {
        String displayName = context.currentTemplate().getTheTemplateName();
        if (displayName == null || displayName.isEmpty()) {
            displayName = context.currentTemplateIdentity();
        }
        TemplateDrawObjListFrame listFrame = new TemplateDrawObjListFrame(
                displayName, context.currentTemplate().getAllDrawObjs());
        listFrame.setLocation(frame.getX() + frame.getWidth() + 10, frame.getY());
        listFrame.setVisible(true);
    }

    /**
     * "Select Frozen drawObjs" — opens a scratch TemplateWorkFrame on a fresh
     * copy of the SmartPic's Template plus the modeless UserSelectFrozenFrame;
     * its one-shot commit installs the mapped shape IDs via
     * {@link #setUserFrozenShapes}.
     */
    @Override
    public void showUserSelectFrozenFrame() {
        String templateName = context.currentTemplateIdentity();
        Template copy;
        try {
            copy = storage.loadTemplate(templateName);
        } catch (TemplateStorageException e) {
            LOG.warning("Could not load template for frozen selection: " + e);
            showError("Could not load template: " + e.getMessage());
            return;
        }
        TemplateWorkFrame selectionWorkFrame = new TemplateWorkFrame(mediator, copy); // self-shows
        UserSelectFrozenFrame selectFrame =
                new UserSelectFrozenFrame(this, context.smartPic(), selectionWorkFrame);
        selectFrame.setLocation(frame.getX() + frame.getWidth() + 10,
                frame.getY() + frame.getHeight() + 10);
        selectFrame.setVisible(true);
    }

    /**
     * "Save new AGHuePattern..." — the pick-4-hues dialog, then the
     * save-side collision policy: an existing catalog name gets the usual
     * overwrite-confirm; a built-in name additionally warns that the
     * overwrite is session-only (the load rule skips the file at the next
     * launch, restoring the built-in).
     */
    @Override
    public void saveAGHuePattern() {
        AGHuePatternSaveDialog.SaveResult result =
                AGHuePatternSaveDialog.showDialog(frame, null, null);
        if (result == null) {
            return; // user cancelled
        }
        String name = result.pattern().getName();
        try {
            if (!AGHuePatternSaveDialog.saveWithConfirm(frame, result)) {
                return; // user declined the overwrite
            }
        } catch (IllegalStateException e) {
            LOG.warning("Could not save AGHuePattern: " + e);
            showError("Could not save AGHuePattern: " + e.getMessage());
            return;
        }
        frame.setStatus("Saved AGHuePattern '" + name + "' — "
                + AGHuePatterns.count() + " patterns in catalog");
        LOG.info("Saved AGHuePattern '" + name + "' to "
                + StorageConfig.getAGHuePatternsPath());
    }

    @Override
    public void showHueAnchorsFrozen() {
        SmartPicAGCtrsFrozenSetFrame infoFrame = new SmartPicAGCtrsFrozenSetFrame(
                context.smartPic(), context.getLastAgHuePattern(),
                context.getLastFrozenSet(), context.getUserFrozenShapes());
        infoFrame.setLocation(frame.getX() + frame.getWidth() + 10, frame.getY());
        infoFrame.setVisible(true);
    }

    /**
     * Loads 12 independent copies of the saved Template (same mechanism as
     * {@link VariationDisplayController}) and writes palette k's colors onto
     * copy k positionally: dots[i] ↔ shape i+1 ↔
     * {@code getAllDrawObjs().get(i)} — the same positional contract the
     * factory uses for AGprefs rows.
     */
    private List<Template> loadPaletteColoredTemplates(String templateName,
                                                       PalettesThe12Variations palettes)
            throws TemplateStorageException {
        List<Template> copies = new ArrayList<>(PalettesThe12Variations.NUM_VARIATIONS);
        for (int v = 0; v < PalettesThe12Variations.NUM_VARIATIONS; v++) {
            Template copy = storage.loadTemplate(templateName);
            PaletteWName palette = palettes.getPaletteAt(v);
            List<DrawObj> drawObjs = copy.getAllDrawObjs();
            if (palette.getSize() != drawObjs.size()) {
                throw new IllegalStateException(
                        "palette " + palette.getPaletteName() + " has " + palette.getSize()
                                + " colors but Template " + templateName + " has "
                                + drawObjs.size() + " draw objects");
            }
            ColorPtOstDot[] dots = palette.getColorPtOstdotArray();
            for (int i = 0; i < drawObjs.size(); i++) {
                drawObjs.get(i).setFillColorOstdot(dots[i]);
            }
            copy.setTemplateName(variationName(copy.getTheTemplateName(), templateName, v + 1));
            copies.add(copy);
        }
        return copies;
    }

    /**
     * The chosen run parameters: a canonical AGHuePattern name plus exactly
     * one frozen-set key — a {@link FrozenSets} index ({@code frozenSet},
     * {@code frozenShapes == null}) or an explicit user-selected shape set
     * ({@code frozenShapes}, {@code frozenSet == USER_FROZEN}).
     */
    private record RunParams(String agHuePattern, int frozenSet, Set<Integer> frozenShapes) {
    } // end record RunParams

    /**
     * Minimal V1 chooser for the two cycle parameters the recipe needs:
     * agHuePattern (a canonical {@link AGHuePatterns} name) and the frozen-set
     * key — a {@link FrozenSets} index (0..5) or, when a user-selected set
     * exists, a seventh "user (N shapes)" entry. Returns the choice, or
     * null on cancel.
     */
    private RunParams chooseRunParameters() {
        JComboBox<String> hueSetBox = new JComboBox<>(
                AGHuePatterns.allNames().toArray(new String[0]));
        hueSetBox.setSelectedItem(DEFAULT_AGHUE_PATTERN);

        List<Object> frozenSetOptions = new ArrayList<>(FrozenSets.FROZEN_SET_COUNT + 1);
        for (int i = 0; i < FrozenSets.FROZEN_SET_COUNT; i++) {
            frozenSetOptions.add(i);
        } // end FOR
        if (context.getUserFrozenShapes() != null) {
            frozenSetOptions.add(userSetLabel(context.getUserFrozenShapes().size())); // seventh entry
        } // end IF
        JComboBox<Object> frozenSetBox = new JComboBox<>(frozenSetOptions.toArray());
        frozenSetBox.setSelectedIndex(DEFAULT_FROZEN_SET);

        JPanel controlAGCtrsFrozenPanel = new JPanel(new GridLayout(2, 2, 6, 6));
        controlAGCtrsFrozenPanel.add(new JLabel("Anchor Groups AGPattern (choose from :" + AGHuePatterns.count() + "):"));
        controlAGCtrsFrozenPanel.add(hueSetBox);
        controlAGCtrsFrozenPanel.add(new JLabel("frozenSet (0.." + (FrozenSets.FROZEN_SET_COUNT - 1)
                + (context.getUserFrozenShapes() != null ? " or user" : "") + "):"));
        controlAGCtrsFrozenPanel.add(frozenSetBox);

        int choice = JOptionPane.showConfirmDialog(frame, controlAGCtrsFrozenPanel,
                "Variation run parameters", JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) {
            return null;
        }
        Object chosen = frozenSetBox.getSelectedItem();
        if (chosen instanceof Integer) {
            return new RunParams((String) hueSetBox.getSelectedItem(), (Integer) chosen, null);
        } // end IF
        return new RunParams((String) hueSetBox.getSelectedItem(), USER_FROZEN, context.getUserFrozenShapes());
    }

    /**
     * Interim species-dialog seam: turns the run parameters into the
     * completed dialog {@link BroadCategorySpec} for the selected species.
     * QuadraticVariety and closeSatur share the same two-parameter chooser
     * (anchorPattern name + frozen choice); closeSatur additionally binds
     * the current Template identity as its TEMPLATE_PALETTE input. Other
     * species fail loudly until their dialogs (and the analyzer inputs
     * they need) land.
     */
    private BroadCategorySpec dialogSpecFor(VariationGoal goal, RunParams params) {
        if (goal == VariationGoal.FROZEN_SHAPES_QUADRATIC_VARIETY) {
            return params.frozenShapes() != null
                    ? FrozenShapesCookQuadraticVariety.dialogSpec(params.agHuePattern(), params.frozenShapes())
                    : FrozenShapesCookQuadraticVariety.dialogSpec(params.agHuePattern(), params.frozenSet());
        } // end IF
        if (goal == VariationGoal.FROZEN_SHAPES_CLOSE_SATUR) {
            return params.frozenShapes() != null
                    ? FrozenShapesCookCloseSatur.dialogSpec(params.agHuePattern(),
                            params.frozenShapes(), context.currentTemplateIdentity())
                    : FrozenShapesCookCloseSatur.dialogSpec(params.agHuePattern(),
                            params.frozenSet(), context.currentTemplateIdentity());
        } // end IF
        throw new UnsupportedOperationException(
                "species " + goal.getExternalId() + " has no species dialog yet — "
                        + "its dialog (and analysis inputs) is pending");
    } // end method dialogSpecFor

    /** The frozenSet combo's user-set entry label. */
    private static String userSetLabel(int shapeCount) {
        return "user (" + shapeCount + " shapes)";
    } // end method userSetLabel

    // ---------- internals ----------

    private void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, "SmartPic: " + context.smartPic().name(),
                JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Variation Template name: the start of the base Template name
     * plus "--varN" (N = 1..12), so a TemplateWorkFrame title shows which
     * variation it started from.
     */
    private String variationName(String baseName, String fallbackName, int variationNum) {
        String base = (baseName != null && !baseName.isEmpty()) ? baseName : fallbackName;
        if (base.length() > 30) {
            base = base.substring(0, 30); // 30 chars max -taken from start-Template name
        }
        return base + "--var" + variationNum;
    }

    // ---------- accessors ----------

    /**
     * Installs the user-selected frozen set — 1-based shape IDs validated
     * against this SmartPic by the caller
     * ({@code UserSelectFrozenController} calls this on commit).
     */
    public void setUserFrozenShapes(Set<Integer> shapeIds) {
        context.setUserFrozenShapes(shapeIds);
        frame.setStatus(context.getUserFrozenShapes() != null
                ? "User frozen set: " + context.getUserFrozenShapes().size() + " shapes selected"
                : "User frozen set cleared");
    } // end method setUserFrozenShapes

    /** The user-selected frozen set for this SmartPic, or null. */
    public Set<Integer> getUserFrozenShapes() {
        return context.getUserFrozenShapes();
    } // end method getUserFrozenShapes

    /**
     * Sets the selected species for the next run — the species chooser's
     * target. Defaults to the one species with a working dialog today.
     */
    public void setVariationGoal(VariationGoal variationGoalId) {
        this.variationGoalId = variationGoalId;
    } // end method setVariationGoal

    /** The selected species for the next run. */
    public VariationGoal getVariationGoal() {
        return variationGoalId;
    } // end method getVariationGoal

    /** The session's reified composition — the materializer's supplier. */
    public SmartPicContext getContext() {
        return context;
    } // end method getContext

    /** The SmartPic this usage session operates on. */
    public SmartPic getSmartPic() {
        return context.smartPic();
    }

    public SmartPicTopUIFrame getFrame() {
        return frame;
    }

    public ApplicationMediator getMediator() {
        return mediator;
    }
} // end class SmartPicTopUIController
