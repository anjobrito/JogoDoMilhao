package jogodomilhao;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * Reusable, accessible game-show themed dialog.
 *
 * Preserves the original modal showAndWait() semantics. The optional owner
 * keeps the popup on the TV/monitor where the game is actually running.
 * All content wraps or scrolls instead of being cut off on small displays.
 */
public final class GameAlert {
    private static final Pattern MONEY =
            Pattern.compile("R\\$\\s*([0-9][0-9.,]*)", Pattern.CASE_INSENSITIVE);

    private GameAlert() {}

    public static void show(String message) {
        show(null, message);
    }

    public static void show(Stage owner, String message) {
        Stage dialog = createDialog(owner, message);
        dialog.showAndWait();
    }

    // Package-visible to support JavaFX screen and regression tests.
    static Stage createDialog(Stage owner, String message) {
        Rectangle2D visible = screenFor(owner).getVisualBounds();
        double factor = Math.max(0.82, Math.min(1.42,
                Math.min(visible.getWidth() / 1366.0, visible.getHeight() / 768.0)));
        double width = Math.min(visible.getWidth() * 0.84, 710 * factor);
        double height = Math.min(visible.getHeight() * 0.77, 350 * factor);

        Stage dialog = new Stage(StageStyle.TRANSPARENT);
        if (owner != null) dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setResizable(false);
        dialog.setAlwaysOnTop(owner == null);

        MessageData data = parseMessage(message);
        StackPane shell = new StackPane();
        shell.setStyle("-fx-background-color: transparent;");
        shell.setPadding(new Insets(16 * factor));

        VBox card = new VBox(10 * factor);
        card.setId("game-alert-card");
        card.setAlignment(Pos.TOP_CENTER);
        card.setPadding(new Insets(20 * factor, 28 * factor,
                20 * factor, 28 * factor));
        card.setStyle("-fx-background-color: linear-gradient(to bottom,"
                + " #173e7b 0%, #0b2859 28%, #061a3e 66%, #030e28 100%);"
                + " -fx-background-radius: 20;"
                + " -fx-border-color: #d8af56; -fx-border-width: 2.2;"
                + " -fx-border-radius: 20; -fx-border-insets: 0;");
        card.setEffect(new DropShadow(16 * factor, Color.rgb(0, 0, 0, 0.68)));

        Circle emblem = new Circle(19 * factor);
        emblem.setFill(Color.web("#183c70"));
        emblem.setStroke(Color.web("#ffdb89"));
        emblem.setStrokeWidth(2 * factor);
        Label emblemText = new Label("◆");
        emblemText.setFont(Font.font("Arial Black", FontWeight.BOLD, 22 * factor));
        emblemText.setTextFill(Color.web("#ffe5a4"));
        StackPane medallion = new StackPane(emblem, emblemText);

        Label heading = new Label(data.title);
        heading.setId("game-alert-title");
        heading.setFont(Font.font("Arial Black", FontWeight.BOLD, 25 * factor));
        heading.setTextFill(Color.web("#ffe4a5"));
        heading.setWrapText(true);
        heading.setTextAlignment(TextAlignment.LEFT);
        heading.setMaxWidth(Double.MAX_VALUE);

        HBox header = new HBox(15 * factor, medallion, heading);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading, Priority.ALWAYS);

        Region goldLine = new Region();
        goldLine.setPrefHeight(3 * factor);
        goldLine.setMaxHeight(3 * factor);
        goldLine.setMaxWidth(Double.MAX_VALUE);
        goldLine.setStyle("-fx-background-color: linear-gradient(to right,"
                + " #61451e 0%, #f4ce75 35%, #fff2bf 50%, #f1c05c 70%, #61451e 100%);"
                + " -fx-background-radius: 3;");

        Label body = new Label(data.body);
        body.setId("game-alert-message");
        body.setFont(Font.font("Arial", FontWeight.BOLD, 19 * factor));
        body.setTextFill(Color.web("#f0f6ff"));
        body.setWrapText(true);
        body.setTextAlignment(TextAlignment.CENTER);
        body.setAlignment(Pos.CENTER);
        body.setMaxWidth(Double.MAX_VALUE);
        body.setMinHeight(Region.USE_PREF_SIZE);
        body.setPadding(new Insets(9 * factor, 5 * factor, 9 * factor, 5 * factor));

        StackPane bodyWrap = new StackPane(body);
        bodyWrap.setAlignment(Pos.CENTER);
        bodyWrap.setMinHeight(Region.USE_PREF_SIZE);
        ScrollPane bodyScroll = new ScrollPane(bodyWrap);
        bodyScroll.setId("game-alert-scroll");
        bodyScroll.setFitToWidth(true);
        bodyScroll.setPannable(true);
        bodyScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        bodyScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bodyScroll.setFocusTraversable(false);
        bodyScroll.setStyle("-fx-background: transparent;"
                + " -fx-background-color: transparent; -fx-padding: 0;");
        VBox.setVgrow(bodyScroll, Priority.ALWAYS);

        card.getChildren().addAll(header, goldLine, bodyScroll);

        if (data.money != null) {
            Label value = new Label(data.money);
            value.setId("game-alert-value");
            value.setFont(Font.font("Arial Black", FontWeight.BOLD, 30 * factor));
            value.setTextFill(Color.web("#ffe49c"));
            value.setAlignment(Pos.CENTER);
            value.setMaxWidth(Double.MAX_VALUE);
            value.setPadding(new Insets(5 * factor, 10 * factor, 5 * factor, 10 * factor));
            value.setStyle("-fx-background-color: linear-gradient(to bottom,"
                    + " #234978, #10254d); -fx-background-radius: 10;"
                    + " -fx-border-color: #ba8d3c; -fx-border-width: 1.3;"
                    + " -fx-border-radius: 10;");
            card.getChildren().add(value);
        }

