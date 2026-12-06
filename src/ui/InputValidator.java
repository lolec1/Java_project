package ui;

import db.DBSystem;
import model.ValidationException;
import java.util.ArrayList;

// Validates and converts user input before database calls
public class InputValidator {
    public static boolean isIntType(String colType) {
        return colType.contains("int");
    }

    public static boolean isDoubleType(String colType) {
        return colType.contains("double") || colType.contains("float") || colType.contains("decimal") || colType.contains("numeric") || colType.contains("real");
    }

    public static int getVarcharMaxLen(String colType) {
        if (colType.startsWith("varchar(") || colType.startsWith("char(")) {
            int start = colType.indexOf('(');
            int end = colType.indexOf(')');
            if (start >= 0 && end > start + 1) {
                try {
                    return Integer.parseInt(colType.substring(start + 1, end));
                } catch (NumberFormatException ex) {
                    return -1;
                }
            }
        }
        return -1;
    }

    public static String findColumnType(DBSystem db, String colName) {
        ArrayList<String> names = db.getColumnNames();
        ArrayList<String> types = db.getColumnTypes();
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i).equals(colName)) {
                return types.get(i);
            }
        }
        return "";
    }

    // Checks that port is a valid TCP port number
    public static int validatePort(String portStr) throws ValidationException {
        try {
            int port = Integer.parseInt(portStr.trim());
            if (port < 1 || port > 65535) {
                throw new ValidationException("Port must be between 1 and 65535.");
            }
            return port;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Port must be a valid integer.");
        }
    }

    public static void validateRequired(String text, String label) throws ValidationException {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException(label + " cannot be empty.");
        }
    }

    // Validates value against SQL column type and converts it
    public static Object validateAndConvert(String rawText, String colName, String colType) throws ValidationException {
        String text = rawText.trim();
        if (isIntType(colType)) {
            try {
                int v = Integer.parseInt(text);
                if (colName.equalsIgnoreCase("id") && v < 0) {
                    throw new ValidationException("ID cannot be negative.");
                }
                return v;
            } catch (NumberFormatException ex) {
                throw new ValidationException("Field '" + colName + "' must be an integer.");
            }
        } else if (isDoubleType(colType)) {
            try {
                double d = Double.parseDouble(text);
                if (Double.isNaN(d) || Double.isInfinite(d)) {
                    throw new ValidationException("Field '" + colName + "' must be a valid number.");
                }
                return d;
            } catch (NumberFormatException ex) {
                throw new ValidationException("Field '" + colName + "' must be a number.");
            }
        } else {
            int maxLen = getVarcharMaxLen(colType);
            if (maxLen > 0 && rawText.length() > maxLen) {
                throw new ValidationException("Field '" + colName + "' is too long (max " + maxLen + ").");
            }
            return rawText;
        }
    }

    private static boolean startsWithOperator(String text) {
        String s = text.trim();
        return s.startsWith(">=") || s.startsWith("<=") || s.startsWith("!=") || s.startsWith("<>") || s.startsWith(">") || s.startsWith("<") || s.startsWith("=");
    }

    private static String splitOperator(String text) {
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

    private static String splitValuePart(String text) {
        String s = text.trim();
        if (s.startsWith(">=") || s.startsWith("<=") || s.startsWith("!=") || s.startsWith("<>")) {
            return s.substring(2).trim();
        } else if (s.startsWith(">") || s.startsWith("<") || s.startsWith("=")) {
            return s.substring(1).trim();
        }
        return s;
    }

    // Parses and validates a condition like <18 or >182
    public static String validateAndFormatCondition(String rawText, String chosenOp, String colName, String colType) throws ValidationException {
        String trimmed = rawText.trim();
        String op;
        String valPart;
        if (startsWithOperator(trimmed)) {
            op = splitOperator(trimmed);
            valPart = splitValuePart(trimmed);
        } else {
            op = chosenOp;
            valPart = trimmed;
        }

        if (valPart.isEmpty()) {
            throw new ValidationException("Missing value after operator for '" + colName + "'.");
        }
        if (valPart.startsWith("<") || valPart.startsWith(">") || valPart.startsWith("=") || valPart.startsWith("!")) {
            throw new ValidationException("Invalid operator syntax for '" + colName + "'.");
        }

        validateAndConvert(valPart, colName, colType);
        return op + valPart.trim();
    }
}
