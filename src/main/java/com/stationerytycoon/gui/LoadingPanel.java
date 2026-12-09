package com.stationerytycoon.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import javax.swing.Timer;

public class LoadingPanel extends JPanel {

    private final MainFrame frame;
    private final Timer timer;
    private int progress = 0;
    private int tick = 0;
    private String shopTitle = "STATIONERY TYCOON";

    private static final String[] TIPS = {
        "Arranging pens, notebooks & art supplies on shelves...",
        "Polishing the cash counter & setting up prices...",
        "Opening doors for Dhaka students & artists...",
        "Ready to build your Stationery Empire!"
    };

    public LoadingPanel(MainFrame frame) {
        this.frame = frame;
        this.timer = new Timer(28, e -> {
            tick++;
            progress += 2;
            if (progress >= 100) {
                progress = 100;
                repaint();
                ((Timer) e.getSource()).stop();
                Timer delay = new Timer(250, ev -> frame.enterLiveGameAfterLoading());
                delay.setRepeats(false);
                delay.start();
                return;
            }
            repaint();
        });
    }

    public void startLoading(String shopName) {
        this.shopTitle = (shopName == null || shopName.isEmpty()) ? "STATIONERY TYCOON" : shopName.toUpperCase();
        this.progress = 0;
        this.tick = 0;
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int cx = w / 2;
        int cy = h / 2;

        // 1. Deep Royal Purple Background
        GradientPaint bg = new GradientPaint(0, 0, new Color(36, 26, 68), 0, h, new Color(78, 48, 130));
        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        // 2. Golden Spotlight Cone from top
        Polygon beam = new Polygon(
                new int[]{cx - 50, cx + 50, cx + 240, cx - 240},
                new int[]{60, 60, cy + 120, cy + 120},
                4
        );
        g2.setColor(new Color(255, 238, 120, 48));
        g2.fillPolygon(beam);

        // 3. Cartoon Banner Logo
        g2.setColor(new Color(123, 31, 162));
        g2.fillRoundRect(cx - 230, 55, 460, 74, 24, 24);
        g2.setColor(new Color(255, 213, 79));
        g2.setStroke(new BasicStroke(4f));
        g2.drawRoundRect(cx - 230, 55, 460, 74, 24, 24);

        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(45, 20, 75));
        g2.drawString(shopTitle, cx - fm.stringWidth(shopTitle) / 2 + 2, 102);
        g2.setColor(new Color(255, 235, 59));
        g2.drawString(shopTitle, cx - fm.stringWidth(shopTitle) / 2, 100);

        // 4. Center Stage Platform & Cute Chibi Shopkeeper + Customers
        g2.setColor(new Color(115, 75, 175));
        g2.fillOval(cx - 210, cy + 75, 420, 70);
        g2.setColor(new Color(155, 115, 215));
        g2.drawOval(cx - 210, cy + 75, 420, 70);

        int bounce1 = (int) (Math.sin(tick * 0.25) * 6);
        int bounce2 = (int) (Math.cos(tick * 0.25) * 6);

        drawBigChibi(g2, cx - 110, cy + 65 + bounce1, new Color(30, 136, 229), new Color(255, 213, 79), "Student");
        drawBigChibi(g2, cx, cy + 55 - bounce1, new Color(46, 125, 50), new Color(255, 255, 255), "Shopkeeper");
        drawBigChibi(g2, cx + 110, cy + 65 + bounce2, new Color(156, 39, 176), new Color(255, 138, 101), "Artist");

        // 5. Loading Text & Golden Progress Bar
        String tip = TIPS[Math.min(TIPS.length - 1, progress / 26)];
        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(new Color(230, 225, 255));
        FontMetrics tfm = g2.getFontMetrics();
        g2.drawString(tip, cx - tfm.stringWidth(tip) / 2, h - 135);

        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.setColor(Color.WHITE);
        String loadTxt = "Loading... " + progress + "%";
        g2.drawString(loadTxt, cx - g2.getFontMetrics().stringWidth(loadTxt) / 2, h - 102);

        int barW = 480;
        int barH = 26;
        int bx = cx - barW / 2;
        int by = h - 88;

        g2.setColor(new Color(45, 30, 85));
        g2.fillRoundRect(bx, by, barW, barH, 14, 14);

        int fillW = (int) ((barW - 6) * (progress / 100.0));
        if (fillW > 0) {
            GradientPaint barGrad = new GradientPaint(bx, by, new Color(255, 193, 7), bx, by + barH, new Color(255, 143, 0));
            g2.setPaint(barGrad);
            g2.fillRoundRect(bx + 3, by + 3, fillW, barH - 6, 10, 10);
        }
        g2.setColor(new Color(255, 224, 130));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawRoundRect(bx, by, barW, barH, 14, 14);
    }

    private void drawBigChibi(Graphics2D g2, int x, int y, Color outfit, Color hatColor, String role) {
        g2.setColor(new Color(25, 15, 55, 130));
        g2.fillOval(x - 24, y + 28, 48, 14);

        g2.setColor(new Color(60, 40, 30));
        g2.fillOval(x - 16, y + 22, 13, 10);
        g2.fillOval(x + 3, y + 22, 13, 10);

        g2.setColor(outfit);
        g2.fillRoundRect(x - 18, y - 4, 36, 30, 14, 14);
        g2.setColor(new Color(35, 25, 50));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x - 18, y - 4, 36, 30, 14, 14);

        g2.setColor(new Color(255, 224, 189));
        g2.fillOval(x - 24, y - 44, 48, 44);
        g2.setColor(new Color(35, 25, 50));
        g2.drawOval(x - 24, y - 44, 48, 44);

        g2.setColor(hatColor);
        g2.fillArc(x - 25, y - 48, 50, 28, 0, 180);
        g2.setColor(new Color(35, 25, 50));
        g2.drawArc(x - 25, y - 48, 50, 28, 0, 180);

        g2.setColor(new Color(30, 25, 40));
        g2.fillOval(x - 13, y - 26, 8, 10);
        g2.fillOval(x + 5, y - 26, 8, 10);
        g2.setColor(Color.WHITE);
        g2.fillOval(x - 11, y - 24, 3, 3);
        g2.fillOval(x + 7, y - 24, 3, 3);

        g2.setColor(new Color(255, 138, 128, 170));
        g2.fillOval(x - 19, y - 16, 8, 5);
        g2.fillOval(x + 11, y - 16, 8, 5);
        g2.setColor(new Color(180, 60, 60));
        g2.drawArc(x - 5, y - 17, 10, 7, 180, 180);

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.setColor(Color.WHITE);
        g2.drawString(role, x - g2.getFontMetrics().stringWidth(role) / 2, y + 52);
    }
}