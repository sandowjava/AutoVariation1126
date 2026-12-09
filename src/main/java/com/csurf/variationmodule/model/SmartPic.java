package com.csurf.variationmodule.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An ordered set of {@link SmartDrawObj}s keyed by 1-based shape number —
 * the graphic-intelligence view of a chosen Template.
 *
 * <p>Built by SmartPicFactory from a Template (shape order + names) plus a
 * parsed AGprefs defaults file (color preferences). Immutable after
 * construction.
 *
 * <p>Domain object: deliberately independent of the variation engine; an
 * adapter crosses the engine boundary when facts are needed.
 */
public final class SmartPic {

    /** Maximum length of a SmartPic name (it is intended to become a persisted identifier). */
    public static final int MAX_NAME_LENGTH = 40;

    /** Characters rejected in a SmartPic name: unsafe in file names. */
    public static final String ILLEGAL_NAME_CHARS = "/\\:*?\"<>|";

    private final String name;
    private final Map<Integer, SmartDrawObj> smartDrawObjsByShapeNum;

    /**
     * @param name          user-given name for this SmartPic; must be non-blank,
     *                      at most {@link #MAX_NAME_LENGTH} characters, and free
     *                      of {@link #ILLEGAL_NAME_CHARS}
     * @param smartDrawObjs shape objects in shape-number order; each is keyed
     *                      by its own {@link SmartDrawObj#shapeNum()}
     */
    public SmartPic(String name, Iterable<SmartDrawObj> smartDrawObjs) {
        String nameError = nameError(name);
        if (nameError != null) {
            throw new IllegalArgumentException(nameError);
        }
        this.name = name.trim();
        if (smartDrawObjs == null) {
            throw new IllegalArgumentException("smartDrawObjs must not be null");
        }
        Map<Integer, SmartDrawObj> map = new LinkedHashMap<>();
        for (SmartDrawObj sdo : smartDrawObjs) {
            if (sdo == null) {
                throw new IllegalArgumentException("smartDrawObjs contains a null element");
            }
            if (map.put(sdo.shapeNum(), sdo) != null) {
                throw new IllegalArgumentException("duplicate shapeNum " + sdo.shapeNum());
            }
        }
        if (map.isEmpty()) {
            throw new IllegalArgumentException("smartDrawObjs must not be empty");
        }
        this.smartDrawObjsByShapeNum = Collections.unmodifiableMap(map);
    } // end constructor



    /**
     * Returns a validation error message for the given candidate name, or
     * null if the name is valid: non-blank, at most {@link #MAX_NAME_LENGTH}
     * characters, no {@link #ILLEGAL_NAME_CHARS}, no control characters.
     * Shared by the model constructor and the UI's naming dialog.
     */
    public static String nameError(String candidate) {
        if (candidate == null || candidate.trim().isEmpty()) {
            return "SmartPic name must not be empty";
        }
        String trimmed = candidate.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            return "SmartPic name is " + trimmed.length()
                    + " characters (max " + MAX_NAME_LENGTH + ")";
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (ILLEGAL_NAME_CHARS.indexOf(c) >= 0) {
                return "SmartPic name contains '" + c
                        + "', which is unsafe in file names";
            }
            if (Character.isISOControl(c)) {
                return "SmartPic name contains a control character";
            }
        }
        return null;
    }

    /** The user-given name of this SmartPic. */
    public String name() {
        return this.name;
    }

    /** Number of shapes in this SmartPic. */
    public int numShapes() {
        return this.smartDrawObjsByShapeNum.size();
    }

    /** The smart draw object for the given 1-based shape number. */
    public SmartDrawObj smartDrawObj(int shapeNum) {
        SmartDrawObj sdo = this.smartDrawObjsByShapeNum.get(shapeNum);
        if (sdo == null) {
            throw new IllegalArgumentException("no shape numbered " + shapeNum);
        }
        return sdo;
    }

    /** All smart draw objects in shape-number order (unmodifiable). */
    public Map<Integer, SmartDrawObj> smartDrawObjs() {
        return this.smartDrawObjsByShapeNum;
    }

    @Override
    public String toString() {
        return "SmartPic{name='" + name + "', numShapes=" + numShapes() + "}";
    }
}
