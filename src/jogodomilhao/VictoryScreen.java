package jogodomilhao;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Dedicated full-screen million-prize result. No blocking modal dialog.
 * Uses JavaFX 8 vector artwork, so the golden ingot and confetti are crisp on
 * monitors, projectors, 4:3 televisions and 4K screens.
 */
public final class VictoryScreen {
    private VictoryScreen() {}

    private static final class Confetti {
        final Rectangle shape;
        final double speed;
        final double drift;
        final double phase;

        Confetti(Rectangle shape, double speed, double drift, double phase) {
            this.shape = shape;
            this.speed = speed;
            this.drift = drift;
            this.phase = phase;
        }
    }

    public static void show(Stage stage, String language, Runnable restart, Runnable menu) {
        final boolean english = "en".equals(language);
        final HudTheme.AnimatedBackdrop background = new HudTheme.AnimatedBackdrop();

        StackPane root = new StackPane();
        root.getChildren().add(background);
        root.setStyle("-fx-background-color: #06152c;");

        VBox card = new VBox(12);
        card.setId("victory-card");
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(24, 33, 26, 33));
        card.setMaxWidth(780);
        card.setPrefWidth(780);
        // StackPane otherwise stretches the VBox to the full scene height;
        // scaling that stretched height clips the card on 720p TVs.
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle("-fx-background-color: linear-gradient(to bottom,"
                + " rgba(21,58,112,0.97), rgba(3,16,41,0.98));"
                + " -fx-background-radius: 25; -fx-border-radius: 25;"
                + " -fx-border-color: #e0b55b; -fx-border-width: 2.5;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.78), 24, 0.35, 0, 9);");

        Label heading = new Label(english ? "CONGRATULATIONS!" : "PARABÉNS!");
        heading.setId("victory-title");
        heading.setFont(Font.font("Arial Black", FontWeight.BOLD, 43));
        heading.setTextFill(Color.web("#ffe29a"));
        heading.setTextAlignment(TextAlignment.CENTER);
        heading.setWrapText(true);

        Label description = new Label(english
                ? "YOU REACHED THE TOP PRIZE!"
                : "VOCÊ CONQUISTOU O PRÊMIO MÁXIMO!");
        description.setFont(Font.font("Arial Black", FontWeight.BOLD, 20));
        description.setTextFill(Color.web("#ffffff"));
        description.setWrapText(true);
        description.setTextAlignment(TextAlignment.CENTER);

        Pane bullion = createGoldBar(english);
        bullion.setId("victory-gold-bar");
        bullion.setPrefSize(570, 215);
        bullion.setMinSize(570, 215);
        bullion.setMaxSize(570, 215);

        Label message = new Label(english
                ? "An unforgettable million-dollar performance!"
                : "Uma conquista digna de um grande campeão!");
        message.setFont(Font.font("Arial", FontWeight.BOLD, 19));
        message.setTextFill(Color.web("#dcecff"));
        message.setWrapText(true);
        message.setTextAlignment(TextAlignment.CENTER);

        Button again = victoryButton(english ? "PLAY AGAIN" : "JOGAR NOVAMENTE");
        again.setId("victory-play-again");
        Button toMenu = victoryButton(english ? "MAIN MENU" : "MENU INICIAL");
        toMenu.setId("victory-menu");
        HBox actions = new HBox(16, again, toMenu);
        actions.setAlignment(Pos.CENTER);

        card.getChildren().addAll(heading, description, bullion, message, actions);
        StackPane.setAlignment(card, Pos.CENTER);
        root.getChildren().add(card);

        // Confetti is drawn ABOVE the card, but never intercepts any clicks.
        Pane particles = new Pane();
        particles.setId("victory-confetti");
        particles.setMouseTransparent(true);
        particles.setPickOnBounds(false);
        root.getChildren().add(particles);

