package db;

import model.KeyValue;
import java.sql.*;
import java.util.ArrayList;

// Handles MySQL queries and table metadata
public class DBSystem extends BaseConnection implements DatabaseOperations {
    private static DBSystem instance = null;

    private ArrayList<String> columnNames;
    private ArrayList<String> columnTypes;
    private ArrayList<String> columnNulls;
    private ArrayList<String> columnExtras;
    private String lastErrorMessage = null;

    public DBSystem() {
        super();
        this.columnNames = new ArrayList<String>();
        this.columnTypes = new ArrayList<String>();
        this.columnNulls = new ArrayList<String>();
        this.columnExtras = new ArrayList<String>();
    }

    public DBSystem(String ip, int port, String dbName, String tableName, String user, String password) {
        super(ip, port, dbName, tableName, user, password);
        this.columnNames = new ArrayList<String>();
        this.columnTypes = new ArrayList<String>();
        this.columnNulls = new ArrayList<String>();
        this.columnExtras = new ArrayList<String>();
    }

    // Obtaining the singleton instance
    public static DBSystem getInstance() {
        if (instance == null) {
            instance = new DBSystem();
        }
        return instance;
    }

    public ArrayList<String> getColumnNames() {
        return columnNames;
    }

    public ArrayList<String> getColumnTypes() {
        return columnTypes;
    }

    public ArrayList<String> getColumnNulls() {
        return columnNulls;
    }

    public ArrayList<String> getColumnExtras() {
        return columnExtras;
    }

    public String getLastErrorMessage() {
        return lastErrorMessage;
    }

