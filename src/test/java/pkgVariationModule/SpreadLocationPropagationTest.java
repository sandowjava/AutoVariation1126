package pkgVariationModule;

import com.csurf.core.ApplicationMediator;
import com.csurf.templatecore.model.DrawObj;
import com.csurf.templatecore.model.Template;
import com.csurf.templatecore.storage.TemplateStorage;
import com.csurf.templatecore.storage.config.StorageConfig;
import com.csurf.variationmodule.model.RelationMatrix;
import com.csurf.variationmodule.model.RelationMatrixDraft;
import com.csurf.variationmodule.model.ShapeColorPrefs;
import com.csurf.variationmodule.model.SmartPic;
import com.csurf.variationmodule.model.SmartPicFactory;
import com.csurf.variationmodule.model.SmartPicFactory.AgPrefsDocument;
import com.csurf.variationmodule.model.SmartPicFactory.ShapeRow;
import com.csurf.variationmodule.model.SmartPicFactoryException;
import com.csurf.variationmodule.varyengine.model.RMatrixFacts;
import com.csurf.variationmodule.varyengine.model.SmartPicRMatrixFacts;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;


/**
 * Phase-3 propagation of {@code spreadLocation} through the data path:
 * {@code RMatrixFacts} (default 0.0) → {@code SmartPicRMatrixFacts} delegate →
 * {@code ShapeRow} (nullable {@code Double}) → both factory paths (null → NaN)
 * → {@code RelationMatrix#toDocument} (NaN → null) → {@code RelationMatrixDraft}
 * both directions.
 */
class SpreadLocationPropagationTest {

    private static final String TEMPLATE_NAME = "heroEye111726purplsFewBrwns-v1wAGs";
    private static final String AGPREFS_NAME = "authored-defaults-v1.json";

    @TempDir
    Path tempDir;

    // ---------- engine contract ----------

    @Test
    void rMatrixFacts_defaultSpreadLocationIsZero() {
        RMatrixFacts facts = new RMatrixFacts() {
            public int numShapes() { return 1; }
            public Set<Integer> shapeIds() { return Set.of(1); }
            public int defaultAG(int shape) { return 1; }
            public double agPref(int shape, int ag) { return 0.0; }
            public double valueTarget(int shape) { return 0.0; }
        };
        Assertions.assertEquals(0.0, facts.spreadLocation(1));
    }

    @Test
    void v1FileWithoutSpreadLocation_flowsAsNaN() {
        // The fixture predates spreadLocation: absent -> NaN through the whole chain.
        Template template = loadTemplate();
        Path v1File = StorageConfig.getAgPrefsPath().resolve(AGPREFS_NAME);
        SmartPic pic = new SmartPicFactory().createSmartPic(template, v1File, "nan-pic");
        SmartPicRMatrixFacts facts = new SmartPicRMatrixFacts(pic);
        for (int shape = 1; shape <= pic.numShapes(); shape++) {
            Assertions.assertTrue(
                    Double.isNaN(pic.smartDrawObj(shape).colorPrefs().spreadLocation()),
                    "prefs shape " + shape);
            Assertions.assertTrue(Double.isNaN(facts.spreadLocation(shape)),
                    "facts shape " + shape);
        }
    }

    // ---------- file <-> prefs ----------

    @Test
    void fileToPicToFacts_carriesAuthoredAndAbsent() {
        AgPrefsDocument doc = authoredDoc();   // every 3rd row absent, others 0.5 / -0.25
        Path file = tempDir.resolve("spreadloc.json");
        SmartPicFactory.writeAgPrefs(file, doc);

        SmartPic pic = new SmartPicFactory().createSmartPic(loadTemplate(), file, "sp-pic");
        SmartPicRMatrixFacts facts = new SmartPicRMatrixFacts(pic);
        for (int i = 0; i < pic.numShapes(); i++) {
            int shape = i + 1;
            if (i % 3 == 0) {
                Assertions.assertTrue(Double.isNaN(facts.spreadLocation(shape)),
                        "absent row -> NaN, shape " + shape);
            } else {
                Assertions.assertEquals(i % 3 == 1 ? 0.5 : -0.25,
                        facts.spreadLocation(shape), 1e-9, "shape " + shape);
            }
        }
    }

