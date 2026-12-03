package ui;

// imports (dependencies)
import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

// visit tab (wireframe screen C). just a placeholder until visits get built after Part 2
public class VisitPanel extends JPanel {

    public VisitPanel() {
        super(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14)); // space around the edges

        // stacks the title and note top to bottom
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(UiKit.title("Patient visit", 16f));
        body.add(Box.createVerticalStrut(8));
        body.add(UiKit.muted("Coming after the prototype. This screen will show the selected patient's "
                + "visit, staff, care history, and a Complete visit button."));

        // puts it in a white card at the top (NORTH keeps it from stretching down the whole screen)
        add(UiKit.card(body), BorderLayout.NORTH);
    }
}
