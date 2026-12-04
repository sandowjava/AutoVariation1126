package com.csurf.variationmodule.controller;

import com.csurf.app.HelpTextWindow;
import com.csurf.core.ApplicationMediator;
import com.csurf.templatecore.model.Template;
import com.csurf.templatecore.storage.TemplateStorage;
import com.csurf.templatecore.storage.TemplateStorageException;
import com.csurf.templatecore.storage.config.StorageConfig;
import com.csurf.templatecore.view.TemplateWorkFrame;
import com.csurf.variationmodule.model.SmartPic;
import com.csurf.variationmodule.model.SmartPicFactory;
import com.csurf.variationmodule.model.SmartPicFactoryException;
import com.csurf.variationmodule.view.CreateSmartPicFrame;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Point;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * Factory controller for SmartPic creation: opens a CreateSmartPicFrame whose
 * menu items let the user pick a saved Template, name the SmartPic, and pick
 * an AGprefs defaults file, then build a SmartPic via {@link SmartPicFactory}.
 *
 * <p>Each successful "Create SmartPic" spawns one independent
 * {@link SmartPicTopUIController} (a SmartPic usage session). There is no
 * ongoing linkage: this controller does not retain the sessions it spawns,
 * and closing the CreateSmartPicFrame does not affect them.
 *
 * <p>One controller per open frame (multi-window support), mirroring
 * {@link VariationDisplayController}. The bundled
 * {@code agprefs/authored-defaults-v1.json} classpath resource is extracted to
 * {@code dev_storage/agprefs} on first use so the chooser has a working
 * defaults file; additional defaults files may be dropped in that directory.
 */
public class CreateSmartPicController implements CreateSmartPicFrame.Actions {

    private static final Logger LOG = Logger.getLogger(CreateSmartPicController.class.getName());

    private static final String BUNDLED_AGPREFS_RESOURCE = "/agprefs/authored-defaults-v1.json";
    private static final String BUNDLED_AGPREFS_FILENAME = "authored-defaults-v1.json";

    /** Classpath resource for the SmartPic help manual (src/main/resources/help). */
    private static final String HELP_DOC_RESOURCE = "help/smartpic_creation_help_manual.rtf";

    /**
     * Number of leading characters of the selected Template's display name
     * offered as the initial suggestion in the SmartPic naming dialog — the
     * user is expected to trim and extend it.
     */
    private static final int NAME_SUGGEST_CHARS = 20;

    /**
     * frozenSet sentinel meaning "the run used the user-selected set":
     * {@link RunParams} and {@link #lastFrozenSet} carry it whenever
     * {@link #userFrozenShapes} is the frozen-set key (exactly-one-of,
     * mirroring the engine's frozenSet/frozenShapes XOR).
     */
    private static final int USER_FROZEN = -1;

    private final ApplicationMediator mediator;
    private final TemplateWorkFrame ownerFrame;
    private final TemplateStorage storage;
    private final SmartPicFactory factory;
    private final CreateSmartPicFrame frame;

    private File chosenTemplateFile;
    private Template chosenTemplate;
    private Path chosenAgPrefsPath;
    /**
     * The name the user gave at Template-selection time; becomes the
     * {@link SmartPic#name()} when "Create SmartPic" is invoked. Set and
     * cleared together with {@link #chosenTemplate}.
     */
    private String pendingSmartPicName;

    /**
     * Number of SmartPic usage sessions spawned — drives the cascade offset
     * so successive SmartPicTopUIFrames do not stack on the same pixel.
     */
    private int spawnedSessionCount;

    /**
     * Creates a controller with no owning TemplateWorkFrame — for launches
     * from the main ApplicFrame menu. Dialogs center on screen instead.
     *
     * @param mediator the shared application mediator (message routing)
     */
    public CreateSmartPicController(ApplicationMediator mediator) {
        this(mediator, null);
    }

    /**
     * @param mediator   the shared application mediator (message routing)
     * @param ownerFrame the TemplateWorkFrame whose menu opened this feature,
     *                   or null when launched from the main ApplicFrame menu
     */
    public CreateSmartPicController(ApplicationMediator mediator, TemplateWorkFrame ownerFrame) {
        this.mediator = mediator;
        this.ownerFrame = ownerFrame;
        this.storage = new TemplateStorage(mediator);
        this.factory = new SmartPicFactory();
        this.frame = new CreateSmartPicFrame(this, "Create SmartPic");
    }