    @Override
    public String getUrl() {
        return "jdbc:mysql://" + ip + ":" + port + "/" + dbName + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    // Lists all databases on the server
    public ArrayList<String> getDatabases() {
        ArrayList<String> list = new ArrayList<String>();
        String query = "SHOW DATABASES";
        try (
                Connection con = DriverManager.getConnection(getServerUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            ResultSet rows = st.executeQuery();
            while (rows.next()) {
                list.add(rows.getString(1));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // Lists all tables in the selected database
    public ArrayList<String> getTables() {
        ArrayList<String> list = new ArrayList<String>();
        String query = "SHOW TABLES";
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            ResultSet rows = st.executeQuery();
            while (rows.next()) {
                list.add(rows.getString(1));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // Reads column names and types of the active table
    @Override
    public boolean loadStructure() {
        columnNames.clear();
        columnTypes.clear();
        columnNulls.clear();
        columnExtras.clear();
        String query = "DESCRIBE `" + tableName + "`";
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            ResultSet rows = st.executeQuery();
            while (rows.next()) {
                String field = rows.getString("Field");
                String type = rows.getString("Type");
                String isNull = rows.getString("Null");
                String extra = rows.getString("Extra");
                if (type == null) {
                    type = "";
                } else {
                    type = type.toLowerCase();
                }
                if (isNull == null) {
                    isNull = "";
                }
                if (extra == null) {
                    extra = "";
                }
                columnNames.add(field);
                columnTypes.add(type);
                columnNulls.add(isNull);
                columnExtras.add(extra);
            }
            if (columnNames.size() > 0) {
                logAction("Opened table " + dbName + "." + tableName);
                return true;
            }
            return false;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // Reads every row from a ResultSet into a list of lists
    private ArrayList<ArrayList<String>> readRows(ResultSet rows) throws SQLException {
        ArrayList<ArrayList<String>> result = new ArrayList<ArrayList<String>>();
        while (rows.next()) {
            ArrayList<String> row = new ArrayList<String>();
            for (int i = 0; i < columnNames.size(); i++) {
                String val = rows.getString(columnNames.get(i));
                if (val == null) {
                    val = "NULL";
                }
                row.add(val);
            }
            result.add(row);
        }
        return result;
    }

    @Override
    public ArrayList<ArrayList<String>> getAllRecords() {
        ArrayList<ArrayList<String>> result = new ArrayList<ArrayList<String>>();

        lastErrorMessage = null;

        String query = "SELECT * FROM `" + tableName + "`";
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            ResultSet rows = st.executeQuery();
            result = readRows(rows);
        } catch (SQLException ex) {
                lastErrorMessage = ex.getMessage();
                ex.printStackTrace();
        }
        return result;
    }

    // Binds already-typed values into PreparedStatement
    private void setParam(PreparedStatement st, int index, Object val) throws SQLException {
        if (val == null) {
            st.setNull(index, Types.NULL);
        } else if (val instanceof Integer) {
            st.setInt(index, (Integer) val);
        } else if (val instanceof Double) {
            st.setDouble(index, (Double) val);
        } else if (val instanceof String) {
            st.setString(index, (String) val);
        } else {
            st.setObject(index, val);
        }
    }

    private String extractOperator(String text) {
        String s = text.trim();
        if (s.startsWith(">=")) {
            return ">=";
        } else if (s.startsWith("<=")) {
            return "<=";
        } else if (s.startsWith("!=")) {
            return "!=";
        } else if (s.startsWith("<>")) {
            return "<>";
        } else if (s.startsWith(">")) {
            return ">";
        } else if (s.startsWith("<")) {
            return "<";
        } else if (s.startsWith("=")) {
            return "=";
        }
        return "=";
    }

    private String extractValuePart(String text) {
        String s = text.trim();
        if (s.startsWith(">=") || s.startsWith("<=") || s.startsWith("!=") || s.startsWith("<>")) {
            return s.substring(2).trim();
        } else if (s.startsWith(">") || s.startsWith("<") || s.startsWith("=")) {
            return s.substring(1).trim();
        }
        return s;
    }

    private void setConditionParam(PreparedStatement st, int index, String colName, String valPart) throws SQLException {
        String type = "";
        for (int i = 0; i < columnNames.size(); i++) {
            if (columnNames.get(i).equals(colName)) {
                type = columnTypes.get(i);
                break;
            }
        }
        if (type.contains("int")) {
            st.setInt(index, Integer.parseInt(valPart));
        } else if (type.contains("double") || type.contains("float") || type.contains("decimal") || type.contains("numeric") || type.contains("real")) {
            st.setDouble(index, Double.parseDouble(valPart));
        } else {
            st.setString(index, valPart);
        }
    }

    // Adds a new record using validated KeyValue pairs
    @Override
    public int addRecord(KeyValue[] data) {
        String cols = "";
        String placeholders = "";
        for (int i = 0; i < data.length; i++) {
            if (i > 0) {
                cols = cols + ", ";
                placeholders = placeholders + ", ";
            }
            cols = cols + "`" + data[i].getKey() + "`";
            placeholders = placeholders + "?";
        }
        String query = "INSERT INTO `" + tableName + "` (" + cols + ") VALUES (" + placeholders + ")";
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            for (int i = 0; i < data.length; i++) {
                setParam(st, i + 1, data[i].getValue());
            }
            int rows = st.executeUpdate();
            logAction("Added record to " + tableName + " (" + rows + " row)");
            return rows;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return -1;
        }
    }

    
    // Quotes an SQL identifier safely.
    private String quoteIdentifier(String name) {
        return "`" + name.replace("`", "``") + "`";
    }

    // Binds condition values using the existing column-type information.
    private void bindUpdateConditions(
            PreparedStatement st,
            KeyValue[] conditions,
            int startIndex
    ) throws SQLException {

        for (int i = 0; i < conditions.length; i++) {
            String rawValue = String.valueOf(
                conditions[i].getValue()
            );

            String valuePart = extractValuePart(rawValue);

            setConditionParam(
                st,
                startIndex + i,
                conditions[i].getKey(),
                valuePart
            );
        }
    }

    // Updates a record only when the conditions identify exactly one row.
    // Returns 1 on success, 0 when no row matches,
    // -2 when multiple rows match, and -1 on error.
    @Override
    public int updateRecord(KeyValue[] conditions, KeyValue[] updates) {
        lastErrorMessage = null;

        if (conditions == null || conditions.length == 0 ||
                updates == null || updates.length == 0) {
            lastErrorMessage = "Conditions and updated values cannot be empty.";
            return -1;
        }

        // Make sure all supplied column names belong to the selected table.
        for (int i = 0; i < conditions.length; i++) {
            if (conditions[i] == null ||
                    !columnNames.contains(conditions[i].getKey())) {
                lastErrorMessage = "Invalid condition column.";
                return -1;
            }

            String op = extractOperator(
                String.valueOf(conditions[i].getValue())
            );

            if (!op.equals("=") && !op.equals("<") &&
                    !op.equals(">") && !op.equals("<=") &&
                    !op.equals(">=") && !op.equals("!=") &&
                    !op.equals("<>")) {
                lastErrorMessage = "Invalid comparison operator.";
                return -1;
            }
        }

        for (int i = 0; i < updates.length; i++) {
            if (updates[i] == null ||
                    !columnNames.contains(updates[i].getKey())) {
                lastErrorMessage = "Invalid update column.";
                return -1;
            }
        }

        // Build the WHERE clause.
        StringBuilder whereClause = new StringBuilder();

        for (int i = 0; i < conditions.length; i++) {
            if (i > 0) {
                whereClause.append(" AND ");
            }

            String rawCondition =
                String.valueOf(conditions[i].getValue());

            String operator = extractOperator(rawCondition);

            whereClause.append(
                quoteIdentifier(conditions[i].getKey())
            );
            whereClause.append(" ");
            whereClause.append(operator);
            whereClause.append(" ?");
        }

        // Build the SET clause.
        StringBuilder setClause = new StringBuilder();

        for (int i = 0; i < updates.length; i++) {
            if (i > 0) {
                setClause.append(", ");
            }

            setClause.append(
                quoteIdentifier(updates[i].getKey())
            );
            setClause.append(" = ?");
        }

        String quotedTable = quoteIdentifier(tableName);

        // Lock and check matching rows before updating.
        String checkQuery =
            "SELECT 1 FROM " + quotedTable +
            " WHERE " + whereClause +
            " LIMIT 2 FOR UPDATE";

        String updateQuery =
            "UPDATE " + quotedTable +
            " SET " + setClause +
            " WHERE " + whereClause;

        try (Connection con =
                DriverManager.getConnection(getUrl(), user, password)) {

            con.setAutoCommit(false);

            try {
                // Count matching rows, stopping once we find two.
                int matches = 0;

                try (PreparedStatement check =
                        con.prepareStatement(checkQuery)) {

                    bindUpdateConditions(check, conditions, 1);

                    try (ResultSet rows = check.executeQuery()) {
                        while (rows.next()) {
                            matches++;

                            if (matches >= 2) {
                                break;
                            }
                        }
                    }
                }

                if (matches == 0) {
                    con.rollback();
                    return 0;
                }

                if (matches > 1) {
                    con.rollback();
                    lastErrorMessage =
                        "More than one record matches. Add more conditions.";
                    return -2;
                }

                // Exactly one row matches. Perform the update.
                try (PreparedStatement update =
                        con.prepareStatement(updateQuery)) {

                    // First bind the new field values.
                    for (int i = 0; i < updates.length; i++) {
                        setParam(
                            update,
                            i + 1,
                            updates[i].getValue()
                        );
                    }

                    // Then bind the WHERE conditions.
                    bindUpdateConditions(
                        update,
                        conditions,
                        updates.length + 1
                    );

                    int affectedRows = update.executeUpdate();

                    if (affectedRows > 1) {
                        con.rollback();
                        lastErrorMessage =
                            "Update affected more than one record.";
                        return -1;
                    }
                }

                con.commit();

                logAction("Updated one record in " + tableName);
                return 1;

            } catch (SQLException | RuntimeException ex) {
                try {
                    con.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }

                lastErrorMessage = ex.getMessage();
                ex.printStackTrace();
                return -1;
            }

        } catch (SQLException ex) {
            lastErrorMessage = ex.getMessage();
            ex.printStackTrace();
            return -1;
        }
    }

    // Deletes records matching one key-value pair
    @Override
    public int deleteRecord(KeyValue[] data) {
        String query = "DELETE FROM `" + tableName + "` WHERE `" + data[0].getKey() + "` = ?";
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            setParam(st, 1, data[0].getValue());
            int rowsDeleted = st.executeUpdate();
            logAction("Deleted by " + data[0].getKey() + " from " + tableName + " (" + rowsDeleted + " rows)");
            return rowsDeleted;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return -1;
        }
    }

    // Deletes records matching multiple comparison conditions
    @Override
    public int deleteMultipleRecords(KeyValue[] data) {
        String whereClause = "";
        for (int i = 0; i < data.length; i++) {
            String rawCond = String.valueOf(data[i].getValue());
            String op = extractOperator(rawCond);
            if (i > 0) {
                whereClause = whereClause + " AND ";
            }
            whereClause = whereClause + "`" + data[i].getKey() + "` " + op + " ?";
        }
        String query = "DELETE FROM `" + tableName + "` WHERE " + whereClause;
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            for (int i = 0; i < data.length; i++) {
                String rawCond = String.valueOf(data[i].getValue());
                String valPart = extractValuePart(rawCond);
                setConditionParam(st, i + 1, data[i].getKey(), valPart);
            }
            int rowsDeleted = st.executeUpdate();
            logAction("Deleted multiple from " + tableName + " (" + rowsDeleted + " rows)");
            return rowsDeleted;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return -1;
        }
    }

    // Sorts records by one column using ascd or dscd
    @Override
    public ArrayList<ArrayList<String>> sortRecords(KeyValue[] data) {
        ArrayList<ArrayList<String>> result = new ArrayList<ArrayList<String>>();

        lastErrorMessage = null;

        String dirInput = String.valueOf(data[0].getValue());
        String orderDir = "ASC";
        if (dirInput.equalsIgnoreCase("dscd")) {
            orderDir = "DESC";
        }
        String query = "SELECT * FROM `" + tableName + "` ORDER BY `" + data[0].getKey() + "` " + orderDir;
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            ResultSet rows = st.executeQuery();
            result = readRows(rows);
            logAction("Sorted " + tableName + " by " + data[0].getKey() + " " + orderDir);
        } catch (SQLException ex) {
                lastErrorMessage = ex.getMessage();
                ex.printStackTrace();
        }
        return result;
    }

    // Searches records matching one key-value pair
    @Override
    public ArrayList<ArrayList<String>> searchRecord(KeyValue[] data) {
        ArrayList<ArrayList<String>> result = new ArrayList<ArrayList<String>>();

        lastErrorMessage = null;

        String query = "SELECT * FROM `" + tableName + "` WHERE `" + data[0].getKey() + "` = ?";
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            setParam(st, 1, data[0].getValue());
            ResultSet rows = st.executeQuery();
            result = readRows(rows);
            logAction("Searched " + tableName + " by " + data[0].getKey() + " (" + result.size() + " found)");
        } catch (SQLException ex) {
                lastErrorMessage = ex.getMessage();
                ex.printStackTrace();
        }
        return result;
    }

    // Searches records matching multiple comparison conditions
    @Override
    public ArrayList<ArrayList<String>> searchMultipleRecords(KeyValue[] data) {
        ArrayList<ArrayList<String>> result = new ArrayList<ArrayList<String>>();

        lastErrorMessage = null;

        String whereClause = "";
        for (int i = 0; i < data.length; i++) {
            String rawCond = String.valueOf(data[i].getValue());
            String op = extractOperator(rawCond);
            if (i > 0) {
                whereClause = whereClause + " AND ";
            }
            whereClause = whereClause + "`" + data[i].getKey() + "` " + op + " ?";
        }
        String query = "SELECT * FROM `" + tableName + "` WHERE " + whereClause;
        try (
                Connection con = DriverManager.getConnection(getUrl(), user, password);
                PreparedStatement st = con.prepareStatement(query);
        ) {
            for (int i = 0; i < data.length; i++) {
                String rawCond = String.valueOf(data[i].getValue());
                String valPart = extractValuePart(rawCond);
                setConditionParam(st, i + 1, data[i].getKey(), valPart);
            }
            ResultSet rows = st.executeQuery();
            result = readRows(rows);
            logAction("Searched " + tableName + " with conditions (" + result.size() + " found)");
        } catch (SQLException ex) {
                lastErrorMessage = ex.getMessage();
                ex.printStackTrace();
        }
        return result;
    }
}