        Scene scene = new Scene(root, 1100, 700);
        // Refine the fit once JavaFX has measured wrapped text and the ingot;
        // the layout dimensions are unaffected by the scale transform.
        card.layoutBoundsProperty().addListener((obs, before, after) ->
                resize(card, bullion, background, scene.getWidth(), scene.getHeight()));
        final List<Confetti> confetti = new ArrayList<>();
        final Random random = new Random(32179);
        final Color[] colors = {
            Color.web("#ffe6a3"), Color.web("#f0bb43"), Color.web("#ffffff"),
            Color.web("#3cc4ec"), Color.web("#416ede"), Color.web("#e7a452")
        };
        for (int i = 0; i < 72; i++) {
            Rectangle piece = new Rectangle(4 + random.nextInt(7),
                    7 + random.nextInt(9));
            piece.setArcWidth(1.5);
            piece.setArcHeight(1.5);
            piece.setFill(colors[i % colors.length]);
            piece.setOpacity(0.83);
            piece.setRotate(random.nextInt(180));
            particles.getChildren().add(piece);
            confetti.add(new Confetti(piece, 1.5 + random.nextDouble() * 2.5,
                    0.5 + random.nextDouble() * 1.5, random.nextDouble() * 6.28));
        }
        final double[] frames = {0.0};
        Timeline rain = new Timeline(new KeyFrame(Duration.millis(50), event -> {
            double w = Math.max(400, particles.getWidth());
            double h = Math.max(300, particles.getHeight());
            frames[0]++;
            for (int i = 0; i < confetti.size(); i++) {
                Confetti p = confetti.get(i);
                Rectangle piece = p.shape;
                if (frames[0] == 1) {
                    piece.setLayoutX(random.nextDouble() * w);
                    piece.setLayoutY(-random.nextDouble() * h);
                }
                piece.setLayoutY(piece.getLayoutY() + p.speed);
                piece.setTranslateX(Math.sin(frames[0] * 0.046 + p.phase) * p.drift * 9);
                piece.setRotate(piece.getRotate() + (i % 2 == 0 ? 2.1 : -2.1));
                if (piece.getLayoutY() > h + 20) {
                    piece.setLayoutY(-20 - random.nextDouble() * 150);
                    piece.setLayoutX(random.nextDouble() * w);
                }
            }
        }));
        rain.setCycleCount(Animation.INDEFINITE);

        Runnable cleanup = () -> {
            rain.stop();
            background.stop();
        };
        again.setOnAction(e -> {
            cleanup.run();
            restart.run();
        });
        toMenu.setOnAction(e -> {
            cleanup.run();
            menu.run();
        });

        scene.widthProperty().addListener((obs, oldValue, newValue) ->
                resize(card, bullion, background, scene.getWidth(), scene.getHeight()));
        scene.heightProperty().addListener((obs, oldValue, newValue) ->
                resize(card, bullion, background, scene.getWidth(), scene.getHeight()));
        stage.setScene(scene);
        stage.setTitle(english ? "Winner - Million Prize" : "Show do Milhão - Vitória");
        stage.setFullScreen(true);
        stage.setFullScreenExitHint("");
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        stage.show();
        resize(card, bullion, background, scene.getWidth(), scene.getHeight());

