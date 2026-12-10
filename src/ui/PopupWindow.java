package ui;

import db.DBSystem;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import model.KeyValue;
import model.ValidationException;
import java.util.ArrayList;
import javafx.scene.control.Alert;

// Base class for all popup dialog windows
public abstract class PopupWindow {
    protected Stage stage;
    protected Main mainApp;
    protected DBSystem db;
    protected Label errorLabel;
    private int width;
    private int height;

    public PopupWindow(Main mainApp, DBSystem db, String title, int width, int height) {
        this.mainApp = mainApp;
        this.db = db;
        this.width = width;
        this.height = height;
        this.stage = new Stage();
        this.stage.setTitle(title);
        this.errorLabel = new Label("");
        this.errorLabel.setStyle("-fx-text-fill: red;");
    }

    protected abstract VBox buildContent();

    // Displays the popup window
    public void open() {
        VBox root = buildContent();
        Scene scene = new Scene(root, width, height);
        stage.setScene(scene);
        stage.show();
    }


    protected void showInfo(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Database Editor");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

// Window for entering connection info and choosing a database and table
class ConnectWindow extends PopupWindow {
    public ConnectWindow(Main mainApp, DBSystem db) {
        super(mainApp, db, "Open Database", 600, 310);
    }

    @Override
    protected VBox buildContent() {
        VBox root = new VBox(10);
        root.setPadding(new Insets(10));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);

        TextField ipField = new TextField(db.getIp());
        TextField portField = new TextField(String.valueOf(db.getPort()));
        TextField userField = new TextField(db.getUser());
        TextField passField = new TextField(db.getPassword());
        TextField dbField = new TextField(db.getDbName());
        TextField tableField = new TextField(db.getTableName());

        ChoiceBox<String> dbBox = new ChoiceBox<String>();
        ChoiceBox<String> tableBox = new ChoiceBox<String>();
        Button loadDbsBtn = new Button("Load Databases");
        Button loadTablesBtn = new Button("Load Tables");
        Button openBtn = new Button("Open");

        dbBox.setOnAction(e -> {
            if (dbBox.getValue() != null) {
                dbField.setText(dbBox.getValue());
            }
        });

        tableBox.setOnAction(e -> {
            if (tableBox.getValue() != null) {
                tableField.setText(tableBox.getValue());
            }
        });

        loadDbsBtn.setOnAction(e -> {
            try {
                String ip = ipField.getText().trim();
                String user = userField.getText().trim();
                InputValidator.validateRequired(ip, "IP");
                InputValidator.validateRequired(user, "User");
                int port = InputValidator.validatePort(portField.getText());
                DBSystem temp = new DBSystem(ip, port, "", "", user, passField.getText());
                ArrayList<String> dbs = temp.getDatabases();
                if (dbs.size() == 0) {
                    errorLabel.setText("Could not load databases. Check connection.");
                    return;
                }
                dbBox.getItems().clear();
                for (int i = 0; i < dbs.size(); i++) {
                    dbBox.getItems().add(dbs.get(i));
                }
                errorLabel.setText("Loaded " + dbs.size() + " databases.");
            } catch (ValidationException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        loadTablesBtn.setOnAction(e -> {
            try {
                String ip = ipField.getText().trim();
                String user = userField.getText().trim();
                String dbName = dbField.getText().trim();
                InputValidator.validateRequired(ip, "IP");
                InputValidator.validateRequired(user, "User");
                InputValidator.validateRequired(dbName, "Database");
                int port = InputValidator.validatePort(portField.getText());
                DBSystem temp = new DBSystem(ip, port, dbName, "", user, passField.getText());
                ArrayList<String> tables = temp.getTables();
                if (tables.size() == 0) {
                    errorLabel.setText("No tables found or cannot connect.");
                    return;
                }
                tableBox.getItems().clear();
                for (int i = 0; i < tables.size(); i++) {
                    tableBox.getItems().add(tables.get(i));
                }
                errorLabel.setText("Loaded " + tables.size() + " tables.");
            } catch (ValidationException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        openBtn.setOnAction(e -> {
            validateAndConnect(ipField, portField, userField, passField, dbField, tableField);
        });

        grid.add(new Label("IP:"), 0, 0);
        grid.add(ipField, 1, 0);
        grid.add(new Label("Port:"), 0, 1);
        grid.add(portField, 1, 1);
        grid.add(new Label("User:"), 0, 2);
        grid.add(userField, 1, 2);
        grid.add(new Label("Password:"), 0, 3);
        grid.add(passField, 1, 3);
        grid.add(new Label("Database:"), 0, 4);
        grid.add(dbField, 1, 4);
        grid.add(loadDbsBtn, 2, 4);
        grid.add(dbBox, 3, 4);
        grid.add(new Label("Table:"), 0, 5);
        grid.add(tableField, 1, 5);
        grid.add(loadTablesBtn, 2, 5);
        grid.add(tableBox, 3, 5);

        root.getChildren().addAll(grid, openBtn, errorLabel);
        return root;
    }

    private void validateAndConnect(TextField ipField, TextField portField, TextField userField, TextField passField, TextField dbField, TextField tableField) {
        try {
            String ip = ipField.getText().trim();
            String user = userField.getText().trim();
            String dbName = dbField.getText().trim();
            String tableName = tableField.getText().trim();
            InputValidator.validateRequired(ip, "IP");
            InputValidator.validateRequired(user, "User");
            InputValidator.validateRequired(dbName, "Database");
            InputValidator.validateRequired(tableName, "Table");
            int port = InputValidator.validatePort(portField.getText());

            db.setIp(ip);
            db.setPort(port);
            db.setUser(user);
            db.setPassword(passField.getText());
            db.setDbName(dbName);
            db.setTableName(tableName);

            if (!db.loadStructure()) {
                errorLabel.setText("Failed to connect or load table structure.");
                return;
            }
            mainApp.onDatabaseOpened();
            stage.close();
        } catch (ValidationException ex) {
            errorLabel.setText(ex.getMessage());
        }
    }
}

// Window for adding a new record based on table columns
class AddRecordWindow extends PopupWindow {
    public AddRecordWindow(Main mainApp, DBSystem db) {
        super(mainApp, db, "Add Record", 430, 360);
    }

    @Override
    protected VBox buildContent() {
        VBox root = new VBox(10);
        root.setPadding(new Insets(10));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);

        ArrayList<String> colNames = db.getColumnNames();
        ArrayList<String> colTypes = db.getColumnTypes();
        ArrayList<TextField> fields = new ArrayList<TextField>();

        for (int i = 0; i < colNames.size(); i++) {
            Label lbl = new Label(colNames.get(i) + " (" + colTypes.get(i) + "):");
            TextField tf = new TextField();
            fields.add(tf);
            grid.add(lbl, 0, i);
            grid.add(tf, 1, i);
        }

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setPrefHeight(260);

        Button addRecordBtn = new Button("Add record");
        addRecordBtn.setOnAction(e -> {
            validateAndAdd(fields);
        });

        root.getChildren().addAll(scroll, addRecordBtn, errorLabel);
        return root;
    }

    private void validateAndAdd(ArrayList<TextField> fields) {
        ArrayList<String> colNames = db.getColumnNames();
        ArrayList<String> colTypes = db.getColumnTypes();
        ArrayList<String> colNulls = db.getColumnNulls();
        ArrayList<String> colExtras = db.getColumnExtras();

        ArrayList<KeyValue> pairs = new ArrayList<KeyValue>();
        try {
            for (int i = 0; i < colNames.size(); i++) {
                String colName = colNames.get(i);
                String colType = colTypes.get(i);
                String colNull = colNulls.get(i);
                String colExtra = colExtras.get(i);
                String rawText = fields.get(i).getText();

                if (rawText.trim().isEmpty()) {
                    if (colExtra.contains("auto_increment") || colNull.equalsIgnoreCase("YES")) {
                        continue;
                    } else {
                        throw new ValidationException("Field '" + colName + "' cannot be empty.");
                    }
                }

                Object typedVal = InputValidator.validateAndConvert(rawText, colName, colType);
                pairs.add(new KeyValue(colName, typedVal));
            }
            if (pairs.size() == 0) {
                throw new ValidationException("Please fill in at least one field.");
            }
        } catch (ValidationException ex) {
            errorLabel.setText(ex.getMessage());
            return;
        }

        KeyValue[] data = new KeyValue[pairs.size()];
        for (int i = 0; i < pairs.size(); i++) {
            data[i] = pairs.get(i);
        }

        int res = db.addRecord(data);
        if (res >= 0) {
            mainApp.refreshAllRecords("Record added.");
            stage.close();
        } else {
            errorLabel.setText("Database error while adding record (check duplicate key or constraints).");
        }
    }
}

// Abstract base window for single-field delete and search
abstract class SingleFieldWindow extends PopupWindow {
    private String buttonText;

    public SingleFieldWindow(Main mainApp, DBSystem db, String title, String buttonText) {
        super(mainApp, db, title, 360, 200);
        this.buttonText = buttonText;
    }

    protected abstract void executeAction(KeyValue[] data);

    @Override
    protected VBox buildContent() {
        VBox root = new VBox(10);
        root.setPadding(new Insets(10));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);

        ChoiceBox<String> colBox = new ChoiceBox<String>();
        ArrayList<String> colNames = db.getColumnNames();
        for (int i = 0; i < colNames.size(); i++) {
            colBox.getItems().add(colNames.get(i));
        }
        if (colNames.size() > 0) {
            colBox.setValue(colNames.get(0));
        }

        TextField valField = new TextField();
        Button actionBtn = new Button(buttonText);

        actionBtn.setOnAction(e -> {
            validateAndExecute(colBox, valField);
        });

        grid.add(new Label("Field:"), 0, 0);
        grid.add(colBox, 1, 0);
        grid.add(new Label("Value:"), 0, 1);
        grid.add(valField, 1, 1);

        root.getChildren().addAll(grid, actionBtn, errorLabel);
        return root;
    }

    private void validateAndExecute(ChoiceBox<String> colBox, TextField valField) {
        try {
            String colName = colBox.getValue();
            InputValidator.validateRequired(colName, "Column");
            String rawText = valField.getText();
            InputValidator.validateRequired(rawText, "Value");
            String colType = InputValidator.findColumnType(db, colName);
            Object typedVal = InputValidator.validateAndConvert(rawText, colName, colType);
            KeyValue[] data = new KeyValue[1];
            data[0] = new KeyValue(colName, typedVal);
            executeAction(data);
        } catch (ValidationException ex) {
            errorLabel.setText(ex.getMessage());
        }
    }
}

// Window for deleting records by one field
class DeleteSingleWindow extends SingleFieldWindow {
    public DeleteSingleWindow(Main mainApp, DBSystem db) {
        super(mainApp, db, "Delete Record", "Delete");
    }


    @Override
    protected void executeAction(KeyValue[] data) {
        int deleted = db.deleteRecord(data);

        if (deleted > 0) {
            mainApp.refreshAllRecords(
                "Successfully deleted " + deleted + " record(s)."
            );

        } else if (deleted == 0) {
            mainApp.refreshAllRecords(
                "No matching record found. Nothing was deleted."
            );

            showInfo(
                "No records deleted",
                "No record matched the specified condition."
            );

        } else {
            errorLabel.setText(
                "Database error while deleting records."
            );
            return;
        }

        stage.close();
    }

}

// Window for searching records by one field
class SearchSingleWindow extends SingleFieldWindow {
    public SearchSingleWindow(Main mainApp, DBSystem db) {
        super(mainApp, db, "Search Record", "Search");
    }


    @Override
    protected void executeAction(KeyValue[] data) {
        ArrayList<ArrayList<String>> rows = db.searchRecord(data);

        if (db.getLastErrorMessage() != null) {
            errorLabel.setText(
                "Search failed: " + db.getLastErrorMessage()
            );
            return;
        }

        if (rows.isEmpty()) {
            mainApp.displayRows(rows, "No matching records found.");

            showInfo(
                "No records found",
                "No record matched " + data[0].getKey()
                    + " = " + data[0].getValue() + "."
            );
        } else {
            mainApp.displayRows(
                rows,
                "Found " + rows.size() + " matching records."
            );
        }

        stage.close();
    }

}

// Abstract base window for multi-condition delete and search
abstract class ConditionWindow extends PopupWindow {
    private String infoText;
    private String buttonText;

    public ConditionWindow(Main mainApp, DBSystem db, String title, String infoText, String buttonText) {
        super(mainApp, db, title, 500, 380);
        this.infoText = infoText;
        this.buttonText = buttonText;
    }

    protected abstract void executeAction(KeyValue[] data);

    @Override
    protected VBox buildContent() {
        VBox root = new VBox(10);
        root.setPadding(new Insets(10));

        Label infoLabel = new Label(infoText);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);

        ArrayList<String> colNames = db.getColumnNames();
        ArrayList<String> colTypes = db.getColumnTypes();
        ArrayList<ChoiceBox<String>> opBoxes = new ArrayList<ChoiceBox<String>>();
        ArrayList<TextField> fields = new ArrayList<TextField>();

        for (int i = 0; i < colNames.size(); i++) {
            Label lbl = new Label(colNames.get(i) + " (" + colTypes.get(i) + ")");
            ChoiceBox<String> opBox = new ChoiceBox<String>();
            opBox.getItems().addAll("=", "<", ">", "<=", ">=", "!=");
            opBox.setValue("=");
            TextField tf = new TextField();
            opBoxes.add(opBox);
            fields.add(tf);
            grid.add(lbl, 0, i);
            grid.add(opBox, 1, i);
            grid.add(tf, 2, i);
        }

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setPrefHeight(250);

        Button actionBtn = new Button(buttonText);
        actionBtn.setOnAction(e -> {
            validateAndExecute(opBoxes, fields);
        });

        root.getChildren().addAll(infoLabel, scroll, actionBtn, errorLabel);
        return root;
    }

    private void validateAndExecute(ArrayList<ChoiceBox<String>> opBoxes, ArrayList<TextField> fields) {
        ArrayList<String> colNames = db.getColumnNames();
        ArrayList<String> colTypes = db.getColumnTypes();
        ArrayList<KeyValue> pairs = new ArrayList<KeyValue>();

        try {
            for (int i = 0; i < colNames.size(); i++) {
                String rawText = fields.get(i).getText().trim();
                if (rawText.isEmpty()) {
                    continue;
                }
                String colName = colNames.get(i);
                String colType = colTypes.get(i);
                String chosenOp = opBoxes.get(i).getValue();
                String formatted = InputValidator.validateAndFormatCondition(rawText, chosenOp, colName, colType);
                pairs.add(new KeyValue(colName, formatted));
            }
            if (pairs.size() == 0) {
                throw new ValidationException("Please enter at least one condition.");
            }
        } catch (ValidationException ex) {
            errorLabel.setText(ex.getMessage());
            return;
        }

        KeyValue[] data = new KeyValue[pairs.size()];
        for (int i = 0; i < pairs.size(); i++) {
            data[i] = pairs.get(i);
        }
        executeAction(data);
    }
}

// Window for deleting records using multiple conditions
class DeleteMultipleWindow extends ConditionWindow {
    public DeleteMultipleWindow(Main mainApp, DBSystem db) {
        super(mainApp, db, "Delete by Conditions", "Enter conditions for one or more fields (e.g. <18, >182) or choose operator:", "Delete Matching");
    }

    @Override
    protected void executeAction(KeyValue[] data) {
        int deleted = db.deleteMultipleRecords(data);

        if (deleted > 0) {
            mainApp.refreshAllRecords(
                "Successfully deleted " + deleted + " record(s)."
            );

        } else if (deleted == 0) {
            mainApp.refreshAllRecords(
                "No records matched the conditions. Nothing was deleted."
            );

            showInfo(
                "No records deleted",
                "No records matched all the selected conditions."
            );

        } else {
            errorLabel.setText(
                "Database error while deleting records."
            );
            return;
        }

        stage.close();
    }

}

// Window for searching records using multiple conditions
class SearchMultipleWindow extends ConditionWindow {
    public SearchMultipleWindow(Main mainApp, DBSystem db) {
        super(mainApp, db, "Search by Conditions", "Enter conditions for one or more fields (e.g. >100, <18) or choose operator:", "Search Matching");
    }


    @Override
    protected void executeAction(KeyValue[] data) {
        ArrayList<ArrayList<String>> rows =
                db.searchMultipleRecords(data);

        if (db.getLastErrorMessage() != null) {
            errorLabel.setText(
                "Search failed: " + db.getLastErrorMessage()
            );
            return;
        }

        if (rows.isEmpty()) {
            mainApp.displayRows(
                rows,
                "No records matched the selected conditions."
            );

            showInfo(
                "No records found",
                "No records matched all the selected conditions."
            );
        } else {
            mainApp.displayRows(
                rows,
                "Found " + rows.size() + " matching records."
            );
        }

        stage.close();
    }

}

// Window for sorting records by one column
class SortWindow extends PopupWindow {
    public SortWindow(Main mainApp, DBSystem db) {
        super(mainApp, db, "Sort Records", 340, 220);
    }

    @Override
    protected VBox buildContent() {
        VBox root = new VBox(10);
        root.setPadding(new Insets(10));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);

        ChoiceBox<String> colBox = new ChoiceBox<String>();
        ArrayList<String> colNames = db.getColumnNames();
        for (int i = 0; i < colNames.size(); i++) {
            colBox.getItems().add(colNames.get(i));
        }
        if (colNames.size() > 0) {
            colBox.setValue(colNames.get(0));
        }

        RadioButton ascBtn = new RadioButton("Ascending");
        RadioButton descBtn = new RadioButton("Descending");
        ToggleGroup group = new ToggleGroup();
        ascBtn.setToggleGroup(group);
        descBtn.setToggleGroup(group);
        ascBtn.setSelected(true);

        Button sortBtn = new Button("Sort");
        sortBtn.setOnAction(e -> {
            validateAndSort(colBox, ascBtn, descBtn);
        });

        grid.add(new Label("Sort by field:"), 0, 0);
        grid.add(colBox, 1, 0);
        grid.add(new Label("Order:"), 0, 1);
        grid.add(ascBtn, 1, 1);
        grid.add(descBtn, 1, 2);

        root.getChildren().addAll(grid, sortBtn, errorLabel);
        return root;
    }

    private void validateAndSort(ChoiceBox<String> colBox, RadioButton ascBtn, RadioButton descBtn) {
        try {
            String colName = colBox.getValue();
            InputValidator.validateRequired(colName, "Column");
            if (!ascBtn.isSelected() && !descBtn.isSelected()) {
                throw new ValidationException("Please choose Ascending or Descending.");
            }
            String dir = "ascd";
            if (descBtn.isSelected()) {
                dir = "dscd";
            }
            KeyValue[] data = new KeyValue[1];
            data[0] = new KeyValue(colName, dir);

            
            ArrayList<ArrayList<String>> rows = db.sortRecords(data);

            if (db.getLastErrorMessage() != null) {
                errorLabel.setText(
                    "Sorting failed. Check the database connection and try again."
                );
                return;
            }

            if (rows.isEmpty()) {
                mainApp.displayRows(
                    rows,
                    "There are no records to sort."
                );
            } else {
                String direction = descBtn.isSelected()
                        ? "descending"
                        : "ascending";

                mainApp.displayRows(
                    rows,
                    "Sorted by " + colName + " (" + direction + ")."
                );
            }

            stage.close();


        } catch (ValidationException ex) {
            errorLabel.setText(ex.getMessage());
        }
    }
}

// Finds exactly one record before opening the edit form.
class UpdateRecordWindow extends ConditionWindow {

    public UpdateRecordWindow(Main mainApp, DBSystem db) {
        super(
            mainApp,
            db,
            "Edit Record",
            "Enter conditions to find the record you want to edit.",
            "Find Record"
        );
    }

    @Override
    protected void executeAction(KeyValue[] data) {

        ArrayList<ArrayList<String>> rows =
            db.searchMultipleRecords(data);

        if (db.getLastErrorMessage() != null) {
            errorLabel.setText(
                "Search failed: " + db.getLastErrorMessage()
            );
            return;
        }

        if (rows.isEmpty()) {
            mainApp.displayRows(
                rows,
                "No matching record found."
            );

            showInfo(
                "Record not found",
                "No record matches the selected conditions."
            );

            stage.close();
            return;
        }

        if (rows.size() > 1) {
            mainApp.displayRows(
                rows,
                "Several records match. Add more conditions to identify one."
            );

            errorLabel.setText(
                "More than one record matches. Please make the conditions more specific."
            );
            return;
        }

        // Exactly one record was found.
        UpdateValuesWindow editWindow =
            new UpdateValuesWindow(mainApp, db, data, rows.get(0));

        editWindow.open();
        stage.close();
    }
}

// Form for changing values of one selected record.
class UpdateValuesWindow extends PopupWindow {

    private KeyValue[] conditions;
    private ArrayList<String> currentRow;

    private ArrayList<TextField> valueFields =
        new ArrayList<TextField>();

    private ArrayList<Integer> columnIndexes =
        new ArrayList<Integer>();

    public UpdateValuesWindow(
            Main mainApp,
            DBSystem db,
            KeyValue[] conditions,
            ArrayList<String> currentRow) {

        super(mainApp, db, "Edit Record Values", 520, 440);

        this.conditions = conditions;
        this.currentRow = currentRow;
    }

    @Override
    protected VBox buildContent() {
        VBox root = new VBox(10);
        root.setPadding(new Insets(10));

        Label infoLabel = new Label(
            "Edit the fields you want to change. Leave other values unchanged."
        );

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);

        ArrayList<String> colNames = db.getColumnNames();
        ArrayList<String> colTypes = db.getColumnTypes();
        ArrayList<String> colExtras = db.getColumnExtras();

        for (int i = 0; i < colNames.size(); i++) {

            // Auto-increment columns are managed by MySQL.
            if (colExtras.get(i).toLowerCase().contains("auto_increment")) {
                continue;
            }

            Label label = new Label(
                colNames.get(i) + " (" + colTypes.get(i) + "):"
            );

            TextField field = new TextField(currentRow.get(i));

            valueFields.add(field);
            columnIndexes.add(i);

            grid.add(label, 0, valueFields.size() - 1);
            grid.add(field, 1, valueFields.size() - 1);
        }

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(290);

        Button updateButton = new Button("Save Changes");

        updateButton.setOnAction(e -> {
            validateAndUpdate();
        });

        root.getChildren().addAll(
            infoLabel,
            scroll,
            updateButton,
            errorLabel
        );

        return root;
    }

    private void validateAndUpdate() {

        ArrayList<String> colNames = db.getColumnNames();
        ArrayList<String> colTypes = db.getColumnTypes();
        ArrayList<String> colNulls = db.getColumnNulls();

        ArrayList<KeyValue> pairs = new ArrayList<KeyValue>();

        try {
            for (int i = 0; i < valueFields.size(); i++) {

                int columnIndex = columnIndexes.get(i);

                String colName = colNames.get(columnIndex);
                String colType = colTypes.get(columnIndex);
                String colNull = colNulls.get(columnIndex);

                String newText = valueFields.get(i).getText();
                String oldText = currentRow.get(columnIndex);

                // Unchanged values are not included in the UPDATE.
                if (newText.equals(oldText)) {
                    continue;
                }

                // An empty changed field means SQL NULL,
                // but only when the database column allows NULL.
                if (newText.trim().isEmpty()) {

                    if (colNull.equalsIgnoreCase("YES")) {
                        pairs.add(new KeyValue(colName, null));
                        continue;
                    }

                    throw new ValidationException(
                        "Field '" + colName + "' cannot be empty."
                    );
                }

                Object typedValue =
                    InputValidator.validateAndConvert(
                        newText,
                        colName,
                        colType
                    );

                pairs.add(new KeyValue(colName, typedValue));
            }

            if (pairs.isEmpty()) {
                throw new ValidationException(
                    "No changes were made."
                );
            }

        } catch (ValidationException ex) {
            errorLabel.setText(ex.getMessage());
            return;
        }

        KeyValue[] updates = new KeyValue[pairs.size()];

        for (int i = 0; i < pairs.size(); i++) {
            updates[i] = pairs.get(i);
        }

        int result = db.updateRecord(conditions, updates);

        if (result == 1) {

            mainApp.refreshAllRecords("Record updated successfully.");

            stage.close();

            showInfo(
                "Update successful",
                "The record was updated successfully."
            );

        } else if (result == 0) {

            errorLabel.setText(
                "The record no longer matches the selected conditions."
            );

        } else if (result == -2) {

            errorLabel.setText(
                "More than one record now matches. No changes were made."
            );

        } else {

            errorLabel.setText(
                "Update failed: " + db.getLastErrorMessage()
            );
        }
    }
}
