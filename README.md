# MySQL Database Editor (`team_project`)

## 1. Problem Definition and Project Scope
Working with relational databases through a raw SQL command line can be slow and error-prone for everyday tasks such as adding records, filtering rows by multiple conditions, or sorting columns. This project is a desktop JavaFX MySQL Database Editor that lets a user connect to any MySQL server, browse databases and tables, inspect table records visually, and perform structured insert, delete, search, and sort operations without writing SQL manually.

All database operations accept `KeyValue[]` arrays (`model.KeyValue`), while input validation and type conversion happen in the UI layer (`ui.InputValidator`) before calling `db.DBSystem`.

---

## 2. Implemented Features
- **Database Connection & Browser (`ConnectWindow`)**: Connect using IP, port, username, password, database name, and table name. Includes `Load Databases` (`SHOW DATABASES`) and `Load Tables` (`SHOW TABLES`) selectors, defaulting to the `BMI_DB.students` schema from Lab 11.
- **Dynamic Table Display (`Main`)**: Reads table metadata via `DESCRIBE` and renders full-width striped rows and headers dynamically in a scrollable `GridPane`, with numeric columns right-aligned and text columns left-aligned.
- **Activity Logging (`BaseConnection.logAction`)**: Automatically records connection and record operations with timestamps into `activity.log` using `java.io` (`FileWriter`, `PrintWriter`) and `java.util.Date`.
- **Add Record (`AddRecordWindow`)**: Dynamically creates fields for every column in the open table, validates integer, decimal, and `varchar` length limits, converts values to their proper Java types, and calls `DBSystem.addRecord(KeyValue[] data)`.
- **Single-Field Delete (`DeleteSingleWindow`)**: Deletes matching rows using a 1-element `KeyValue[]` array (`DBSystem.deleteRecord(KeyValue[] data)`).
- **Multi-Condition Delete (`DeleteMultipleWindow`)**: Deletes rows matching multiple comparison conditions such as `age < 18` and `inactivity > 182` passed as `KeyValue[]` (`DBSystem.deleteMultipleRecords(KeyValue[] data)`).
- **Sorting (`SortWindow`)**: Sorts any column ascending (`"ascd"`) or descending (`"dscd"`) using a 1-element `KeyValue[]` array (`DBSystem.sortRecords(KeyValue[] data)`).
- **Single-Field Search (`SearchSingleWindow`)**: Searches rows matching one exact `KeyValue` pair (`DBSystem.searchRecord(KeyValue[] data)`).
- **Multi-Condition Search (`SearchMultipleWindow`)**: Filters rows using multiple comparison conditions such as `money > 100` and `age < 18` (`DBSystem.searchMultipleRecords(KeyValue[] data)`).

---

## 3. Object-Oriented Design and Design Patterns
- **Encapsulation**: `KeyValue`, `BaseConnection`, `DBSystem`, and `PopupWindow` keep fields `private` or `protected` and expose controlled getters/setters.
- **Abstraction & Inheritance**:
  - `db.BaseConnection` is an `abstract` base class holding connection properties, shared `activity.log` file logging, and declaring abstract `getUrl()` and `loadStructure()`. `db.DBSystem` extends `BaseConnection`.
  - `ui.PopupWindow` is an `abstract` base class for all popup dialogs (`ConnectWindow`, `AddRecordWindow`, `SortWindow`, `SingleFieldWindow`, `ConditionWindow`).
  - `ui.SingleFieldWindow` abstracts shared UI and validation for `DeleteSingleWindow` and `SearchSingleWindow`.
  - `ui.ConditionWindow` abstracts shared UI and validation for `DeleteMultipleWindow` and `SearchMultipleWindow`.
- **Interface**: `db.DatabaseOperations` defines the database contract implemented by `DBSystem`.
- **Polymorphism**:
  - `Main.openPopup(PopupWindow window, boolean requireConnection)` opens every dialog through the `PopupWindow` superclass reference.
  - `SingleFieldWindow` and `ConditionWindow` invoke `executeAction(KeyValue[] data)` polymorphically on their concrete subclasses.
