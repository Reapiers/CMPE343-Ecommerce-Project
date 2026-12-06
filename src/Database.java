import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Utility class that manages MySQL database connections.
 * <p>
 * Provides static methods across the application to securely connect to the
 * {@code ecommerce_db} database, test connectivity, close connections, and perform
 * transaction rollbacks on errors. Prevents application crashes on connection
 * failures and prints clear diagnostic error messages.
 * </p>
 *
 * @author Berkay Kutlu
 * @author Efe Deniz Işıkören
 */
public final class Database {

    /**
     * MySQL JDBC connection URL configured with UTF-8 encoding and UTC timezone.
     */
    private static final String DB_URL =
            "jdbc:mysql://localhost:3306/ecommerce_db?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";

    /**
     * Database username.
     */
    private static final String DB_USER = "myuser";

    /**
     * Database password.
     */
    private static final String DB_PASSWORD = "1234";

    /**
     * MySQL Connector/J JDBC driver class name.
     */
    private static final String JDBC_DRIVER = "com.mysql.cj.jdbc.Driver";

    /**
     * Private constructor to prevent instantiation of this utility class.
     * <p>Author: Berkay Kutlu</p>
     */
    private Database() {
        throw new UnsupportedOperationException("Database is a utility class and cannot be instantiated.");
    }

    /**
     * Opens a new JDBC connection to the {@code ecommerce_db} database.
     * <p>
     * Does not throw an exception if the driver is missing or the MySQL connection
     * fails; instead prints an informative error message and returns {@code null}.
     * </p>
     * <p>Author: Berkay Kutlu</p>
     *
     * @return A {@link Connection} instance on success, or {@code null} on failure.
     */
    public static Connection getConnection() {
        try {
            Class.forName(JDBC_DRIVER);
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (ClassNotFoundException e) {
            System.err.println("[DATABASE ERROR] MySQL JDBC driver (mysql-connector-j) was not found.");
            System.err.println("Please ensure the MySQL Connector/J .jar file is added to the classpath.");
            return null;
        } catch (SQLException e) {
            printConnectionError(e);
            return null;
        }
    }

    /**
     * Tests whether a valid database connection can be established.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return {@code true} if the connection opens and passes validation; {@code false} otherwise.
     */
    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection != null && connection.isValid(3);
        } catch (SQLException e) {
            printConnectionError(e);
            return false;
        }
    }

    /**
     * Safely closes the given database connection.
     * <p>
     * Performs no action if the connection is {@code null} or already closed. Logs a
     * warning message without terminating the program if closing fails.
     * </p>
     * <p>Author: Berkay Kutlu</p>
     *
     * @param connection The {@link Connection} instance to close.
     */
    public static void closeConnection(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE WARNING] An error occurred while closing the database connection: "
                    + e.getMessage());
        }
    }

    /**
     * Quietly rolls back an active database transaction without throwing an exception.
     * <p>
     * Used after errors during multi-step operations such as checkout or undo to
     * preserve data integrity.
     * </p>
     * <p>Author: Berkay Kutlu</p>
     *
     * @param connection The {@link Connection} whose transaction will be rolled back.
     */
    public static void rollbackQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed() && !connection.getAutoCommit()) {
                connection.rollback();
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE WARNING] An error occurred during transaction rollback: "
                    + e.getMessage());
        }
    }

    /**
     * Analyzes a {@link SQLException} and prints a clear, user-friendly connection error message.
     * <p>Author: Berkay Kutlu | Updated by: Efe Deniz Işıkören</p>
     *
     * @param e The caught SQL exception.
     */
    private static void printConnectionError(SQLException e) {
        int errorCode = e.getErrorCode();
        String sqlState = e.getSQLState();

        if (errorCode == 1045) {
            System.err.println("[DATABASE ERROR] Authentication failed (Error Code: 1045).");
            System.err.println("Please verify that 'myuser'@'localhost' with password '1234' exists in MySQL.");
        } else if (errorCode == 1049) {
            System.err.println("[DATABASE ERROR] Database 'ecommerce_db' was not found (Error Code: 1049).");
            System.err.println("Please run schema.sql in MySQL first to create the database and tables.");
        } else if ("08S01".equals(sqlState) || "08001".equals(sqlState)) {
            System.err.println("[DATABASE ERROR] Unable to reach the MySQL server (localhost:3306).");
            System.err.println("Please make sure the MySQL service is running and port 3306 is accessible.");
        } else {
            System.err.println("[DATABASE ERROR] An unexpected error occurred while connecting to the database.");
            System.err.println("Details: " + e.getMessage() + " (SQLState: " + sqlState + ", Code: " + errorCode + ")");
        }
    }
}
