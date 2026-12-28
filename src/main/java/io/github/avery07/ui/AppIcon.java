package io.github.avery07.ui;

import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * The app's icon for window title bars and the taskbar, in several sizes so the system can pick
 * the sharpest. The images are drawn by {@code packaging/IconGenerator.java}.
 */
public final class AppIcon {

    private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};
    private static List<Image> images; // loaded on first use, then shared by every window

    private AppIcon() {
    }

    public static void applyTo(Stage stage) {
        if (images == null) {
            images = load();
        }
        stage.getIcons().setAll(images);
    }

    public static void applyTo(Alert alert) {
        applyTo((Stage) alert.getDialogPane().getScene().getWindow());
    }

    private static List<Image> load() {
        List<Image> loaded = new ArrayList<>();
        for (int size : SIZES) {
            var url = AppIcon.class.getResource("/icon/icon-" + size + ".png");
            if (url != null) {
                loaded.add(new Image(url.toExternalForm()));
            }
        }
        return loaded;
    }
}
