package db;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Date;

// Abstract base class that stores database connection details
public abstract class BaseConnection {
    protected String ip;
    protected int port;
    protected String dbName;
    protected String tableName;
    protected String user;
    protected String password;

    // Default constructor using lab11 settings
    public BaseConnection() {
        this.ip = "localhost";
        this.port = 3306;
        this.dbName = "BMI_DB";
        this.tableName = "students";
        this.user = "root";
        this.password = "java23141";
    }

    // Parametrized constructor
    public BaseConnection(String ip, int port, String dbName, String tableName, String user, String password) {
        this.ip = ip;
        this.port = port;
        this.dbName = dbName;
        this.tableName = tableName;
        this.user = user;
        this.password = password;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getDbName() {
        return dbName;
    }

    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    // JDBC URL for the MySQL server without choosing a database
    public String getServerUrl() {
        return "jdbc:mysql://" + ip + ":" + port + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    // Writes database activity to activity.log
    protected void logAction(String message) {
        try (
                PrintWriter out = new PrintWriter(new FileWriter("activity.log", true));
        ) {
            out.println(new Date() + " - " + message);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    public abstract String getUrl();

    public abstract boolean loadStructure();
}
