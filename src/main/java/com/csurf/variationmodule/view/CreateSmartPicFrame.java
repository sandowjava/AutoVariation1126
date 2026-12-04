package com.csurf.variationmodule.view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Window for creating a SmartPic: the user picks a saved Template and an
 * AGprefs defaults file via menu items, then creates the SmartPic.
 *
 * <p>View only — menu actions delegate to the controller.
 */
public class CreateSmartPicFrame extends JFrame {

    /**
     * Screen position where this window opens: upper-left of the screen,
     * just below the ApplicFrame window. Edit this to move the window.
     */
    public static final Point OPEN_LOCATION = new Point(0, 140);

    /**
     * Callbacks the frame's menu items invoke; implemented by the controller.
     */
    public interface Actions {
        /** User chose "Choose saved Template...". */
        void chooseTemplate();
        /** User chose "Choose AGprefs defaults file...". */
        void chooseAgPrefsFile();
        /** User chose "Create SmartPic". */
        void createSmartPic();
        /** User chose "Help -open help doc" (Help menu). */
        void showHelpDoc();
    } // end interface Actions

    private final JLabel templateLabel;
    private final JLabel smartPicNameLabel;
    private final JLabel relationMatrixLabel;
    private final JLabel statusLabel;

    /**
     * @param actions menu-action callbacks (the controller)
     * @param title   window title
     */
    public CreateSmartPicFrame(Actions actions, String title) {
        super(title);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JMenu templateMenu = new JMenu("1)Template");
        JMenuItem chooseTemplateItem = new JMenuItem("Choose saved Template...");
        chooseTemplateItem.addActionListener(e -> actions.chooseTemplate());
        templateMenu.add(chooseTemplateItem);

        JMenu relationMatrixMenu = new JMenu("2)RMatrix");
        JMenuItem chooseAgPrefsItem = new JMenuItem("Choose AGprefs file (RMatrix)");
        chooseAgPrefsItem.addActionListener(e -> actions.chooseAgPrefsFile());
        relationMatrixMenu.add(chooseAgPrefsItem);

        JMenu smartPicMenu = new JMenu("3)SmartPic");
        JMenuItem createItem = new JMenuItem("Create SmartPic");
        createItem.addActionListener(e -> actions.createSmartPic());
        smartPicMenu.add(createItem);

        JMenu helpMenu = new JMenu("Help");
        JMenuItem helpDocItem = new JMenuItem("Help -open help doc");
        helpDocItem.addActionListener(e -> actions.showHelpDoc());
        helpMenu.add(helpDocItem);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(templateMenu);
        menuBar.add(relationMatrixMenu);
        menuBar.add(smartPicMenu);
        menuBar.add(helpMenu);
        setJMenuBar(menuBar);

        JPanel content = new JPanel(new GridLayout(4, 1, 0, 6));
        content.setBorder(new EmptyBorder(12, 12, 12, 12));
        templateLabel = new JLabel("Template for shapes: (none chosen)");
        smartPicNameLabel = new JLabel("SmartPic name: (none yet)");
        relationMatrixLabel = new JLabel("RMatrix for AGprefs: (none chosen)");
        statusLabel = new JLabel(" ");
        content.add(templateLabel);
        content.add(smartPicNameLabel);
        content.add(relationMatrixLabel);
        content.add(statusLabel);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(content, BorderLayout.CENTER);

        setPreferredSize(new Dimension(420, 180));
        pack();
        setResizable(false);
    }

    /** Displays the chosen Template's display name. */
    public void setTemplateName(String name) {
        templateLabel.setText("Template for shapes: " + name);
    }

    /**
     * Displays the pending SmartPic name the user gave at Template-selection
     * time (it becomes the created SmartPic's name).
     */
    public void setSmartPicName(String name) {
        smartPicNameLabel.setText("SmartPic name: " + name);
    }

    /** Displays the chosen AGprefs defaults file's label. */
    public void setAgPrefsName(String name) {
        relationMatrixLabel.setText("RMatrix for AGprefs: " + name);
    }

    /** Displays a status line, e.g. the create result. */
    public void setStatus(String status) {
        statusLabel.setText(status);
    }
} // end class CreateSmartPicFrame
