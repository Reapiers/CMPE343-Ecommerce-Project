

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * MySQL veritabanı bağlantısını yöneten yardımcı (utility) sınıf.
 * <p>
 * Uygulama genelinde {@code ecommerce_db} veritabanına güvenli şekilde
 * bağlanmak, bağlantıyı test etmek, kapatmak ve işlem (transaction) hatalarında
 * geri alma (rollback) yapmak için statik metotlar sunar. Bağlantı hatalarında
 * programın çökmesini engeller ve anlaşılır Türkçe hata mesajları üretir.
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
        throw new UnsupportedOperationException("Database yardımcı sınıfından nesne türetilemez.");
    }

    /**
     * {@code ecommerce_db} veritabanına yeni bir JDBC bağlantısı açar.
     * <p>
     * Sürücü bulunamazsa veya MySQL bağlantısı kurulamazsa istisna fırlatmaz;
     * kullanıcıya anlaşılır bir Türkçe hata mesajı yazdırır ve {@code null} döndürür.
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
            System.err.println("[VERİTABANI HATASI] MySQL JDBC sürücüsü (mysql-connector-j) bulunamadı.");
            System.err.println("Lütfen MySQL Connector/J .jar dosyasının sınıf yoluna (classpath) eklendiğinden emin olun.");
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
     * hata oluşursa programı sonlandırmadan Türkçe uyarı mesajı yazdırır.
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
            System.err.println("[VERİTABANI UYARISI] Veritabanı bağlantısı kapatılırken bir hata oluştu: "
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
            System.err.println("[VERİTABANI UYARISI] İşlem geri alınırken (rollback) hata oluştu: "
                    + e.getMessage());
        }
    }

    /**
     * Oluşan {@link SQLException} bilgisini analiz ederek kullanıcıya anlaşılır
     * Türkçe bağlantı hata mesajı yazdırır.
     *
     * @param e Yakalanan SQL istisnası.
     */
    private static void printConnectionError(SQLException e) {
        int errorCode = e.getErrorCode();
        String sqlState = e.getSQLState();

        if (errorCode == 1045) {
            System.err.println("[VERİTABANI HATASI] Kimlik doğrulama başarısız (Hata Kodu: 1045).");
            System.err.println("Lütfen MySQL'de 'myuser'@'localhost' kullanıcısının ve şifresinin ('1234') tanımlı olduğunu kontrol edin.");
        } else if (errorCode == 1049) {
            System.err.println("[VERİTABANI HATASI] 'ecommerce_db' veritabanı bulunamadı (Hata Kodu: 1049).");
            System.err.println("Lütfen önce sql/schema.sql dosyasını MySQL üzerinde çalıştırarak veritabanını ve tabloları oluşturun.");
        } else if ("08S01".equals(sqlState) || "08001".equals(sqlState)) {
            System.err.println("[VERİTABANI HATASI] MySQL sunucusuna ulaşılamıyor (localhost:3306).");
            System.err.println("Lütfen MySQL servisinin çalıştığından ve 3306 portunun açık olduğundan emin olun.");
        } else {
            System.err.println("[VERİTABANI HATASI] Veritabanına bağlanırken beklenmeyen bir hata oluştu.");
            System.err.println("Detay: " + e.getMessage() + " (SQLState: " + sqlState + ", Kod: " + errorCode + ")");
        }
    }
}

