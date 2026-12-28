package roppa.ui;

import java.net.URL;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import roppa.db.PenggunaDao;

public class RoppaApp extends Application {

    private final PenggunaDao penggunaDao = new PenggunaDao();
    private Stage primaryStage;
    private Scene loginScene;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        this.loginScene = buildLoginScene();

        stage.setTitle("ROPPA - Sistem Pengelolaan Pesanan");
        stage.setScene(this.loginScene);
        stage.setMinWidth(960);
        stage.setMinHeight(640);
        stage.show();
    }

    private Scene buildLoginScene() {
        Image logoImage = new Image(
                RoppaApp.class.getResourceAsStream("logo-roppa.png"));

        ImageView logoView = new ImageView(logoImage);
        logoView.setFitWidth(110);
        logoView.setFitHeight(110);
        logoView.setPreserveRatio(true);

        Label title = new Label("Masuk ke ROPPA");
        title.getStyleClass().add("card-title");

        Label subtitle = new Label("Sistem Pengelolaan Pesanan · Lombok 21");
        subtitle.getStyleClass().add("card-sub");

        VBox header = new VBox(10, logoView, title, subtitle);
        header.setAlignment(Pos.CENTER);

        Label lblUser = new Label("Username");
        lblUser.getStyleClass().add("field-label");
        TextField txtUser = new TextField();
        txtUser.setPromptText("Masukkan username (contoh: kasir)");
        txtUser.getStyleClass().add("input-field");
        VBox userBox = new VBox(5, lblUser, txtUser);

        Label lblPass = new Label("Kata Sandi");
        lblPass.getStyleClass().add("field-label");

        PasswordField pfPass = new PasswordField();
        pfPass.setPromptText("Masukkan kata sandi");
        pfPass.getStyleClass().add("input-field");

        TextField txtPassVisible = new TextField();
        txtPassVisible.setPromptText("Masukkan kata sandi");
        txtPassVisible.getStyleClass().add("input-field");
        txtPassVisible.setManaged(false);
        txtPassVisible.setVisible(false);
        txtPassVisible.textProperty().bindBidirectional(pfPass.textProperty());

        Button btnTogglePass = new Button("👁");
        btnTogglePass.getStyleClass().add("toggle-pass-btn");
        btnTogglePass.setOnAction(e -> {
            boolean show = !txtPassVisible.isVisible();
            txtPassVisible.setVisible(show);
            txtPassVisible.setManaged(show);
            pfPass.setVisible(!show);
            pfPass.setManaged(!show);
        });

        StackPane passInputHolder = new StackPane(pfPass, txtPassVisible);
        HBox passRow = new HBox(6, passInputHolder, btnTogglePass);
        passRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(passInputHolder, Priority.ALWAYS);

        VBox passBox = new VBox(5, lblPass, passRow);

        Label lblError = new Label("");
        lblError.getStyleClass().add("error-label");
        lblError.setWrapText(true);

        Button btnLogin = new Button("→  Masuk ke Dashboard");
        btnLogin.getStyleClass().add("primary-btn");
        btnLogin.setMaxWidth(Double.MAX_VALUE);

        Runnable submitLogin = () -> {
            String user = txtUser.getText();
            String pass = pfPass.getText();
            lblError.setText("");
            btnLogin.setDisable(true);

            Task<PenggunaDao.HasilLogin> task = new Task<>() {
                @Override
                protected PenggunaDao.HasilLogin call() {
                    return penggunaDao.autentikasi(user, pass);
                }
            };

            task.setOnSucceeded(e -> {
                btnLogin.setDisable(false);
                PenggunaDao.HasilLogin res = task.getValue();
                if (!res.sukses()) {
                    lblError.setText(res.pesan());
                    return;
                }
                pfPass.clear();
                Scene dashScene = DashboardView.buildScene(res, this::showLogin, this.loginScene);
                primaryStage.setScene(dashScene);
            });

            task.setOnFailed(e -> {
                btnLogin.setDisable(false);
                Throwable ex = task.getException();
                lblError.setText(ex != null ? ex.getMessage() : "Gagal melakukan autentikasi.");
            });

            Thread worker = new Thread(task, "roppa-login");
            worker.setDaemon(true);
            worker.start();
        };

        btnLogin.setOnAction(e -> submitLogin.run());
        pfPass.setOnAction(e -> submitLogin.run());
        txtPassVisible.setOnAction(e -> submitLogin.run());

        Label roleHintTitle = new Label("Akses peran sesuai akun terdaftar:");
        roleHintTitle.getStyleClass().add("role-hint-title");

        Label chipOwner = new Label("🛡 Owner");
        chipOwner.getStyleClass().add("role-chip");
        Label chipKasir = new Label("🧾 Kasir");
        chipKasir.getStyleClass().add("role-chip");
        Label chipBarista = new Label("☕ Barista");
        chipBarista.getStyleClass().add("role-chip");

        HBox roleChips = new HBox(8, chipOwner, chipKasir, chipBarista);
        roleChips.setAlignment(Pos.CENTER);

        VBox roleFooter = new VBox(6, roleHintTitle, roleChips);
        roleFooter.setAlignment(Pos.CENTER);

        VBox card = new VBox(14, header, userBox, passBox, lblError, btnLogin, roleFooter);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(420);
        card.setPadding(new Insets(28));

        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-root");
        root.setPadding(new Insets(24));

        Scene scene = new Scene(root, 1180, 760);
        URL cssUrl = RoppaApp.class.getResource("login.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        return scene;
    }

    private void showLogin() {
        if (primaryStage != null && loginScene != null) {
            primaryStage.setScene(loginScene);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}