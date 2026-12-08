package AccPrisma;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Popup;
import javafx.util.Duration;

import java.util.List;

//The notification bell shown at the upper left of the student dashboard.
//A red dot on the bell shows that there are unread notifications. Clicking the bell
//opens a list (newest first) with unread ones highlighted; closing the list marks
//everything as read. The data comes from NotificationRepository, so this class only
//draws it. The badge re-checks the repository every few seconds, so it also updates
//by itself right after a notification is created (for example after submitting an
//assessment).
public class NotificationBell extends StackPane {

    //a bell outline (24 x 24 grid), drawn as a shape so it looks the same on every computer
    private static final String BELL_SHAPE =
            "M12 22 c1.1 0 2 -0.9 2 -2 h-4 c0 1.1 0.89 2 2 2 z "
                    + "M18 16 v-5 c0 -3.07 -1.64 -5.64 -4.5 -6.32 V4 c0 -0.83 -0.67 -1.5 -1.5 -1.5 "
                    + "s-1.5 0.67 -1.5 1.5 v0.68 C7.63 5.36 6 7.92 6 11 v5 l-2 2 v1 h16 v-1 l-2 -2 z";

    private static final int REFRESH_SECONDS = 3;

    private final Button bellButton = new Button();
    private final Circle badge = new Circle(5.5); // red dot shown while there are unread notifications
    private final Popup popup = new Popup();
    private final VBox listBox = new VBox(6);
    private final Timeline refresher;

    private String username; // null while nobody is logged in

    public NotificationBell() {
        SVGPath icon = new SVGPath();
        icon.setContent(BELL_SHAPE);
        icon.setFill(Color.WHITE); // white bell on the dark sidebar
        icon.setScaleX(1.2);
        icon.setScaleY(1.2);

        bellButton.setGraphic(icon);
        bellButton.setStyle("-fx-background-color: transparent; -fx-padding: 4 8 4 8; -fx-cursor: hand;");
        bellButton.setTooltip(new Tooltip("Notifications"));
        bellButton.setOnAction(e -> togglePopup());

        badge.setFill(Color.web("#E53935"));
        badge.setStroke(Color.web("#001D3D")); // ring in the sidebar colour so the dot stands out from the bell
        badge.setStrokeWidth(1.5);
        badge.setMouseTransparent(true); // clicks go through to the bell
        badge.setVisible(false);
        StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        StackPane.setMargin(badge, new Insets(3, 7, 0, 0));

        getChildren().addAll(bellButton, badge);
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE); // do not stretch across the sidebar

        popup.setAutoHide(true);
        popup.getContent().add(buildPopupPanel());
        popup.setOnHidden(e -> {
            //opening the list counts as reading it
            if (username != null) {
                NotificationRepository.markAllRead(username);
            }
            refreshBadge();
        });

        refresher = new Timeline(new KeyFrame(Duration.seconds(REFRESH_SECONDS), e -> refreshBadge()));
        refresher.setCycleCount(Timeline.INDEFINITE);
        refresher.play();
    }

    //called when a student logs in (or null when they log out)
    public void setUsername(String username) {
        popup.hide();
        this.username = username;
        refreshBadge();
    }

    //called by the dashboard to lock the bell while an assessment is running
    public void setEnabled(boolean enabled) {
        if (!enabled) {
            popup.hide();
        }
        bellButton.setDisable(!enabled);
    }

    //closes the list if it is open (used when logging out)
    public void hide() {
        popup.hide();
    }

    //updates the red badge from the saved notifications
    public void refreshBadge() {
        int unread = username == null ? 0 : NotificationRepository.unreadCount(username);
        badge.setVisible(unread > 0);
        bellButton.getTooltip().setText(unread > 0 ? "Notifications (" + unread + " unread)" : "Notifications");
    }

    //--- the dropdown list ---

    private void togglePopup() {
        if (popup.isShowing()) {
            popup.hide();
            return;
        }
        if (username == null) {
            return;
        }
        renderList();
        Bounds bounds = bellButton.localToScreen(bellButton.getBoundsInLocal());
        popup.show(bellButton, bounds.getMinX(), bounds.getMaxY() + 4);
    }

    private VBox buildPopupPanel() {
        Label title = new Label("Notifications");
        title.setFont(Font.font("System", FontWeight.BOLD, 14));

        Button markRead = new Button("Mark all as read");
        markRead.setOnAction(e -> {
            if (username != null) {
                NotificationRepository.markAllRead(username);
                renderList();
                refreshBadge();
            }
        });
        Button clear = new Button("Clear all");
        clear.setOnAction(e -> {
            if (username != null) {
                NotificationRepository.clearAll(username);
                renderList();
                refreshBadge();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(6, title, spacer, markRead, clear);
        header.setAlignment(Pos.CENTER_LEFT);

        listBox.setPadding(new Insets(2));
        ScrollPane scroll = new ScrollPane(listBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefHeight(340);
        scroll.setStyle("-fx-background-color: transparent;");

        VBox panel = new VBox(8, header, scroll);
        panel.setPadding(new Insets(10));
        panel.setPrefWidth(380);
        panel.setStyle("-fx-background-color: white; -fx-border-color: #b0bec5; -fx-border-width: 1;");
        panel.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.30)));
        return panel;
    }

    //rebuilds the rows from the saved notifications (newest first)
    private void renderList() {
        listBox.getChildren().clear();
        List<NotificationRecord> notifications = NotificationRepository.getForStudent(username);

        if (notifications.isEmpty()) {
            Label empty = new Label("You have no notifications.");
            empty.setPadding(new Insets(12));
            listBox.getChildren().add(empty);
            return;
        }
        for (NotificationRecord n : notifications) {
            listBox.getChildren().add(buildRow(n));
        }
    }

    private VBox buildRow(NotificationRecord n) {
        Label title = new Label((n.read ? "" : "\u25CF ") + n.title); // a dot marks unread ones
        title.setFont(Font.font("System", n.read ? FontWeight.NORMAL : FontWeight.BOLD, 12));
        title.setWrapText(true);
        title.setMaxWidth(330);

        Label message = new Label(n.message);
        message.setWrapText(true);
        message.setMaxWidth(330);

        Label time = new Label(n.dateTime);
        time.setStyle("-fx-text-fill: gray; -fx-font-size: 10px;");

        VBox row = new VBox(2, title, message, time);
        row.setPadding(new Insets(6, 8, 6, 8));
        row.setStyle(n.read
                ? "-fx-border-color: #eceff1; -fx-border-width: 0 0 1 0;"
                : "-fx-background-color: #e8f2ff; -fx-border-color: #cfe3fb; -fx-border-width: 0 0 1 0;");
        return row;
    }
}