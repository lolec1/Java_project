package ui;

import db.DBSystem;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.util.ArrayList;

// Main JavaFX window for the database editor
public class Main extends Application {
    private DBSystem db = DBSystem.getInstance();
    private Label statusDot;
    private Label statusLabel;
    private Label messageLabel;
    private Label countLabel;
    private GridPane tableGrid;

    @Override
    public void start(Stage primaryStage) {
        VBox root = new VBox(6);
        root.setPadding(new Insets(8));
        root.setStyle("-fx-background-color: #f0f0f0;");

        statusDot = new Label("\u25CF");
        statusDot.setStyle("-fx-text-fill: #cc3333; -fx-font-size: 13px;");
        statusLabel = new Label("Not connected");

        HBox statusBar = new HBox(6);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(4, 8, 4, 8));
        statusBar.setStyle("-fx-background-color: #e4e4e4; -fx-border-color: #b8b8b8;");
        statusBar.getChildren().addAll(statusDot, statusLabel);

        Button openDbBtn = makeButton("\u25A3", "#3b6ea5", "Open Database");
        Button showAllBtn = makeButton("\u21BB", "#2c6db8", "Show All");
        Button addBtn = makeButton("+", "#2e8b57", "Add Record");
        Button editBtn = makeButton("\u270E", "#8a6d3b", "Edit Record");
        Button deleteOneBtn = makeButton("\u2716", "#cc3333", "Delete (1 Field)");
        Button deleteManyBtn = makeButton("\u2716\u2716", "#b22222", "Delete (Conditions)");
        Button sortBtn = makeButton("\u21C5", "#3b6ea5", "Sort");
        Button searchOneBtn = makeButton("\u2315", "#3b6ea5", "Search (1 Field)");
        Button searchManyBtn = makeButton("\u2315", "#2c6db8", "Search (Conditions)");

        HBox row1 = new HBox(6);
        row1.getChildren().addAll(openDbBtn);

        HBox row2 = new HBox(6);
        row2.getChildren().addAll(
            showAllBtn,
            addBtn,
            editBtn,
            deleteOneBtn,
            deleteManyBtn,
            sortBtn,
            searchOneBtn,
            searchManyBtn
        );

        tableGrid = new GridPane();
        ScrollPane scrollPane = new ScrollPane(tableGrid);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: white; -fx-border-color: #a0a0a0;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        messageLabel = new Label("");
        messageLabel.setMaxWidth(Double.MAX_VALUE);
        messageLabel.setStyle("-fx-background-color: #e9e9e9; -fx-border-color: #b8b8b8; -fx-padding: 3 8 3 8;");
        HBox.setHgrow(messageLabel, Priority.ALWAYS);

        countLabel = new Label("0 records");
        countLabel.setMinWidth(95);
        countLabel.setAlignment(Pos.CENTER);
        countLabel.setStyle("-fx-background-color: #e9e9e9; -fx-border-color: #b8b8b8; -fx-padding: 3 8 3 8;");

        HBox bottomBar = new HBox(4);
        bottomBar.getChildren().addAll(messageLabel, countLabel);

        openDbBtn.setOnAction(e -> {
            openPopup(new ConnectWindow(this, db), false);
        });

        showAllBtn.setOnAction(e -> {
            if (!isConnected()) {
                messageLabel.setText("Please open a database first.");
                return;
            }
            refreshAllRecords("Showing all records.");
        });

        addBtn.setOnAction(e -> {
            openPopup(new AddRecordWindow(this, db), true);
        });

        editBtn.setOnAction(e -> {
            openPopup(new UpdateRecordWindow(this, db), true);
        });

        deleteOneBtn.setOnAction(e -> {
            openPopup(new DeleteSingleWindow(this, db), true);
        });

        deleteManyBtn.setOnAction(e -> {
            openPopup(new DeleteMultipleWindow(this, db), true);
        });

        sortBtn.setOnAction(e -> {
            openPopup(new SortWindow(this, db), true);
        });

        searchOneBtn.setOnAction(e -> {
            openPopup(new SearchSingleWindow(this, db), true);
        });

        searchManyBtn.setOnAction(e -> {
            openPopup(new SearchMultipleWindow(this, db), true);
        });

        root.getChildren().addAll(statusBar, row1, row2, scrollPane, bottomBar);

        if (db.loadStructure()) {
            onDatabaseOpened();
        } else {
            statusDot.setStyle("-fx-text-fill: #cc3333; -fx-font-size: 13px;");
            statusLabel.setText("Not connected");
            messageLabel.setText("Not connected. Click 'Open Database' to connect.");
        }

