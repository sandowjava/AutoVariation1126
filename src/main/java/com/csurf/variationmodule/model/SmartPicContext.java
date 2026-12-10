package com.csurf.variationmodule.model;

import com.csurf.templatecore.model.Template;

import java.io.File;
import java.util.Objects;
import java.util.Set;


/**
 * The reified composition of artistic intelligence for one SmartPic
 * usage session (D-CTX): the {@link SmartPic} ↔ currentTemplate pairing
 * plus the session's usage state — what {@code SmartPicTopUIController}
 * previously carried as loose fields.
 *
 * <p>Members:
 * <ul>
 *   <li><b>{@link #smartPic}</b> — the immutable SmartPic snapshot this
 *       session operates on.</li>
 *   <li><b>currentTemplate + currentTemplateFile</b> — the pinned
 *       Template the SmartPic was built from (re-selection elsewhere
 *       cannot disturb the session).</li>
 *   <li><b>relationMatrix</b> — the RelationMatrix in effect, lazily
 *       derived from the SmartPic; swappable for a tailored matrix
 *       (the dialog's analyzer and {@code RELATION_MATRIX} cook-input
 *       members read it).</li>
 *   <li><b>userFrozenShapes / lastAgHuePattern / lastFrozenSet</b> —
 *       the session's run-parameter state.</li>
 * </ul>
 *
 * <p>Role: the materializer's supplier — a {@code CookInputsMaterializer}
 * reads this context to stock {@code CookSpeciesInputs} at dialog end
 * (D-CTX-4). The context itself deliberately knows no varyengine types:
 * the package direction is varyengine → variationmodule.model, so the
 * species selection ({@code VariationGoal}) stays on the controller.
 *
 * <p>Deferred sub-questions: Template carried as the pinned
 * (Template, File) pair today — a TemplateRef abstraction and swap
 * semantics (re-face vs re-ground the SmartPic snapshot) are undecided;
 * the boundary always loads the Template palette fresh from file, so
 * the pinned object is display/context state, not the color authority.
 */
public final class SmartPicContext {

    private final SmartPic smartPic;
    private final Template currentTemplate;
    private final File currentTemplateFile;

    /** Session run-parameter state (the dialog defaults seed it). */
    private String lastAgHuePattern;
    private int lastFrozenSet;
    private Set<Integer> userFrozenShapes;   // userSelectFrozen; null until selected

    /** The RelationMatrix in effect — lazily derived, swappable. */
    private RelationMatrix relationMatrix;

    public SmartPicContext(SmartPic smartPic, Template currentTemplate, File currentTemplateFile) {
        this.smartPic = Objects.requireNonNull(smartPic, "smartPic");
        this.currentTemplate = Objects.requireNonNull(currentTemplate, "currentTemplate");
        this.currentTemplateFile = Objects.requireNonNull(currentTemplateFile, "currentTemplateFile");
    } // end constructor


    // ---------- the pairing ----------

    /** The immutable SmartPic snapshot of this usage session. */
    public SmartPic smartPic() {
        return smartPic;
    } // end method smartPic

    /** The pinned current Template — display/context state, not the color authority. */
    public Template currentTemplate() {
        return currentTemplate;
    } // end method currentTemplate

    /** The file the current Template was loaded from. */
    public File currentTemplateFile() {
        return currentTemplateFile;
    } // end method currentTemplateFile

    /**
     * The current Template's loadable identity — its filename without
     * the {@code .json} extension. This is the string the dialog binds
     * into {@code inputIdentities} for the boundary's fresh-file load.
     */
    public String currentTemplateIdentity() {
        String name = currentTemplateFile.getName();
        return name.endsWith(".json") ? name.substring(0, name.length() - 5) : name;
    } // end method currentTemplateIdentity


    // ---------- RelationMatrix ----------

    /** The RelationMatrix in effect — lazily derived from the SmartPic. */
    public RelationMatrix relationMatrix() {
        if (relationMatrix == null) {
            relationMatrix = new RelationMatrix(smartPic);
        } // end IF
        return relationMatrix;
    } // end method relationMatrix

    /** Swaps the RelationMatrix in effect (tailored-matrix flow). */
    public void setRelationMatrix(RelationMatrix relationMatrix) {
        this.relationMatrix = relationMatrix;
    } // end method setRelationMatrix


    // ---------- session run-parameter state ----------

    public String getLastAgHuePattern() {
        return lastAgHuePattern;
    } // end method getLastAgHuePattern

    public void setLastAgHuePattern(String lastAgHuePattern) {
        this.lastAgHuePattern = lastAgHuePattern;
    } // end method setLastAgHuePattern

    public int getLastFrozenSet() {
        return lastFrozenSet;
    } // end method getLastFrozenSet

    public void setLastFrozenSet(int lastFrozenSet) {
        this.lastFrozenSet = lastFrozenSet;
    } // end method setLastFrozenSet

    /** The user-selected frozen set (1-based drawObj ids), or null. */
    public Set<Integer> getUserFrozenShapes() {
        return userFrozenShapes;
    } // end method getUserFrozenShapes

    /** Installs or clears the user-selected frozen set. */
    public void setUserFrozenShapes(Set<Integer> shapeIds) {
        this.userFrozenShapes = shapeIds == null ? null : Set.copyOf(shapeIds);
    } // end method setUserFrozenShapes

} // end class SmartPicContext