        card.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(800), card);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
        ScaleTransition entrance = new ScaleTransition(Duration.millis(700), card);
        // A short celebration pulse; scaling is then managed responsively.
        entrance.setFromX(card.getScaleX() * 0.92);
        entrance.setFromY(card.getScaleY() * 0.92);
        entrance.setToX(card.getScaleX());
        entrance.setToY(card.getScaleY());
        entrance.play();
        rain.play();
    }

    private static void resize(VBox card, Pane gold, HudTheme.AnimatedBackdrop background,
                               double width, double height) {
        // Scale the actual preferred size, not the full monitor height.
        // This keeps the whole scene (including both actions) visible on
        // 800x600, 720p, 4:3, 1080p and 4K televisions.
        // VBox.prefHeight() may underestimate the final CSS/layout size
        // of wrapped labels and buttons. Use the *actual* layout bounds
        // whenever available, with breathing room for window decorations.
        double contentHeight = Math.max(card.prefHeight(780),
                card.getLayoutBounds().getHeight());
        double contentWidth = Math.max(780, card.getLayoutBounds().getWidth());
        double widthScale = (Math.max(400, width) - 60) / contentWidth;
        double heightScale = (Math.max(300, height) - 65)
                / Math.max(1, contentHeight * 1.04);
        double factor = Math.max(0.35, Math.min(1.65,
                Math.min(widthScale, heightScale)));
        card.setScaleX(factor);
        card.setScaleY(factor);
        background.resizePattern(width, height);
    }

    private static Button victoryButton(String text) {
        Button b = new Button(text);
        b.setFont(Font.font("Arial Black", FontWeight.BOLD, 16));
        b.setPrefSize(226, 52);
        b.setMinSize(226, 52);
        b.setStyle(metal(false));
        b.setOnMouseEntered(e -> b.setStyle(metal(true)));
        b.setOnMouseExited(e -> b.setStyle(metal(false)));
        return b;
    }

    private static String metal(boolean bright) {
        return "-fx-background-color: linear-gradient(to bottom, #4e300b,"
                + " #d8a03e 32%, #6c430f), "
                + (bright
                ? "linear-gradient(to bottom, #fff7c8, #ffe17e 55%, #d08c22)"
                : "linear-gradient(to bottom, #fff0ac, #e5b951 55%, #a9701d)")
                + "; -fx-background-insets: 0, 2;"
                + " -fx-background-radius: 12, 10; -fx-border-radius: 12;"
                + " -fx-border-color: #53300d; -fx-border-width: 1;"
                + " -fx-text-fill: #132751; -fx-focus-color: transparent;"
                + " -fx-faint-focus-color: transparent; -fx-cursor: hand;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 8, 0.18, 0, 3);";
    }

    private static Pane createGoldBar(boolean english) {
        Pane p = new Pane();
        p.setMouseTransparent(true);
        LinearGradient faceGold = new LinearGradient(0, 0, 0.9, 1, true,
                CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#fff9d6")),
                new Stop(0.23, Color.web("#ffe777")),
                new Stop(0.61, Color.web("#e5ab2f")),
                new Stop(1, Color.web("#a66a17")));
        Polygon back = new Polygon(30.0, 58.0, 474.0, 58.0,
                552.0, 105.0, 520.0, 190.0, 57.0, 190.0);
        back.setFill(Color.web("#633b0c"));
        Polygon top = new Polygon(75.0, 26.0, 469.0, 26.0,
                525.0, 74.0, 28.0, 74.0);
        top.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#fffce0")), new Stop(0.5, Color.web("#f3c55b")),
                new Stop(1, Color.web("#ad6b16"))));
        Polygon right = new Polygon(525.0, 74.0, 552.0, 105.0,
                520.0, 190.0, 499.0, 156.0);
        right.setFill(Color.web("#a66b1e"));
        Polygon front = new Polygon(28.0, 74.0, 525.0, 74.0,
                499.0, 172.0, 50.0, 172.0);
        front.setFill(faceGold);
        front.setStroke(Color.web("#ffeaa5"));
        front.setStrokeWidth(2);
        front.setEffect(new DropShadow(17, Color.rgb(0, 0, 0, 0.58)));
        Label stamp = new Label(english ? "1 MILLION" : "1 MILHÃO");
        stamp.setId("victory-gold-stamp");
        stamp.setFont(Font.font("Arial Black", FontWeight.BOLD, 43));
        stamp.setTextFill(Color.web("#754208"));
        stamp.setLayoutX(154);
        stamp.setLayoutY(91);
        stamp.setStyle("-fx-effect: dropshadow(gaussian, rgba(255,251,211,0.9), 2, 0.2, 0, 2);");
        p.getChildren().addAll(back, top, right, front, stamp);
        return p;
    }
}