        Scene scene = new Scene(root, 1000, 560);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Database Editor");
        primaryStage.show();
    }

    // Creates a desktop-style toolbar button with a colored symbol
    private Button makeButton(String symbol, String color, String text) {
        Label icon = new Label(symbol);
        icon.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold; -fx-font-size: 13px;");
        Button btn = new Button(text, icon);
        btn.setStyle("-fx-background-color: linear-gradient(to bottom, #ffffff, #e6e6e6); -fx-border-color: #adadad; -fx-border-radius: 3; -fx-background-radius: 3; -fx-padding: 4 9 4 9;");
        return btn;
    }

    private boolean isConnected() {
        return db.getColumnNames().size() > 0;
    }

    // Opens any PopupWindow polymorphically
    private void openPopup(PopupWindow window, boolean requireConnection) {
        if (requireConnection && !isConnected()) {
            messageLabel.setText("Please open a database first.");
            return;
        }
        window.open();
    }

    // Updates status and loads all rows after connecting
    public void onDatabaseOpened() {
        statusDot.setStyle("-fx-text-fill: #28a745; -fx-font-size: 13px;");
        statusLabel.setText("Connected: " + db.getIp() + ":" + db.getPort() + " / " + db.getDbName() + " / " + db.getTableName());
        refreshAllRecords("Loaded records.");
    }


    public void refreshAllRecords(String msg) {
        ArrayList<ArrayList<String>> rows = db.getAllRecords();

        if (db.getLastErrorMessage() != null) {
            tableGrid.getChildren().clear();
            tableGrid.getColumnConstraints().clear();

            messageLabel.setText(
                "Could not load records. Check the database connection."
            );

            countLabel.setText("Unavailable");
            return;
        }

        displayRows(rows, msg);
    }


    // Draws headers, data rows, and striped filler rows inside the table grid
    public void displayRows(ArrayList<ArrayList<String>> rows, String msg) {
        tableGrid.getChildren().clear();
        tableGrid.getColumnConstraints().clear();

        ArrayList<String> colNames = db.getColumnNames();
        ArrayList<String> colTypes = db.getColumnTypes();

        // No table is selected or loaded.
        if (colNames.size() == 0) {
            messageLabel.setText("No table is selected.");
            countLabel.setText("0 records");
            return;
        }

        // Create column headers.
        for (int c = 0; c < colNames.size(); c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / colNames.size());
            cc.setHgrow(Priority.ALWAYS);
            tableGrid.getColumnConstraints().add(cc);

            Label header = new Label(colNames.get(c));
            header.setAlignment(Pos.CENTER);
            header.setMaxWidth(Double.MAX_VALUE);
            header.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #f4f4f4, #dcdcdc);"
                + "-fx-border-color: #b8b8b8;"
                + "-fx-border-width: 0 1 1 0;"
                + "-fx-padding: 5 8 5 8;"
                + "-fx-font-weight: bold;"
            );

            tableGrid.add(header, c, 0);
        }

        int recordCount = (rows == null) ? 0 : rows.size();

        // Handle an empty result.
        if (recordCount == 0) {
            Label emptyState = new Label("No records found.");
            emptyState.setAlignment(Pos.CENTER);
            emptyState.setMaxWidth(Double.MAX_VALUE);
            emptyState.setMinHeight(48);
            emptyState.setStyle(
                "-fx-text-fill: #666666;"
                + "-fx-font-size: 14px;"
                + "-fx-font-style: italic;"
                + "-fx-background-color: #ffffff;"
                + "-fx-border-color: #dce3ea;"
                + "-fx-padding: 12;"
            );

            // Display the message across all table columns.
            tableGrid.add(emptyState, 0, 1, colNames.size(), 1);

            messageLabel.setText(
                msg == null || msg.trim().isEmpty()
                    ? "No records found."
                    : msg
            );

            countLabel.setText("0 records");
            return;
        }

        // Display records and additional empty rows for consistent layout.
        int totalRows = Math.max(14, recordCount);

        for (int r = 0; r < totalRows; r++) {
            String rowBg = (r % 2 == 0) ? "#ffffff" : "#edf4fc";

            for (int c = 0; c < colNames.size(); c++) {
                String val = "";

                if (r < recordCount) {
                    val = rows.get(r).get(c);
                }

                Label cell = new Label(val);
                String colType = colTypes.get(c);

                if (InputValidator.isIntType(colType)
                        || InputValidator.isDoubleType(colType)) {
                    cell.setAlignment(Pos.CENTER_RIGHT);
                } else {
                    cell.setAlignment(Pos.CENTER_LEFT);
                }

                cell.setMaxWidth(Double.MAX_VALUE);
                cell.setMinHeight(24);
                cell.setStyle(
                    "-fx-background-color: " + rowBg + ";"
                    + "-fx-border-color: #dce3ea;"
                    + "-fx-border-width: 0 1 1 0;"
                    + "-fx-padding: 3 8 3 8;"
                );

                tableGrid.add(cell, c, r + 1);
            }
        }

        messageLabel.setText(msg == null ? "" : msg);

        if (recordCount == 1) {
            countLabel.setText("1 record");
        } else {
            countLabel.setText(recordCount + " records");
        }
    }



    public static void main(String[] args) {
        launch(args);
    }
}