    @Test
    void relationMatrixDocument_mapsNaNBackToNull() {
        AgPrefsDocument doc = authoredDoc();
        Path file = tempDir.resolve("spreadloc2.json");
        SmartPicFactory.writeAgPrefs(file, doc);
        SmartPic pic = new SmartPicFactory().createSmartPic(loadTemplate(), file, "sp-pic2");

        AgPrefsDocument out = new RelationMatrix(pic).toDocument("n", "d");
        for (int i = 0; i < out.shapes.size(); i++) {
            if (i % 3 == 0) {
                Assertions.assertNull(out.shapes.get(i).spreadLocation,
                        "NaN prefs -> absent field, row " + i);
            } else {
                Assertions.assertEquals(i % 3 == 1 ? 0.5 : -0.25,
                        out.shapes.get(i).spreadLocation, 1e-9, "row " + i);
            }
        }
    }

    @Test
    void loadAgPrefs_rejectsOutOfRangeSpreadLocation() {
        AgPrefsDocument doc = authoredDoc();
        doc.shapes.get(0).spreadLocation = 1.5;
        Path file = tempDir.resolve("spreadloc-bad.json");
        SmartPicFactory.writeAgPrefs(file, doc);
        Assertions.assertThrows(SmartPicFactoryException.class,
                () -> new SmartPicFactory().loadAgPrefs(file));
    }

    // ---------- draft both directions ----------

    @Test
    void draftRow_carriesEditsAndWritesBack() {
        AgPrefsDocument doc = authoredDoc();
        RelationMatrixDraft draft = RelationMatrixDraft.fromDocument(doc);
        draft.bindToTemplate(loadTemplate());
        Assertions.assertTrue(draft.isFullyBound());

        List<RelationMatrixDraft.DraftRow> rows = draft.rows();   // file order
        Assertions.assertNull(rows.get(0).spreadLocation());      // i % 3 == 0
        Assertions.assertEquals(0.5, rows.get(1).spreadLocation(), 1e-9);

        // validation: null clears, NaN and out-of-range rejected
        rows.get(0).setSpreadLocation(0.9);
        Assertions.assertEquals(0.9, rows.get(0).spreadLocation(), 1e-9);
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> rows.get(0).setSpreadLocation(1.5));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> rows.get(0).setSpreadLocation(Double.NaN));
        rows.get(1).setSpreadLocation(null);
        Assertions.assertNull(rows.get(1).spreadLocation());

        AgPrefsDocument out = draft.toDocument();
        Assertions.assertEquals(0.9,
                out.shapes.get(0).spreadLocation, 1e-9);
        Assertions.assertNull(out.shapes.get(1).spreadLocation);
    }

    // ---------- helpers ----------

    /** A valid formatVersion-2 document over the real Template; every third row absent. */
    private AgPrefsDocument authoredDoc() {
        List<DrawObj> drawObjs = loadTemplate().getAllDrawObjs();
        AgPrefsDocument doc = new AgPrefsDocument();
        doc.name = "spreadLocation-test";
        doc.formatVersion = AgPrefsDocument.FORMAT_UUID;
        doc.shapes = new ArrayList<>();
        for (int i = 0; i < drawObjs.size(); i++) {
            ShapeRow row = new ShapeRow();
            row.shape = i + 1;
            row.shapeName = drawObjs.get(i).getName();
            row.drawObjId = drawObjs.get(i).getUniqueId().toString();
            row.valueTarget = 0.5;
            row.defaultAG = 1;
            row.agPrefs = new double[]{1.0, 0.0, 0.0, 0.0};
            row.spreadLocation = i % 3 == 0 ? null : (i % 3 == 1 ? 0.5 : -0.25);
            doc.shapes.add(row);
        }
        return doc;
    }

    private Template loadTemplate() {
        TemplateStorage storage = new TemplateStorage(new ApplicationMediator());
        return storage.loadTemplate(TEMPLATE_NAME);
    }
}