- **Custom Exception**: `model.ValidationException` separates user input errors from JDBC `SQLException`s and `IOException`s.
- **Design Pattern — Singleton**: `DBSystem.getInstance()` ensures the main application shares a single active `DBSystem` instance (while retaining the parameterized constructor for temporary database/table discovery in `ConnectWindow`).

---

## 4. UML Class Diagram

```mermaid
classDiagram
    class KeyValue {
        -String key
        -Object value
        +KeyValue(String key, Object value)
        +getKey() String
        +setKey(String key) void
        +getValue() Object
        +setValue(Object value) void
    }

    class ValidationException {
        +ValidationException(String message)
    }

    class DatabaseOperations {
        <<interface>>
        +addRecord(KeyValue[] data) int
        +deleteRecord(KeyValue[] data) int
        +deleteMultipleRecords(KeyValue[] data) int
        +sortRecords(KeyValue[] data) ArrayList~ArrayList~String~~
        +searchRecord(KeyValue[] data) ArrayList~ArrayList~String~~
        +searchMultipleRecords(KeyValue[] data) ArrayList~ArrayList~String~~
        +getAllRecords() ArrayList~ArrayList~String~~
    }

    class BaseConnection {
        <<abstract>>
        #String ip
        #int port
        #String dbName
        #String tableName
        #String user
        #String password
        +BaseConnection()
        +BaseConnection(String ip, int port, String dbName, String tableName, String user, String password)
        +getIp() String
        +setIp(String ip) void
        +getPort() int
        +setPort(int port) void
        +getDbName() String
        +setDbName(String dbName) void
        +getTableName() String
        +setTableName(String tableName) void
        +getUser() String
        +setUser(String user) void
        +getPassword() String
        +setPassword(String password) void
        +getServerUrl() String
        #logAction(String message) void
        +getUrl()* String
        +loadStructure()* boolean
    }

    class DBSystem {
        -DBSystem instance$
        -ArrayList~String~ columnNames
        -ArrayList~String~ columnTypes
        -ArrayList~String~ columnNulls
        -ArrayList~String~ columnExtras
        +DBSystem()
        +DBSystem(String ip, int port, String dbName, String tableName, String user, String password)
        +getInstance()$ DBSystem
        +getColumnNames() ArrayList~String~
        +getColumnTypes() ArrayList~String~
        +getColumnNulls() ArrayList~String~
        +getColumnExtras() ArrayList~String~
        +getUrl() String
        +getDatabases() ArrayList~String~
        +getTables() ArrayList~String~
        +loadStructure() boolean
        +getAllRecords() ArrayList~ArrayList~String~~
        +addRecord(KeyValue[] data) int
        +deleteRecord(KeyValue[] data) int
        +deleteMultipleRecords(KeyValue[] data) int
        +sortRecords(KeyValue[] data) ArrayList~ArrayList~String~~
        +searchRecord(KeyValue[] data) ArrayList~ArrayList~String~~
        +searchMultipleRecords(KeyValue[] data) ArrayList~ArrayList~String~~
    }

    class InputValidator {
        +isIntType(String colType)$ boolean
        +isDoubleType(String colType)$ boolean
        +getVarcharMaxLen(String colType)$ int
        +findColumnType(DBSystem db, String colName)$ String
        +validatePort(String portStr)$ int
        +validateRequired(String text, String label)$ void
        +validateAndConvert(String rawText, String colName, String colType)$ Object
        +validateAndFormatCondition(String rawText, String chosenOp, String colName, String colType)$ String
    }

    class PopupWindow {
        <<abstract>>
        #Stage stage
        #Main mainApp
        #DBSystem db
        #Label errorLabel
        -int width
        -int height
        +PopupWindow(Main mainApp, DBSystem db, String title, int width, int height)
        #buildContent()* VBox
        +open() void
    }

    class ConnectWindow {
        +ConnectWindow(Main mainApp, DBSystem db)
        #buildContent() VBox
    }

    class AddRecordWindow {
        +AddRecordWindow(Main mainApp, DBSystem db)
        #buildContent() VBox
    }

    class SingleFieldWindow {
        <<abstract>>
        -String buttonText
        +SingleFieldWindow(Main mainApp, DBSystem db, String title, String buttonText)
        #executeAction(KeyValue[] data)* void
        #buildContent() VBox
    }

    class DeleteSingleWindow {
        +DeleteSingleWindow(Main mainApp, DBSystem db)
        #executeAction(KeyValue[] data) void
    }

    class SearchSingleWindow {
        +SearchSingleWindow(Main mainApp, DBSystem db)
        #executeAction(KeyValue[] data) void
    }

    class ConditionWindow {
        <<abstract>>
        -String infoText
        -String buttonText
        +ConditionWindow(Main mainApp, DBSystem db, String title, String infoText, String buttonText)
        #executeAction(KeyValue[] data)* void
        #buildContent() VBox
    }

    class DeleteMultipleWindow {
        +DeleteMultipleWindow(Main mainApp, DBSystem db)
        #executeAction(KeyValue[] data) void
    }

    class SearchMultipleWindow {
        +SearchMultipleWindow(Main mainApp, DBSystem db)
        #executeAction(KeyValue[] data) void
    }

    class SortWindow {
        +SortWindow(Main mainApp, DBSystem db)
        #buildContent() VBox
    }

    class Main {
        -DBSystem db
        -Label statusDot
        -Label statusLabel
        -Label messageLabel
        -Label countLabel
        -GridPane tableGrid
        +start(Stage primaryStage) void
        +onDatabaseOpened() void
        +refreshAllRecords(String msg) void
        +displayRows(ArrayList~ArrayList~String~~ rows, String msg) void
        +main(String[] args)$ void
    }

    BaseConnection <|-- DBSystem
    DatabaseOperations <|.. DBSystem
    DBSystem ..> KeyValue : uses
    PopupWindow <|-- ConnectWindow
    PopupWindow <|-- AddRecordWindow
    PopupWindow <|-- SingleFieldWindow
    PopupWindow <|-- ConditionWindow
    PopupWindow <|-- SortWindow
    SingleFieldWindow <|-- DeleteSingleWindow
    SingleFieldWindow <|-- SearchSingleWindow
    ConditionWindow <|-- DeleteMultipleWindow
    ConditionWindow <|-- SearchMultipleWindow
    PopupWindow --> Main
    PopupWindow --> DBSystem
    Main --> DBSystem
    Main ..> PopupWindow : opens
    AddRecordWindow ..> InputValidator : validates
    ConnectWindow ..> InputValidator : validates
    SingleFieldWindow ..> InputValidator : validates
    ConditionWindow ..> InputValidator : validates
    SortWindow ..> InputValidator : validates
    InputValidator ..> ValidationException : throws
```

