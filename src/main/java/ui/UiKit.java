package ui;

// imports (other files)
import model.Patient;
import model.TreatmentRecord;

// imports (dependencies)
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.HeadlessException;
import java.awt.Toolkit;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.util.List;

// shared look for every screen (colors, white cards, titles, and gray helper text) so they all match
final class UiKit {
    // colors from our wireframes
    static final Color BORDER = new Color(0xDDE1E6);    // thin gray lines around cards and bars
    static final Color MUTED = new Color(0x6B7280);     // gray helper text
    static final Color ERROR = new Color(0xB71C1C);     // red for error messages
    static final Color SUCCESS = new Color(0x1B5E20);   // green for "it worked" messages
    static final Color ROW_TINT = new Color(0xF3F4F6);  // light gray behind the lane header rows
    static final Color HIGHLIGHT = new Color(0xE3ECFA); // light blue for whatever is selected

    // only static helpers, so nobody needs to create a UiKit
    private UiKit() {
    }

    // makes a white box with a thin border (like the cards in the wireframes) and puts the body inside it
    static JPanel card(JComponent body) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        makePanelsClear(body);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // panels are gray by default, so this makes every panel inside a card see-through and the white shows
    private static void makePanelsClear(Component component) {
        if (component instanceof JPanel) {
            ((JPanel) component).setOpaque(false);
        }
        // goes through the children too, so panels inside panels get cleared
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                makePanelsClear(child);
            }
        }
    }

    // bold title text at the given size
    static JLabel title(String text, float size) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, size));
        return label;
    }

    // smaller gray text for notes and hints
    static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(label.getFont().deriveFont(12f));
        return label;
    }

    // gray text that wraps onto more lines instead of getting cut off
    static JLabel mutedWrapped(String text, int widthPx) {
        return muted(wrap(text, widthPx));
    }

    // wraps text to about this many pixels wide (JLabels only wrap when the text is HTML)
    static String wrap(String text, int widthPx) {
        return "<html><div style='width:" + cssWidth(widthPx) + "px'>" + escapeHtml(text) + "</div></html>";
    }

    // Swing's HTML counts pixels at 72 per inch but most screens use 96, so a plain "200px" comes out
    // about a third wider and gets cut off. this converts to the number Swing expects
    private static int cssWidth(int screenPx) {
        int dpi = 96;
        try {
            dpi = Toolkit.getDefaultToolkit().getScreenResolution();
        } catch (HeadlessException e) {
            // no screen (like when tests run), so keep the common default
        }
        return Math.max(1, screenPx * 72 / dpi);
    }

    // a label on top with the field under it, like the intake wireframe
    static JPanel labeled(String label, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.add(new JLabel(label), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    // blue main-action button (the style line only works with FlatLaf, otherwise it's a normal button)
    static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.putClientProperty("FlatLaf.style", "background: #2F6DB5; foreground: #FFFFFF; font: bold");
        return button;
    }

    // name the way the wireframes show it, like "MILLER, Jordan"
    static String displayName(Patient p) {
        return p.getLastName().toUpperCase() + ", " + p.getFirstName();
    }

    // arrival hour as a time, like 8 -> "08:00"
    static String hour(int arrivalHour) {
        return String.format("%02d:00", arrivalHour);
    }

    // one care record as a short line, like "ECG  ·  S05  ·  14:06". the time is cut out of the timestamp,
    // which works for both "2026-12-13 14:06" and "2026-12-13T14:06:31"
    static String careLine(TreatmentRecord record) {
        String time = record.getTimestamp() == null ? "" : record.getTimestamp();
        if (time.length() >= 16) {
            time = time.substring(11, 16);
        }
        String who = record.getPerformedBy() == null ? "" : "  \u00b7  " + record.getPerformedBy();
        return escapeHtml(record.getTreatmentName()) + who + (time.isEmpty() ? "" : "  \u00b7  " + time);
    }

    // the newest few care records stacked as lines, or "None yet". the list comes in newest first
    static String careList(List<TreatmentRecord> care, int max) {
        if (care.isEmpty()) {
            return "None yet";
        }
        StringBuilder html = new StringBuilder("<html>");
        for (int i = 0; i < care.size() && i < max; i++) {
            html.append(i == 0 ? "" : "<br>").append(careLine(care.get(i)));
        }
        if (care.size() > max) {
            html.append("<br>and ").append(care.size() - max).append(" more");
        }
        return html.append("</html>").toString();
    }

    // typed text can end up inside HTML labels, so this stops characters like < from being read as tags
    static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