        Button ok = new Button("CONTINUAR");
        ok.setId("game-alert-ok");
        ok.setFont(Font.font("Arial Black", FontWeight.BOLD, 16 * factor));
        ok.setPrefSize(176 * factor, 46 * factor);
        ok.setMinSize(176 * factor, 46 * factor);
        ok.setMaxSize(176 * factor, 46 * factor);
        String normal = goldButton(false);
        String hover = goldButton(true);
        ok.setStyle(normal);
        ok.setOnMouseEntered(e -> ok.setStyle(hover));
        ok.setOnMouseExited(e -> ok.setStyle(normal));
        ok.setDefaultButton(true);
        ok.setOnAction(e -> dialog.close());
        card.getChildren().add(ok);

        shell.getChildren().add(card);
        Scene scene = new Scene(shell, width, height, Color.TRANSPARENT);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) dialog.close();
        });
        dialog.setScene(scene);
        dialog.setOnShown(e -> {
            if (owner != null && owner.isShowing()) {
                double centeredX = owner.getX() + (owner.getWidth() - dialog.getWidth()) / 2;
                double centeredY = owner.getY() + (owner.getHeight() - dialog.getHeight()) / 2;
                dialog.setX(Math.max(visible.getMinX(),
                        Math.min(centeredX, visible.getMaxX() - dialog.getWidth())));
                dialog.setY(Math.max(visible.getMinY(),
                        Math.min(centeredY, visible.getMaxY() - dialog.getHeight())));
            } else {
                dialog.setX(visible.getMinX() + (visible.getWidth() - dialog.getWidth()) / 2);
                dialog.setY(visible.getMinY() + (visible.getHeight() - dialog.getHeight()) / 2);
            }
            FadeTransition fade = new FadeTransition(Duration.millis(260), card);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.play();
            ok.requestFocus();
        });
        return dialog;
    }

    private static Screen screenFor(Stage owner) {
        if (owner != null && owner.isShowing()) {
            List<Screen> candidates = Screen.getScreensForRectangle(
                    owner.getX(), owner.getY(),
                    Math.max(1, owner.getWidth()), Math.max(1, owner.getHeight()));
            if (!candidates.isEmpty()) return candidates.get(0);
        }
        return Screen.getPrimary();
    }

    private static String goldButton(boolean highlighted) {
        String face = highlighted
                ? "linear-gradient(to bottom, #fff8ce 0%, #ffe89a 30%, #f3bd42 70%, #b97819 100%)"
                : "linear-gradient(to bottom, #fff0b9 0%, #f7cf68 30%, #db9c28 70%, #9c6012 100%)";
        return "-fx-background-color: "
                + "linear-gradient(to bottom, #533308, #d1a352 45%, #4b2a09), "
                + face + ";"
                + " -fx-background-insets: 0, 2; -fx-background-radius: 11, 9;"
                + " -fx-border-color: #4c2b0b; -fx-border-width: 1;"
                + " -fx-border-radius: 11; -fx-text-fill: #14274d;"
                + " -fx-focus-color: transparent; -fx-faint-focus-color: transparent;"
                + " -fx-cursor: hand;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 7, 0.2, 0, 3);";
    }

    private static final class MessageData {
        final String title;
        final String body;
        final String money;
        MessageData(String title, String body, String money) {
            this.title = title;
            this.body = body;
            this.money = money;
        }
    }

    private static MessageData parseMessage(String raw) {
        String text = raw == null ? "" : raw.trim();
        String lower = text.toLowerCase(new Locale("pt", "BR"));
        String title;
        String prefix = null;
        if (lower.startsWith("você desistiu")) {
            title = "VOCÊ DESISTIU";
            prefix = "Você desistiu!";
        } else if (lower.startsWith("parabéns")) {
            title = "PARABÉNS!";
            prefix = "Parabéns!";
        } else if (lower.startsWith("resposta errada")) {
            title = "RESPOSTA INCORRETA";
            prefix = "Resposta errada!";
        } else if (lower.startsWith("tempo esgotado")) {
            title = "TEMPO ESGOTADO";
            prefix = "Tempo esgotado!";
        } else {
            title = "SHOW DO MILHÃO";
        }
        if (prefix != null && text.length() >= prefix.length()
                && text.regionMatches(true, 0, prefix, 0, prefix.length())) {
            text = text.substring(prefix.length()).trim();
        }

        String money = null;
        Matcher matcher = MONEY.matcher(text);
        int from = -1, to = -1;
        while (matcher.find()) {
            from = matcher.start();
            to = matcher.end();
            try {
                String numeric = matcher.group(1).replace(".", "").replace(",", "");
                long amount = Long.parseLong(numeric);
                money = "R$ " + NumberFormat.getIntegerInstance(
                        new Locale("pt", "BR")).format(amount);
            } catch (NumberFormatException ignored) {
                money = matcher.group();
            }
        }
        if (money != null && from >= 0) {
            // The payout stays visible in a dedicated, high-contrast gold plaque.
            text = (text.substring(0, from) + text.substring(to)).trim();
        }
        if (text.isEmpty()) text = "Pressione CONTINUAR para prosseguir.";
        return new MessageData(title, text, money);
    }
}
