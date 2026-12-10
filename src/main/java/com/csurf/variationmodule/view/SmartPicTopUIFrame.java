package com.csurf.variationmodule.view;

import com.csurf.variationmodule.model.SmartPic;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Top-level window for using a SmartPic: displays the SmartPic's name and
 * hosts the menus of its SmartPic usage session.
 *
 * <p>A SmartPic usage session is the bundle of one SmartPic instance + its
 * SmartPicTopUIController + this frame. Usage sessions are independent of
 * the CreateSmartPicFrame that spawned them: closing the creation window
 * does not affect an open SmartPicTopUIFrame, and multiple usage sessions
 * may be open simultaneously.
 *
 * <p>View only — menu actions delegate to the controller.
 */
public class SmartPicTopUIFrame extends JFrame {

    /**
     * Callbacks the frame's menu items invoke; implemented by the
     * SmartPicTopUIController that owns this usage session.
     */
    public interface Actions {
        /** User chose "Save new AGHuePattern..." (VariationGoals menu). */
        void saveAGHuePattern();
        /** User chose "QuadVariety (legacy)" — the Quadratic 12-variations run. */
        void createVariations();
        /** User chose "QuadVariety (closeSatur)" — the nearest-saturation 12-variations run. */
        void createCloseSaturVariations();
        /** User chose "Select Frozen drawObjs" (Aux-info Controls menu). */
        void showUserSelectFrozenFrame();
        /** User chose "Template drawObj list" (Aux-info Controls menu). */
        void showTemplateDrawObjList();
        /** User chose "Hue anchors/frozen" (Aux-info Controls menu). */
        void showHueAnchorsFrozen();
    } // end interface Actions

    private final JLabel smartPicNameLabel;
    private final JLabel shapeCountLabel;
    private final JLabel statusLabel;

    /**
     * @param actions  menu-action callbacks (the SmartPicTopUIController)
     * @param smartPic the SmartPic this usage session operates on
     */
    public SmartPicTopUIFrame(Actions actions, SmartPic smartPic) {
        super("SmartPic: " + smartPic.name());

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JMenu variationGoalsMenu = new JMenu("VariationGoals");

        JMenuItem saveAGHuePatternItem = new JMenuItem("Save new AGHuePattern...");
        saveAGHuePatternItem.addActionListener(e -> actions.saveAGHuePattern());
        variationGoalsMenu.add(saveAGHuePatternItem);

        JMenuItem quadVarietyItem = new JMenuItem("QuadVariety (legacy)");
        quadVarietyItem.addActionListener(e -> actions.createVariations());
        variationGoalsMenu.add(quadVarietyItem);

        JMenuItem quadVarietyCloseSaturItem = new JMenuItem("QuadVariety (closeSatur)");
        quadVarietyCloseSaturItem.addActionListener(e -> actions.createCloseSaturVariations());
        variationGoalsMenu.add(quadVarietyCloseSaturItem);

        // Design direction: the user will choose from the available
        // VariationGoal species via a species-chooser window (not yet built).
        JMenuItem selectSpeciesItem = new JMenuItem("Select VariationGoalSpecies");
        selectSpeciesItem.setEnabled(false); // stub until the species chooser exists
        variationGoalsMenu.add(selectSpeciesItem);

        JMenu auxInfoMenu = new JMenu("Aux-info Controls");

        JMenuItem selectFrozenItem = new JMenuItem("Select Frozen drawObjs");
        selectFrozenItem.addActionListener(e -> actions.showUserSelectFrozenFrame());
        auxInfoMenu.add(selectFrozenItem);

        JMenuItem drawObjListItem = new JMenuItem("Template drawObj list");
        drawObjListItem.addActionListener(e -> actions.showTemplateDrawObjList());
        auxInfoMenu.add(drawObjListItem);

        JMenuItem hueAnchorsItem = new JMenuItem("Hue anchors/frozen");
        hueAnchorsItem.addActionListener(e -> actions.showHueAnchorsFrozen());
        auxInfoMenu.add(hueAnchorsItem);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(variationGoalsMenu);
        menuBar.add(auxInfoMenu);
        setJMenuBar(menuBar);

        JPanel content = new JPanel(new GridLayout(3, 1, 0, 6));
        content.setBorder(new EmptyBorder(12, 12, 12, 12));
        smartPicNameLabel = new JLabel("SmartPic: " + smartPic.name());
        shapeCountLabel = new JLabel("Shapes: " + smartPic.numShapes());
        statusLabel = new JLabel(" ");
        content.add(smartPicNameLabel);
        content.add(shapeCountLabel);
        content.add(statusLabel);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(content, BorderLayout.CENTER);

        setPreferredSize(new Dimension(420, 140));
        pack();
        setResizable(false);
    }

    /** Displays a status line, e.g. the variation-run result. */
    public void setStatus(String status) {
        statusLabel.setText(status);
    }
} // end class SmartPicTopUIFrame