---

## 5. Java Packages and APIs Used
- `java.sql` (`Connection`, `DriverManager`, `PreparedStatement`, `ResultSet`, `SQLException`): Parameterized MySQL queries and schema inspection (`SHOW DATABASES`, `SHOW TABLES`, `DESCRIBE`).
- `javafx.application`, `javafx.geometry`, `javafx.scene`, `javafx.stage` (`Application`, `Stage`, `Scene`, `VBox`, `HBox`, `GridPane`, `ColumnConstraints`, `ScrollPane`, `Label`, `TextField`, `ChoiceBox`, `RadioButton`, `ToggleGroup`, `Button`): Desktop GUI and popup windows.
- `java.io` (`FileWriter`, `PrintWriter`, `IOException`): Writing timestamped database events to `activity.log`.
- `java.util` (`ArrayList`, `Date`): Storing dynamic table schemas/rows and formatting timestamps for `activity.log`.

---

## 6. Teamwork and Individual Contribution (Suggested Task Log)
Fill in your actual team member names and Git commit IDs before submission:

| Member | Assigned Package(s) / Component | Key Responsibilities |
| --- | --- | --- |
| Bekzod Shermuxamedov | `ui` + documentation (`Main`, `PopupWindow` hierarchy, `README.md`) | Frontend architecture: main JavaFX window, striped `TableView`, toolbar & status bars, `PopupWindow` dialog hierarchy (add, delete, search, sort), UI event handling, UML diagram, and UI documentation |
| Yana Semianiuta | `db` + `model` + `ui.InputValidator` (`BaseConnection`, `DatabaseOperations`, `DBSystem`, `KeyValue`, `ValidationException`, `InputValidator`) | Backend & frontend validation support: JDBC connection management, `DESCRIBE`, `activity.log` logging, CRUD/search/sort operations (`addRecord`, `deleteRecord`, `deleteMultipleRecords`, `sortRecords`, `searchRecord`, `searchMultipleRecords`), `KeyValue` model & `ValidationException`, plus frontend `InputValidator` SQL type checking, UI-to-DB error handling, and integration testing |