    /** Opens the CreateSmartPicFrame. Called from the menu action. */
    public void launch() {
        frame.setLocation(CreateSmartPicFrame.OPEN_LOCATION);
        frame.setVisible(true);
    }

    // ---------- CreateSmartPicFrame.Actions ----------

    @Override
    public void chooseTemplate() {
        File selected = chooseFile(storage.getStorageDir().toFile(),
                "Select Template for SmartPic", "Template Files (*.json)");
        if (selected == null) {
            return; // user cancelled
        }
        String templateName = stripJsonExtension(selected.getName());
        Template loaded;
        try {
            loaded = storage.loadTemplate(templateName);
        } catch (TemplateStorageException e) {
            showError("Error loading template: " + e.getMessage());
            return;
        }
        String displayName = loaded.getTheTemplateName();
        if (displayName == null || displayName.isEmpty()) {
            displayName = templateName;
        }
        // Naming is part of the selection act: cancelling the dialog aborts
        // the whole Template selection (no controller state is committed).
        String smartPicName = chooseSmartPicName(displayName);
        if (smartPicName == null) {
            return; // user cancelled the naming — Template selection aborted
        }
        chosenTemplate = loaded;
        chosenTemplateFile = selected;
        pendingSmartPicName = smartPicName;
        frame.setTemplateName(displayName);
        frame.setSmartPicName(smartPicName);
    }

    /**
     * Modal SmartPic naming dialog, shown immediately after the user selects
     * a Template: suggests the first {@link #NAME_SUGGEST_CHARS} characters
     * of the Template's display name (so the user can double-check the
     * intended Template while naming) and re-prompts until the entry passes
     * {@link SmartPic#nameError(String)}. Returns the trimmed name, or null
     * when the user cancels.
     */
    private String chooseSmartPicName(String templateDisplayName) {
        String suggested = templateDisplayName.length() > NAME_SUGGEST_CHARS
                ? templateDisplayName.substring(0, NAME_SUGGEST_CHARS)
                : templateDisplayName;
        String prompt = "Name the SmartPic for Template \"" + templateDisplayName
                + "\" (max " + SmartPic.MAX_NAME_LENGTH + " chars):";
        String input = suggested;
        while (true) {
            Object result = JOptionPane.showInputDialog(frame, prompt,
                    "Name SmartPic", JOptionPane.QUESTION_MESSAGE, null, null, input);
            if (result == null) {
                return null; // cancelled — aborts the Template selection
            }
            input = result.toString().trim();
            String error = SmartPic.nameError(input);
            if (error == null) {
                return input;
            }
            prompt = "<html>" + error + ".<br>Name the SmartPic for Template \""
                    + templateDisplayName + "\":</html>";
        }
    }

    /**
     * Inline rename prompt shown when "Create SmartPic" hits a name that is
     * already leased by an open usage session: warns and re-prompts until
     * the entry both passes {@link SmartPic#nameError(String)} and is
     * unused. Returns the trimmed name, or null when the user cancels
     * (which aborts the creation).
     */
    private String chooseNewSessionName(String takenName) {
        String prompt = "<html>A SmartPic session named \"" + takenName
                + "\" is already open.<br>Enter a different name (max "
                + SmartPic.MAX_NAME_LENGTH + " chars), or Cancel:</html>";
        String input = takenName;
        while (true) {
            Object result = JOptionPane.showInputDialog(frame, prompt,
                    "SmartPic name in use", JOptionPane.WARNING_MESSAGE, null, null, input);
            if (result == null) {
                return null; // cancelled — no session is spawned
            }
            input = result.toString().trim();
            String error = SmartPic.nameError(input);
            if (error == null) {
                if (!SmartPicTopUIController.isNameInUse(input)) {
                    return input;
                }
                prompt = "<html>\"" + input + "\" is also in use."
                        + "<br>Enter a different name, or Cancel:</html>";
            } else {
                prompt = "<html>" + error
                        + ".<br>Enter a different name, or Cancel:</html>";
            }
        }
    }

    @Override
    public void chooseAgPrefsFile() {
        File startDir = ensureAgPrefsDir();
        File selected = chooseFile(startDir,
                "Select AGprefs Defaults File", "AGprefs Files (*.json)");
        if (selected == null) {
            return; // user cancelled
        }
        try {
            SmartPicFactory.AgPrefsDocument doc = factory.loadAgPrefs(selected.toPath());
            chosenAgPrefsPath = selected.toPath();
            frame.setAgPrefsName(doc.displayName() + " (" + selected.getName() + ")");
        } catch (SmartPicFactoryException e) {
            showError(e.getMessage());
        }
    }

