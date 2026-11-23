package com.createfly.studio;

import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.ui.layout.MainWindow;
import com.createfly.studio.ui.modals.StartupDialog;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;
import java.net.URL;

public class CreateFlyStudioApp extends Application {
    @Override
    public void start(Stage stage) {
        StudioContext ctx = new StudioContext();
        ctx.getProjectVm().createNewProject();

        MainWindow mainWindow = new MainWindow(ctx);
        Scene scene = new Scene(mainWindow, 1280, 800);

        URL cssUrl = getClass().getResource("/styles/studio.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        mainWindow.installShortcuts(scene);

        loadStageIcon(stage, "/icons/32x32.png");
        loadStageIcon(stage, "/icons/128x128.png");

        stage.setTitle("Create-Fly Recipe Studio");
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();

        Platform.runLater(() -> StartupDialog.show(stage, ctx));
    }

    private static void loadStageIcon(Stage stage, String resourcePath) {
        try (InputStream is = CreateFlyStudioApp.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                stage.getIcons().add(new Image(is));
            }
        } catch (Exception ignored) {}
    }

    public static void main(String[] args) {
        launch(args);
    }
}