---

## 7. Setup and Run Instructions

### Prerequisites
- **JDK**: Java 26 (`C:\Program Files\Java\jdk-26.0.2.1`)
- **JavaFX SDK**: `C:\Program Files\Java\javafx-sdk-27.0.1\lib`
- **MySQL Connector/J**: `C:\Program Files\Java\mysql-connector-j-26.10.0.jar`
- **MySQL Server**: Running locally on port `3306`

### Sample Database Setup (Lab 11 Schema)
If `BMI_DB.students` is not created yet, run in MySQL:
```sql
CREATE DATABASE IF NOT EXISTS BMI_DB;
USE BMI_DB;
CREATE TABLE IF NOT EXISTS students (
    id INT PRIMARY KEY,
    name VARCHAR(100),
    weight DOUBLE,
    height DOUBLE
);
```

### Running from IntelliJ IDEA
1. Open `C:\Users\User_1\Desktop\Uni\java\team_project` in IntelliJ IDEA.
2. Ensure Project SDK is set to `26` and MySQL service (`MySQL80`) is started.
3. Run the `Main` configuration (`ui.Main`), which already includes the JavaFX VM arguments:
   `--module-path "C:\Program Files\Java\javafx-sdk-27.0.1\lib" --add-modules javafx.controls`

### Compiling and Running from PowerShell
Compile:
```powershell
& "C:\Program Files\Java\jdk-26.0.2.1\bin\javac.exe" --module-path "C:\Program Files\Java\javafx-sdk-27.0.1\lib" --add-modules javafx.controls -cp "C:\Program Files\Java\mysql-connector-j-26.10.0.jar" -d "C:\Users\User_1\Desktop\Uni\java\team_project\out\production\team_project" (Get-ChildItem -Path "C:\Users\User_1\Desktop\Uni\java\team_project\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```

Run:
```powershell
& "C:\Program Files\Java\jdk-26.0.2.1\bin\java.exe" --module-path "C:\Program Files\Java\javafx-sdk-27.0.1\lib" --add-modules javafx.controls -cp "C:\Users\User_1\Desktop\Uni\java\team_project\out\production\team_project;C:\Program Files\Java\mysql-connector-j-26.10.0.jar" ui.Main
```

---

## 8. Short User Guide
1. **Connect**: On startup, the app tries to open `BMI_DB.students` automatically. Click **Open Database** to switch IP/port/user/database/table or browse via **Load Databases** and **Load Tables**.
2. **Add Record**: Click **Add Record**, fill in the fields (matching column types), and click **Add record**.
3. **Delete**:
   - **Delete (1 Field)**: Pick a column and exact value to delete matching rows.
   - **Delete (Conditions)**: Enter one or more conditions (for example `<18` or `>182`, or pick an operator from the dropdown) and click **Delete Matching**.
4. **Sort**: Click **Sort**, choose a column and Ascending/Descending, and click **Sort**.
5. **Search**:
   - **Search (1 Field)**: Find rows where a column equals a specific value.
   - **Search (Conditions)**: Filter rows with one or more conditions (for example `>100`, `<18`).
   - Click **Show All** at any time to display all rows again.

---

## 9. Libraries and References
- **Oracle Java SE / JDK 26 API Documentation** (`java.sql`, `java.io`, `java.util`)
- **OpenJFX / JavaFX 27.0.1** (`javafx.controls`, `javafx.graphics`, `javafx.base`)
- **MySQL Connector/J 26.10.0** (`mysql-connector-j-26.10.0.jar`)
- Course laboratory assignments (`lab6`–`lab12`) for OOP, Singleton, GUI, and JDBC reference patterns
