package com.stationerytycoon.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

/** Small helpers so every screen looks the same. */
public final class Ui {

    public static final Color DARK = new Color(33, 47, 90);
    public static final Color ACCENT = new Color(46, 125, 50);
    public static final Color BG = new Color(245, 247, 252);
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 28);
    public static final Font HEADING = new Font("SansSerif", Font.BOLD, 16);
    public static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font MONO = new Font("Monospaced", Font.PLAIN, 13);

    private Ui() {
    }

    public static JButton button(String text, ActionListener action) {
        JButton b = new JButton(text);
        b.setFont(NORMAL);
        b.setFocusPainted(false);
        b.addActionListener(action);
        return b;
    }

    public static JButton bigButton(String text, Color color, ActionListener action) {
        JButton b = button(text, action);
        b.setFont(new Font("SansSerif", Font.BOLD, 16));
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setPreferredSize(new Dimension(220, 42));
        return b;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(TITLE);
        l.setForeground(DARK);
        return l;
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(HEADING);
        l.setForeground(DARK);
        return l;
    }

    public static JPanel page() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(BG);
        p.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        return p;
    }

    public static JTextArea textArea(boolean mono) {
        JTextArea a = new JTextArea();
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(mono ? MONO : NORMAL);
        return a;
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Problem", JOptionPane.ERROR_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Stationery Tycoon", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Names: letters, digits, space and . ' & - only, 1 to 25 characters. Returns null if wrong. */
    public static String cleanName(String text) {
        if (text == null) {
            return null;
        }
        String t = text.trim();
        return t.matches("[\\p{L}0-9 .'&-]{1,25}") ? t : null;
    }
}