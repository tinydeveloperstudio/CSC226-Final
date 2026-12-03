package ui;

// imports (dependencies)
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

// names, colors, and the little numbered badges for the four triage lanes. the sidebar, dashboard,
// and patient tab all use this so every screen shows the lanes the same way as the wireframes
final class TriageLevels {
    static final int LOWEST = 1;
    static final int HIGHEST = 4;

    // only static helpers, so nobody needs to create one
    private TriageLevels() {
    }

    // lane name, like 1 -> "Immediate"
    static String name(int level) {
        switch (level) {
            case 1: return "Immediate";
            case 2: return "Emergent";
            case 3: return "Urgent";
            case 4: return "Non-urgent";
            default: return "Unknown";
        }
    }

    // number and name together, like "3 Urgent"
    static String label(int level) {
        return level + " " + name(level);
    }

    // text color for each lane, dark enough to read on white
    static Color textColor(int level) {
        switch (level) {
            case 1: return new Color(0xC62828); // red
            case 2: return new Color(0xD84315); // orange
            case 3: return new Color(0x8D6E00); // dark yellow
            case 4: return new Color(0x2E7D32); // green
            default: return Color.DARK_GRAY;
        }
    }

    // fill color for the numbered badge, matching the wireframe lanes
    static Color badgeColor(int level) {
        switch (level) {
            case 1: return new Color(0xD32F2F);
            case 2: return new Color(0xEF6C00);
            case 3: return new Color(0xF9B200);
            case 4: return new Color(0x2E7D32);
            default: return Color.GRAY;
        }
    }

    // small badge for tables, labels, and buttons
    static Icon badge(int level) {
        return new BadgeIcon(level, 18);
    }

    // bigger badge for the next patient card
    static Icon bigBadge(int level) {
        return new BadgeIcon(level, 28);
    }

    // draws a rounded colored square with the lane number in it. anything that takes an Icon can show it
    private static final class BadgeIcon implements Icon {
        private final int level;
        private final int size;

        BadgeIcon(int level, int size) {
            this.level = level;
            this.size = size;
        }

        // Swing calls this whenever the badge needs to be drawn
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create(); // a copy, so our settings don't leak into other drawing
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // smooth edges
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // the colored square
            g2.setColor(badgeColor(level));
            g2.fillRoundRect(x, y, size, size, 5, 5);

            // the number, centered (dark on the yellow badge so it's readable, white on the rest)
            g2.setColor(level == 3 ? new Color(0x3E2723) : Color.WHITE);
            g2.setFont(c.getFont().deriveFont(Font.BOLD, size * 0.6f));
            FontMetrics fm = g2.getFontMetrics();
            String text = String.valueOf(level);
            int textX = x + (size - fm.stringWidth(text)) / 2;
            int textY = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, textX, textY);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
