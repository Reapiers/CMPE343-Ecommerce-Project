

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * MySQL veritabanı bağlantısını yöneten yardımcı (utility) sınıf.
 * <p>
 * Uygulama genelinde {@code ecommerce_db} veritabanına güvenli şekilde
 * bağlanmak, bağlantıyı test etmek, kapatmak ve işlem (transaction) hatalarında
 * geri alma (rollback) yapmak için statik metotlar sunar. Bağlantı hatalarında
 * programın çökmesini engeller ve anlaşılır hata mesajları üretir.
 * </p>
 */
public final class Database {

    /**
     * MySQL JDBC bağlantı adresi (UTF-8 ve UTC zaman dilimi parametreleri ile).
     */
    private static final String DB_URL =
            "jdbc:mysql://localhost:3306/ecommerce_db?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";

    /**
     * Veritabanı kullanıcı adı.
     */
    private static final String DB_USER = "myuser";

    /**
     * Veritabanı kullanıcı şifresi.
     */
    private static final String DB_PASSWORD = "1234";

    /**
     * MySQL Connector/J JDBC sürücü sınıf adı.
     */
    private static final String JDBC_DRIVER = "com.mysql.cj.jdbc.Driver";

    /**
     * Yardımcı sınıf olduğu için dışarıdan nesne oluşturulmasını engeller.
     */
    private Database() {
        throw new UnsupportedOperationException("Database is a utility class and cannot be instantiated.");
    }

    /**
     * {@code ecommerce_db} veritabanına yeni bir JDBC bağlantısı açar.
     * <p>
     * Sürücü bulunamazsa veya MySQL bağlantısı kurulamazsa istisna fırlatmaz;
     * kullanıcıya anlaşılır bir hata mesajı yazdırır ve {@code null} döndürür.
     * </p>
     *
     * @return Başarılı bağlantı durumunda {@link Connection} nesnesi;
     *         hata oluşursa {@code null}.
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
     * Veritabanı bağlantısının kurulabilir ve geçerli olup olmadığını test eder.
     *
     * @return Bağlantı başarıyla açılıp doğrulandıysa {@code true}; aksi halde {@code false}.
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
     * Verilen veritabanı bağlantısını güvenli bir şekilde kapatır.
     * <p>
     * Bağlantı {@code null} ise veya zaten kapalıysa işlem yapmaz. Kapatma sırasında
     * hata oluşursa programı sonlandırmadan uyarı mesajı yazdırır.
     * </p>
     *
     * @param connection Kapatılacak {@link Connection} nesnesi.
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
     * Aktif bir veritabanı işlemini (transaction) hata fırlatmadan geri alır (rollback).
     * <p>
     * Özellikle sipariş onaylama (checkout) veya geri alma (undo) işlemlerinde oluşan
     * hatalardan sonra veri bütünlüğünü korumak için kullanılır.
     * </p>
     *
     * @param connection İşlemi geri alınacak {@link Connection} nesnesi.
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
     * Oluşan {@link SQLException} bilgisini analiz ederek kullanıcıya anlaşılır
     * bağlantı hata mesajı yazdırır.
     *
     * @param e Yakalanan SQL istisnası.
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

