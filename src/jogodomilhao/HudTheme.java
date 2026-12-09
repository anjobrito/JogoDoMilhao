package jogodomilhao;

import java.util.ArrayList;
import java.util.List;
import javafx.animation.Animation;
import javafx.animation.RotateTransition;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

/**
 * Presentation-only JavaFX 8 theme for the game show.
 * No assets, questions, media players or game rules are modified here.
 */
public final class HudTheme {
    private HudTheme() {}

    public static final String QUESTION =
            "-fx-background-color: linear-gradient(to bottom, #163467, #061733 75%, #020c20);"
          + " -fx-background-radius: 16; -fx-background-insets: 0;"
          + " -fx-border-color: #d6ae54; -fx-border-width: 2;"
          + " -fx-border-radius: 16; -fx-border-insets: 0;"
          + " -fx-effect: dropshadow(gaussian, rgba(1,5,18,0.7), 11, 0.24, 0, 4);";

    public static final String PANEL =
            "-fx-background-color: linear-gradient(to bottom, rgba(10,32,74,0.95), rgba(2,10,30,0.96));"
          + " -fx-background-radius: 13; -fx-border-color: #9e7b38;"
          + " -fx-border-width: 1.4; -fx-border-radius: 13;"
          + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.6), 10, 0.2, 0, 4);";

    public static String answerStyle(String state) {
        String inner, border, color;
        switch (state) {
            case "hover":
                inner = "linear-gradient(to bottom, #315a9a, #123467 72%, #081e40)";
                border = "#f5cc67"; color = "#fff4d7"; break;
            case "selected":
                inner = "linear-gradient(to bottom, #fff0af, #edb937 48%, #a96a13)";
                border = "#ffebad"; color = "#192746"; break;
            case "correct":
                inner = "linear-gradient(to bottom, #39b977, #10694a 72%, #0a4632)";
                border = "#adf4c4"; color = "#ffffff"; break;
            case "wrong":
                inner = "linear-gradient(to bottom, #8b8792, #414557 72%, #232b3e)";
                border = "#a5a8b2"; color = "#ffffff"; break;
            case "blink":
                inner = "linear-gradient(to bottom, #b7dbb8, #24673d)";
                border = "#def9a1"; color = "#102918"; break;
            default:
                inner = "linear-gradient(to bottom, #18396e, #0c2855 67%, #071a3a)";
                border = "#b38a3a"; color = "#ffffff"; break;
        }
        return "-fx-background-color: " + inner + ";"
                + " -fx-background-radius: 12; -fx-background-insets: 0;"
                + " -fx-border-color: " + border + "; -fx-border-width: 1.5;"
                + " -fx-border-radius: 12; -fx-border-insets: 0;"
                + " -fx-text-fill: " + color + ";"
                + " -fx-focus-color: transparent; -fx-faint-focus-color: transparent;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.42), 6, 0.17, 0, 2);"
                + " -fx-cursor: hand;";
    }

    public static Button helpButton(String label, String kind) {
        Button result = new Button(label);
        result.setGraphic(icon(kind));
        result.setGraphicTextGap(10);
        result.setContentDisplay(ContentDisplay.LEFT);
        result.setAlignment(Pos.CENTER);
        result.setFont(Font.font("Arial Black", FontWeight.BOLD, 15));
        result.setMinHeight(49);
        result.setMaxHeight(58);
        // The university label used to be truncated ("Universitár...").
        // Reserve the full text + icon width; FlowPane wraps on narrow TVs.
        javafx.scene.text.Text measure = new javafx.scene.text.Text(label);
        measure.setFont(result.getFont());
        double textWidth = Math.ceil(measure.getLayoutBounds().getWidth());
        double iconWidth = Math.ceil(result.getGraphic().getBoundsInParent().getWidth());
        double minimum = "university".equals(kind) ? 252.0 : 176.0;
        double exactWidth = Math.max(minimum, textWidth + iconWidth + 10 + 44);
        result.setMinWidth(exactWidth);
        result.setPrefWidth(exactWidth);
        result.setMaxWidth(exactWidth);
        result.setTooltip(new javafx.scene.control.Tooltip(label));
        result.setTextFill(Color.web("#fff6d9"));
        final String normal = helpStyle(kind, false);
        final String bright = helpStyle(kind, true);
        result.setStyle(normal);
        result.setOnMouseEntered(e -> {
            if (!result.isDisabled()) {
                result.setStyle(bright);
                result.setScaleY(1.035);
            }
        });
        result.setOnMouseExited(e -> {
            result.setStyle(normal);
            result.setScaleY(1.0);
        });
        return result;
    }

    public static final class RegionSize {
        public static final double MIN_HELP_WIDTH = 150;
        private RegionSize() {}
    }

    private static String helpStyle(String kind, boolean glow) {
        String face;
        if ("skip".equals(kind)) face = "linear-gradient(to bottom, #3c71ba, #133a81 65%, #09245b)";
        else if ("university".equals(kind)) face = "linear-gradient(to bottom, #277e8b, #105063 68%, #083143)";
        else if ("leave".equals(kind)) face = "linear-gradient(to bottom, #904652, #5e223d 65%, #35142d)";
        else face = "linear-gradient(to bottom, #6352a6, #2e276c 70%, #171648)";
        return "-fx-background-color: "
                + "linear-gradient(to bottom, #fff0ac, #9a6720 75%, #51330d), "
                + face + ";"
                + " -fx-background-insets: 0, 2; -fx-background-radius: 13, 11;"
                + " -fx-border-color: " + (glow ? "#fff3c1" : "#cda750") + ";"
                + " -fx-border-width: " + (glow ? "2.2" : "1.1") + ";"
                + " -fx-border-radius: 13; -fx-border-insets: 0;"
                + " -fx-text-fill: #fff7e3;"
                + " -fx-focus-color: transparent; -fx-faint-focus-color: transparent;"
                + " -fx-cursor: hand; -fx-padding: 7 11 7 9;"
                + " -fx-effect: dropshadow(gaussian, "
                + (glow ? "rgba(243,195,97,0.55), 12, 0.34, 0, 2"
                        : "rgba(0,0,0,0.62), 9, 0.22, 0, 3") + ");";
    }

    /**
     * Vector drawings stay crisp at 720p, 1080p and 4K, unlike emoji glyphs.
     */
    private static Node icon(String kind) {
        Group art = new Group();
        Color gold = Color.web("#ffe2a1");
        Color light = Color.web("#ffffff");
        if ("skip".equals(kind)) {
            // Leaping rabbit: two ears, head, body and tail.
            Ellipse ear1 = new Ellipse(18, 7, 3.2, 9);
            ear1.setRotate(-23); ear1.setFill(gold);
            Ellipse ear2 = new Ellipse(25, 8, 3.2, 9);
            ear2.setRotate(12); ear2.setFill(light);
            Ellipse body = new Ellipse(14, 26, 11, 7);
            body.setRotate(-22); body.setFill(gold);
            Circle head = new Circle(22, 20, 7.5, light);
            Circle tail = new Circle(4, 25, 4.3, light);
            Circle eye = new Circle(25, 18, 1.25, Color.web("#112954"));
            Line movement = new Line(1, 33, 12, 33);
            movement.setStroke(gold); movement.setStrokeWidth(2.2);
            art.getChildren().addAll(ear1, ear2, body, tail, head, eye, movement);
        } else if ("university".equals(kind)) {
            Polygon mortar = new Polygon(2.0, 12.0, 18.0, 4.0, 34.0, 12.0, 18.0, 20.0);
            mortar.setFill(gold);
            Polygon brim = new Polygon(10.0, 19.0, 26.0, 19.0, 26.0, 26.0, 18.0, 30.0, 10.0, 26.0);
            brim.setFill(light);
            Line tassel = new Line(32, 14, 32, 29);
            tassel.setStroke(light); tassel.setStrokeWidth(2);
            Circle end = new Circle(32, 30, 2.5, gold);
            art.getChildren().addAll(mortar, brim, tassel, end);
        } else if ("leave".equals(kind)) {
            // Prize money bag: withdrawal is a cash-out action.
            Polygon bag = new Polygon(10.0, 14.0, 27.0, 14.0, 34.0, 30.0,
                    31.0, 35.0, 6.0, 35.0, 3.0, 30.0);
            bag.setFill(gold);
            Polygon knot = new Polygon(12.0, 7.0, 24.0, 7.0, 21.0, 13.0, 15.0, 13.0);
            knot.setFill(light);
            Line string = new Line(11, 15, 27, 15);
            string.setStroke(Color.web("#63370d")); string.setStrokeWidth(2);
            Line money = new Line(11, 25, 27, 25);
            money.setStroke(Color.web("#63370d")); money.setStrokeWidth(2.5);
            art.getChildren().addAll(bag, knot, string, money);
        } else {
            // 50:50: a divided coin, with the wrong half crossed out.
            Circle coin = new Circle(18, 19, 15);
            coin.setFill(Color.TRANSPARENT); coin.setStroke(gold); coin.setStrokeWidth(3);
            Line split = new Line(18, 5, 18, 33);
            split.setStroke(light); split.setStrokeWidth(2);
            Line x1 = new Line(23, 15, 30, 23);
            Line x2 = new Line(30, 15, 23, 23);
            x1.setStroke(gold); x2.setStroke(gold);
            x1.setStrokeWidth(2.2); x2.setStrokeWidth(2.2);
            Circle alive = new Circle(11, 19, 3.2, light);
            art.getChildren().addAll(coin, split, x1, x2, alive);
        }
        art.setMouseTransparent(true);
        art.setScaleX(0.86);
        art.setScaleY(0.86);
        return art;
    }

    public static final class AnimatedBackdrop extends StackPane {
        private final List<Animation> animations = new ArrayList<>();
        private final Group[] groups = new Group[2];

        public AnimatedBackdrop() {
            setStyle("-fx-background-color: radial-gradient(center 50% 35%, radius 85%,"
                    + " #173b72 0%, #071a3c 52%, #010713 100%);");
            setMouseTransparent(true);
            for (int layer = 0; layer < 2; layer++) {
                Group geometry = new Group();
                groups[layer] = geometry;
                double radius = layer == 0 ? 205 : 120;
                int corners = layer == 0 ? 12 : 8;
                Color color = layer == 0
                        ? Color.web("#5bbde2", 0.17)
                        : Color.web("#f2c46a", 0.13);
                for (int ring = 1; ring <= 4; ring++) {
                    double r = radius * ring / 4.0;
                    for (int n = 0; n < corners; n++) {
                        double a = Math.PI * 2 * n / corners;
                        double b = Math.PI * 2 * (n + 1) / corners;
                        Line edge = new Line(
                                Math.cos(a) * r, Math.sin(a) * r,
                                Math.cos(b) * r, Math.sin(b) * r);
                        edge.setStroke(color);
                        edge.setStrokeWidth(ring == 4 ? 1.4 : 0.9);
                        geometry.getChildren().add(edge);
                        if (ring > 1 && (n % 2 == 0)) {
                            Line spoke = new Line(
                                    Math.cos(a) * r, Math.sin(a) * r,
                                    Math.cos(a + Math.PI / corners) * (r - radius / 4),
                                    Math.sin(a + Math.PI / corners) * (r - radius / 4));
                            spoke.setStroke(color);
                            spoke.setStrokeWidth(0.8);
                            geometry.getChildren().add(spoke);
                        }
                    }
                }
                getChildren().add(geometry);
                RotateTransition spin = new RotateTransition(
                        Duration.seconds(layer == 0 ? 64 : 43), geometry);
                spin.setByAngle(layer == 0 ? 360 : -360);
                spin.setCycleCount(Animation.INDEFINITE);
                spin.play();
                animations.add(spin);
            }
        }

        public void resizePattern(double width, double height) {
            // Proportional scaling, no distortion on 4:3 or ultrawide TVs.
            double scale = Math.max(0.65, Math.min(2.5,
                    Math.min(width / 1280.0, height / 720.0)));
            for (Group group : groups) {
                group.setScaleX(scale);
                group.setScaleY(scale);
            }
        }

        public void stop() {
            for (Animation animation : animations) animation.stop();
        }
    }
}
