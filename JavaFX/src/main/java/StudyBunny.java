import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.*;
import java.util.*;

public class StudyBunny extends Application {

    private static final String USERS_FILE = "users.txt";
    private String currentUsername;
    private Map<String, String> users = new HashMap<>();

    private List<StudySet> studySets = new ArrayList<>();

    @Override
    public void start(Stage primaryStage) {
        loadUsers();
        showLoginScreen(primaryStage);
    }

    private void showLoginScreen(Stage primaryStage) {
        Label title = new Label("study bunny");
        title.getStyleClass().add("title");

        ImageView logo = new ImageView(new Image("bunny_logo.png"));
        logo.setFitHeight(100);
        logo.setPreserveRatio(true);

        TextField usernameField = new TextField();
        usernameField.setPromptText("username");
        usernameField.getStyleClass().add("text-field");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("password");
        passwordField.getStyleClass().add("password-field");

        Label messageLabel = new Label();
        messageLabel.getStyleClass().add("label");

        Button loginButton = new Button("Login");
        loginButton.getStyleClass().add("button");
        loginButton.setOnAction(e -> {
            String username = usernameField.getText().trim();
            String password = passwordField.getText();

            if (username.isEmpty() || password.isEmpty()) {
                messageLabel.setText("Please enter both username and password.");
            } else if (users.containsKey(username)) {
                if (users.get(username).equals(password)) {
                    messageLabel.setText("");
                    currentUsername = username;
                    loadStudySets(username);
                    showMainMenu(primaryStage, username);
                } else {
                    messageLabel.setText("Incorrect password.");
                }
            } else {
                users.put(username, password);
                saveUsers();
                messageLabel.setText("");
                currentUsername = username;
                loadStudySets(username);
                showMainMenu(primaryStage, username);
            }
        });

        VBox layout = new VBox(10, title, logo, usernameField, passwordField, loginButton, messageLabel);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));

        Scene scene = new Scene(layout, 500, 500);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        primaryStage.setTitle("Study Bunny");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void showMainMenu(Stage stage, String username) {
        ImageView bunnyLogo = new ImageView(new Image("bunny_logo.png"));
        bunnyLogo.setFitHeight(100);
        bunnyLogo.setPreserveRatio(true);

        VBox existingBox = createIconWithLabel("existing_sets_logo.png", "View your sets",
                () -> showViewSetsScreen(stage, username));

        VBox newSetBox = createIconWithLabel("new_set_logo.png", "Make a new set",
                () -> showNewSetScreen(stage));

        VBox settingsBox = createIconWithLabel("user_settings_logo.png", "User settings",
                () -> showUserSettingsScreen(stage, username));

        HBox centerBox = new HBox(50, existingBox, newSetBox, settingsBox);
        centerBox.setAlignment(Pos.CENTER);

        Button logoutButton = new Button("Log out");
        logoutButton.getStyleClass().add("button");
        logoutButton.setOnAction(e -> stage.close());

        BorderPane root = new BorderPane();
        root.setTop(bunnyLogo);
        BorderPane.setAlignment(bunnyLogo, Pos.CENTER);
        root.setCenter(centerBox);
        root.setBottom(logoutButton);
        BorderPane.setAlignment(logoutButton, Pos.BOTTOM_RIGHT);
        BorderPane.setMargin(logoutButton, new Insets(10));

        Scene scene = new Scene(root, 600, 500);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        stage.setTitle("Study Bunny");
        stage.setScene(scene);
    }

    private void showNewSetScreen(Stage stage) {
        showNewSetScreen(stage, null);
    }

    private void showNewSetScreen(Stage stage, StudySet setToEdit) {
        HBox topBar = createTopBar(
          setToEdit == null ? "New Study Set" : "Edit Study Set", () -> showViewSetsScreen(stage, currentUsername)
        );

        TextField titleField = new TextField();
        titleField.setPromptText("Enter study set title");
        titleField.setMaxWidth(250);

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        grid.add(new Label("Term"), 0, 0);
        grid.add(new Label("Definition"), 1, 0);

        List<TextField> termFields = new ArrayList<>();
        List<TextField> defFields = new ArrayList<>();

        addRow(grid, termFields, defFields);

        Button addButton = new Button("+");
        addButton.getStyleClass().add("button");
        addButton.setOnAction(e -> addRow(grid, termFields, defFields));
        grid.add(addButton, 0, 2);

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("label");

        if (setToEdit != null) {
            titleField.setText(setToEdit.title);
            termFields.clear();
            defFields.clear();
            grid.getChildren().removeIf(node -> node instanceof TextField);

            int row = 1;
            for (Map.Entry<String, String> entry : setToEdit.terms.entrySet()) {
                TextField termField = new TextField(entry.getKey());
                TextField defField = new TextField(entry.getValue());
                termFields.add(termField);
                defFields.add(defField);
                grid.add(termField, 0, row);
                grid.add(defField, 1, row);
                row++;
            }
            GridPane.setRowIndex(addButton, row);
        }

        Button saveButton = new Button("Save Set");
        saveButton.getStyleClass().add("button");
        saveButton.setOnAction(e -> {
            String setTitle = titleField.getText().trim();
            Map<String, String> termsMap = new LinkedHashMap<>();
            boolean valid = true;
            errorLabel.setText("");

            if (setTitle.isEmpty()) {
                errorLabel.setText("Please enter a title for your study set.");
                return;
            }

            for (int i = 0; i < termFields.size(); i++) {
                String term = termFields.get(i).getText().trim();
                String def = defFields.get(i).getText().trim();

                if (term.isEmpty() && def.isEmpty()) continue;

                if (term.isEmpty() || def.isEmpty()) {
                    errorLabel.setText("Each term must have a definition (and vice versa).");
                    valid = false;
                    break;
                }

                if (termsMap.containsKey(term)) {
                    errorLabel.setText("Duplicate term found: " + term);
                    valid = false;
                    break;
                }

                termsMap.put(term, def);
            }

            if (valid && !termsMap.isEmpty()) {
                StudySet set = new StudySet(setTitle, termsMap);
                if (setToEdit != null) {
                    studySets.remove(setToEdit);
                } else {
                    studySets.removeIf(s -> s.title.equals(setTitle));
                }
                studySets.add(set);
                saveStudySets(currentUsername);
                showViewSetsScreen(stage, currentUsername);
            } else if (valid) {
                errorLabel.setText("Please add at least one term/definition.");
            }
        });

        VBox contentBox = new VBox(10, titleField, grid, errorLabel);
        contentBox.setAlignment(Pos.TOP_LEFT);
        contentBox.setPadding(new Insets(10));

        ScrollPane scrollPane = new ScrollPane(contentBox);
        scrollPane.setFitToWidth(true);

        BorderPane root = new BorderPane();
        root.setTop(topBar);
        root.setCenter(scrollPane);
        root.setBottom(saveButton);
        BorderPane.setAlignment(saveButton, Pos.BOTTOM_RIGHT);
        BorderPane.setMargin(saveButton, new Insets(10));

        Scene scene = new Scene(root, 700, 500);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        stage.setScene(scene);
    }

    private void addRow(GridPane grid, List<TextField> termFields, List<TextField> defFields) {
        int row = termFields.size() + 1;
        TextField termField = new TextField();
        TextField defField = new TextField();
        termField.setPromptText("term");
        defField.setPromptText("definition");

        termFields.add(termField);
        defFields.add(defField);

        grid.add(termField, 0, row);
        grid.add(defField, 1, row);

        for (javafx.scene.Node node : grid.getChildren()) {
            if (node instanceof Button) {
                GridPane.setRowIndex(node, row + 1);
            }
        }
    }

    private void showViewSetsScreen(Stage stage, String username) {
        BorderPane root = new BorderPane();

        HBox topBar = createTopBar("Your Study Sets", () -> showMainMenu(stage, username));

        Button editButton = new Button("Edit");
        editButton.getStyleClass().add("button");
        Button deleteButton = new Button("Delete");
        deleteButton.getStyleClass().add("button");

        HBox rightBar = new HBox(10, editButton, deleteButton);
        rightBar.setAlignment(Pos.CENTER_RIGHT);
        topBar.getChildren().add(rightBar);
        HBox.setHgrow(rightBar, Priority.ALWAYS);

        VBox contentBox = new VBox(10);
        contentBox.setPadding(new Insets(10));

        studySets.sort(Comparator.comparing(s -> s.title.toLowerCase()));

        if (studySets.isEmpty()) {
            contentBox.getChildren().add(new Label("You don't have any study sets right now!"));
        } else {
            for (StudySet set : studySets) {
                Button setButton = new Button(set.title);
                setButton.getStyleClass().add("button");
                setButton.setMaxWidth(Double.MAX_VALUE);

                setButton.setOnAction(e -> {
                    if (deleteMode) {
                        editButton.setDisable(false);
                        deleteButton.setDisable(false);
                        deleteMode = false;
                        showDeleteConfirmation(stage, set);
                    } else if (editMode) {
                        editButton.setDisable(false);
                        deleteButton.setDisable(false);
                        editMode = false;
                        showEditSetScreen(stage, set);
                    } else {
                        showStudyScreen(stage, set);
                    }
                });

                contentBox.getChildren().add(setButton);
            }
        }

        ScrollPane scrollPane = new ScrollPane(contentBox);
        scrollPane.setFitToWidth(true);

        root.setTop(topBar);
        root.setCenter(scrollPane);

        editButton.setOnAction(e -> {
            editMode = true;
            deleteMode = false;
            editButton.setDisable(true);
            deleteButton.setDisable(true);
        });
        deleteButton.setOnAction(e -> {
            deleteMode = true;
            editMode = false;
            editButton.setDisable(true);
            deleteButton.setDisable(true);
        });

        Scene scene = new Scene(root, 600, 500);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        stage.setScene(scene);
    }

    private void showEditSetScreen(Stage stage, StudySet set) {
        showNewSetScreen(stage, set);
    }

    private void showDeleteConfirmation(Stage stage, StudySet set) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Study Set");
        alert.setHeaderText("Are you sure you want to delete \"" + set.title + "\"?");
        alert.setContentText("This action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            studySets.remove(set);
            saveStudySets(currentUsername);
            showViewSetsScreen(stage, currentUsername);
        } else {
            deleteMode = false;
        }
    }

    private boolean editMode = false;
    private boolean deleteMode = false;

    private void showUserSettingsScreen(Stage stage, String username) {
        HBox topBar = createTopBar("User Settings", () -> showMainMenu(stage, username));

        PasswordField currentPasswordField = new PasswordField();
        currentPasswordField.setPromptText("Current Password");

        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("New Password");

        Button changePasswordButton = new Button("Change Password");
        changePasswordButton.getStyleClass().add("button");
        Label passwordFeedback = new Label();
        passwordFeedback.getStyleClass().add("label");

        changePasswordButton.setOnAction(e -> {
            String current = currentPasswordField.getText().trim();
            String newPass = newPasswordField.getText().trim();

            if (current.isEmpty() || newPass.isEmpty()) {
                passwordFeedback.setText("Please fill in both fields.");
                return;
            }

            String storedPassword = users.get(username);
            if (storedPassword == null) {
                passwordFeedback.setText("User not found.");
                return;
            }

            if (!storedPassword.equals(current)) {
                passwordFeedback.setText("Incorrect current password.");
                return;
            }

            users.put(username, newPass);
            saveUsers();
            passwordFeedback.setText("Password changed successfully!");
            passwordFeedback.setStyle("-fx-text-fill: PALEGREEN;");

            currentPasswordField.clear();
            newPasswordField.clear();
        });

        VBox passwordBox = new VBox(10,
                new Label("Change Password:"),
                currentPasswordField, newPasswordField,
                changePasswordButton, passwordFeedback
        );
        passwordBox.setPadding(new Insets(10));

        Button deleteAccountButton = new Button("Delete Account");
        deleteAccountButton.getStyleClass().add("button");

        deleteAccountButton.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Account Deletion");
            confirm.setHeaderText("Are you sure?");
            confirm.setContentText("Deleting your account will also remove all your study sets. This cannot be undone.");

            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                users.remove(username);
                saveUsers();
                studySets.remove(username);
                saveStudySets(username);
                showLoginScreen(stage);
            }
        });

        VBox deleteBox = new VBox(10, new Label("Danger!"), deleteAccountButton);
        deleteBox.setPadding(new Insets(10));

        VBox layout = new VBox(20, topBar, passwordBox, deleteBox);
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setPadding(new Insets(20));

        Scene scene = new Scene(layout, 500, 400);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("User Settings");
    }

    /** Creates an icon with text below it, hover effect, and click action */
    private VBox createIconWithLabel(String imagePath, String labelText, Runnable onClick) {
        ImageView icon = new ImageView(new Image(imagePath));
        icon.setFitHeight(100);
        icon.setPreserveRatio(true);

        Label label = new Label(labelText);
        label.getStyleClass().add("label");

        VBox box = new VBox(5, icon, label);
        box.setAlignment(Pos.CENTER);

        box.setOnMouseEntered(e -> box.setStyle("-fx-background-color: #ffb6c1; -fx-border-color: lightgray; -fx-border-radius: 10; -fx-background-radius: 10;"));
        box.setOnMouseExited(e -> box.setStyle(""));

        box.setOnMouseClicked(e -> onClick.run());

        return box;
    }

    /** Creates a reusable top bar with a back button and title text */
    private HBox createTopBar(String titleText, Runnable onBack) {
        Button backButton = new Button("← Back");
        backButton.getStyleClass().add("back");
        backButton.setOnAction(e -> onBack.run());

        Label title = new Label(titleText);
        title.getStyleClass().add("title");

        HBox topBar = new HBox(20, backButton, title);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10));

        return topBar;
    }

    /** Loads users from users.txt */
    private void loadUsers() {
        File file = new File(USERS_FILE);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(":", 2);
                if (parts.length == 2) {
                    users.put(parts[0], parts[1]);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Saves all users back to users.txt */
    private void saveUsers() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(USERS_FILE))) {
            for (Map.Entry<String, String> entry : users.entrySet()) {
                writer.write(entry.getKey() + ":" + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Load study sets for a given user */
    private void loadStudySets(String username) {
        studySets.clear();
        File file = new File(username + "_sets.txt");
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            Map<String, String> terms = null;
            String title = null;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    if (title != null) {
                        studySets.add(new StudySet(title, terms));
                    }
                    title = null;
                    terms = null;
                    continue;
                }
                if (line.startsWith("::") && line.endsWith("::")) {
                    if (title != null) {
                        studySets.add(new StudySet(title, terms));
                    }
                    title = line.substring(2, line.length() - 2);
                    terms = new LinkedHashMap<>();
                } else if (terms != null && line.contains("=")) {
                    String[] parts = line.split("=", 2);
                    terms.put(parts[0], parts[1]);
                }
            }
            if (title != null) {
                studySets.add(new StudySet(title, terms));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Save study sets for a given user */
    private void saveStudySets(String username) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(username + "_sets.txt"))) {
            for (StudySet set : studySets) {
                writer.write("::" + set.title + "::");
                writer.newLine();
                for (Map.Entry<String, String> entry : set.terms.entrySet()) {
                    writer.write(entry.getKey() + "=" + entry.getValue());
                    writer.newLine();
                }
                writer.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showStudyScreen(Stage stage, StudySet set) {
        Label definitionLabel = new Label();
        definitionLabel.getStyleClass().add("label");

        TextField answerField = new TextField();
        answerField.setPromptText("Enter the term...");
        answerField.setPrefWidth(300);

        Button checkButton = new Button("Check Answer");
        checkButton.getStyleClass().add("button");

        Label feedbackLabel = new Label();
        feedbackLabel.getStyleClass().add("label");
        feedbackLabel.setVisible(false);

        VBox layout = new VBox(15, definitionLabel, answerField, checkButton, feedbackLabel);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));

        Scene studyScene = new Scene(layout, 600, 400);

        List<Map.Entry<String, String>> entries = new ArrayList<>(set.terms.entrySet());
        Collections.shuffle(entries);
        Queue<Map.Entry<String, String>> queue = new LinkedList<>(entries);

        final Map.Entry<String, String>[] current = new Map.Entry[1];

        Runnable nextQuestion = () -> {
            if (queue.isEmpty()) {
                showViewSetsScreen(stage, currentUsername);
                stage.setTitle("Study Bunny");
                return;
            }
            current[0] = queue.poll();
            definitionLabel.setText(current[0].getValue());
            answerField.clear();
            feedbackLabel.setVisible(false);
        };

        checkButton.setOnAction(e -> {
            String userAnswer = answerField.getText().trim();
            if (userAnswer.equalsIgnoreCase(current[0].getKey())) {
                feedbackLabel.setText("✅ Correct!");
                feedbackLabel.setTextFill(Color.PALEGREEN);
            } else {
                feedbackLabel.setText("❌ Wrong! Correct answer: " + current[0].getKey());
                feedbackLabel.setTextFill(Color.TOMATO);
                queue.add(current[0]);
            }
            feedbackLabel.setVisible(true);

            checkButton.setDisable(true);
            answerField.setDisable(true);

            PauseTransition pause = new PauseTransition(Duration.seconds(2));
            pause.setOnFinished(ev -> {
                nextQuestion.run();
                checkButton.setDisable(false);
                answerField.setDisable(false);
                answerField.requestFocus();
            });
            pause.play();
        });

        answerField.setOnAction(e -> checkButton.fire());

        stage.setScene(studyScene);
        studyScene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        stage.setTitle("Studying: " + set.title);

        nextQuestion.run();
    }

    private static class StudySet {
        String title;
        Map<String, String> terms;

        StudySet(String title, Map<String, String> terms) {
            this.title = title;
            this.terms = terms;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}