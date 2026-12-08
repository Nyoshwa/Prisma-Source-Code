package AccPrisma;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.List;

//Shared sidebar helpers for the teacher and student dashboards: icons on the
//navigation buttons, the round avatar in the user card, and the menu (hamburger)
//toggle that shrinks the sidebar to icons only.
public class SidebarUtil {

    public static void setIcon(Button button, String iconPath) {
        button.setGraphic(Icons.of(iconPath, 22));
        button.setContentDisplay(ContentDisplay.LEFT);
        button.setGraphicTextGap(14);
        button.setFocusTraversable(false); // the active page is marked with the "active" style class instead
    }

    //highlights the page that is open (yellow) and clears the others
    public static void setActive(List<Button> buttons, Button active) {
        for (Button b : buttons) {
            b.getStyleClass().remove("active");
        }
        if (active != null && !active.getStyleClass().contains("active")) {
            active.getStyleClass().add("active");
        }
    }

    public static void setMenuIcon(Button menuButton) {
        menuButton.setGraphic(Icons.of(Icons.MENU, 26));
    }

    //round avatar: a circle with a person icon on top
    public static void fillAvatar(StackPane holder) {
        Circle circle = new Circle(21);
        circle.getStyleClass().add("avatar-circle");
        Node person = Icons.of(Icons.PERSON, 26);
        person.getStyleClass().add("avatar-icon");
        holder.getChildren().setAll(circle, person);
    }

    //compact = true: icons only (narrow sidebar). compact = false: full sidebar again.
    public static void setCompact(VBox sidebar, List<Button> buttons, List<Node> textNodes, boolean compact) {
        if (compact) {
            if (!sidebar.getStyleClass().contains("compact")) {
                sidebar.getStyleClass().add("compact");
            }
        } else {
            sidebar.getStyleClass().remove("compact");
        }
        for (Button b : buttons) {
            b.setContentDisplay(compact ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
        }
        for (Node n : textNodes) {
            n.setVisible(!compact);
            n.setManaged(!compact);
        }
    }
}