    @Override
    public void createSmartPic() {
        if (chosenTemplate == null) {
            showError("Choose a Template first (SmartPic menu).");
            return;
        }
        if (chosenAgPrefsPath == null) {
            showError("Choose an AGprefs defaults file first (SmartPic menu).");
            return;
        }
        // Hard-enforce unique session names: warn and prompt for a different
        // name rather than spawning a duplicate-named usage session.
        if (SmartPicTopUIController.isNameInUse(pendingSmartPicName)) {
            String renamed = chooseNewSessionName(pendingSmartPicName);
            if (renamed == null) {
                return; // user cancelled — no session is spawned
            }
            pendingSmartPicName = renamed;
            frame.setSmartPicName(renamed);
        }
        SmartPic created;
        try {
            created = factory.createSmartPic(chosenTemplate, chosenAgPrefsPath,
                    pendingSmartPicName);
        } catch (SmartPicFactoryException | IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }
        // Spawn one independent SmartPic usage session; this controller
        // retains no reference to it (no-linkage factory model).
        SmartPicTopUIController session = new SmartPicTopUIController(
                created, chosenTemplate, chosenTemplateFile, mediator);
        int cascade = spawnedSessionCount++ * 30;
        session.launch(new Point(frame.getX() + frame.getWidth() + 10 + cascade,
                frame.getY() + cascade));
        frame.setStatus("Created SmartPic '" + created.name() + "': "
                + created.numShapes() + " shapes");
        LOG.info("Created " + created + " from template file " + chosenTemplateFile
                + " and AGprefs " + chosenAgPrefsPath);
    }

    /**
     * "Help -open help doc" — opens the SmartPic creation Help Manual in a
     * {@link HelpTextWindow}. The doc ships as a classpath resource under
     * {@code src/main/resources/help} (see {@link #HELP_DOC_RESOURCE}).
     */
    @Override
    public void showHelpDoc() {
        HelpTextWindow helpWindow = new HelpTextWindow(
                "SmartPic creation Help Manual", HELP_DOC_RESOURCE);
        helpWindow.setLocationRelativeTo(frame);
        helpWindow.setVisible(true);
    }

    // ---------- internals ----------

    private File chooseFile(File startDir, String dialogTitle, String filterDescription) {
        JFileChooser fileChooser = new JFileChooser(startDir);
        fileChooser.setDialogTitle(dialogTitle);
        fileChooser.setFileFilter(new FileNameExtensionFilter(filterDescription, "json"));
        int result = fileChooser.showOpenDialog(frame);
        if (result != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        return fileChooser.getSelectedFile();
    }

    /**
     * Returns the AGprefs defaults directory, creating it and extracting the
     * bundled defaults file on first use. Falls back to the templates dir if
     * extraction fails so the chooser still opens somewhere sensible.
     */
    private File ensureAgPrefsDir() {
        Path dir = StorageConfig.getAgPrefsPath();
        try {
            Files.createDirectories(dir);
            // Always re-sync the bundled file: the classpath resource is the
            // single source of truth, and a stale extracted copy silently
            // serves old prefs. Other files in this dir (user variants) are
            // never touched.
            Path bundled = dir.resolve(BUNDLED_AGPREFS_FILENAME);
            try (InputStream in = getClass().getResourceAsStream(BUNDLED_AGPREFS_RESOURCE)) {
                if (in != null) {
                    Files.copy(in, bundled, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } else {
                    LOG.warning("Bundled AGprefs resource not found: " + BUNDLED_AGPREFS_RESOURCE);
                }
            }
            return dir.toFile();
        } catch (IOException e) {
            LOG.warning("Could not prepare AGprefs dir " + dir + ": " + e.getMessage());
            return storage.getStorageDir().toFile();
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, "Create SmartPic", JOptionPane.ERROR_MESSAGE);
    }

    private String stripJsonExtension(String fileName) {
        if (fileName != null && fileName.endsWith(".json")) {
            return fileName.substring(0, fileName.length() - 5);
        }
        return fileName;
    }

    // ---------- accessors ----------

    public CreateSmartPicFrame getFrame() {
        return frame;
    }

    public TemplateWorkFrame getOwnerFrame() {
        return ownerFrame;
    }

    public ApplicationMediator getMediator() {
        return mediator;
    }
} // end class CreateSmartPicController
