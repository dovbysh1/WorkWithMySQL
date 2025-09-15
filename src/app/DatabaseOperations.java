package app;

import java.sql.*;

public class DatabaseOperations {
    private static final String URL = "jdbc:mysql://localhost:3306/";
    private static final String DATABASE_NAME = "sales_database";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "password"; // Замініть на ваш пароль

    public static void main(String[] args) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            executeDatabaseOperations();

        } catch (SQLException e) {
            System.out.println("SQL Помилка: " + e.getMessage());
            e.printStackTrace();
        } catch (ClassNotFoundException e) {
            System.out.println("Драйвер JDBC не знайдено: " + e.getMessage());
        }
    }

    private static void executeDatabaseOperations() throws SQLException {
        createDatabase();

        createSalesTable();

        insertSalesData();

        System.out.println("=== 4. ВСІ ЗАПИСИ З ТАБЛИЦІ SALES ===");
        selectAllSales();

        System.out.println("\n=== 5. ПЕРШІ 2 ЗАПИСИ (LIMIT 2) ===");
        selectWithLimit(2);

        System.out.println("\n=== 6. ЗАГАЛЬНА ВАРТІСТЬ ВСІХ ПРОДУКТІВ ===");
        calculateTotalValue();

        System.out.println("\n=== 7. ГРУПУВАННЯ ДАНИХ ЗА ПРОДУКТОМ ===");
        groupByProduct();

        System.out.println("\n✓ Всі операції успішно виконані!");
    }

    private static Connection getConnection(boolean useDatabase) throws SQLException {
        String connectionUrl = useDatabase ? URL + DATABASE_NAME : URL;
        return DriverManager.getConnection(connectionUrl, USERNAME, PASSWORD);
    }

    private static void createDatabase() throws SQLException {
        try (Connection conn = getConnection(false);
             Statement stmt = conn.createStatement()) {

            String sql = "CREATE DATABASE IF NOT EXISTS " + DATABASE_NAME;
            stmt.executeUpdate(sql);
            System.out.println("✓ 1. Базу даних '" + DATABASE_NAME + "' створено/перевірено");
        }
    }

    private static void createSalesTable() throws SQLException {
        try (Connection conn = getConnection(true);
             Statement stmt = conn.createStatement()) {

            String sql = "CREATE TABLE IF NOT EXISTS sales (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "product VARCHAR(50) NOT NULL, " +
                    "price DECIMAL(10, 2) NOT NULL, " +
                    "quantity INT NOT NULL" +
                    ")";

            stmt.executeUpdate(sql);
            System.out.println("✓ 2. Таблицю 'sales' створено/перевірено");
        }
    }

    private static void insertSalesData() throws SQLException {
        try (Connection conn = getConnection(true)) {

            if (!isTableEmpty(conn, "sales")) {
                System.out.println("✓ 3. Дані вже існують, пропускаємо вставку");
                return;
            }

            String sql = "INSERT INTO sales (product, price, quantity) VALUES (?, ?, ?)";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                insertSale(pstmt, "Laptop", 1000.00, 5);
                insertSale(pstmt, "Phone", 700.00, 3);
                insertSale(pstmt, "Tablet", 500.00, 2);
                insertSale(pstmt, "Printer", 300.00, 4);

                System.out.println("✓ 3. Дані успішно додані до таблиці sales");
            }
        }
    }

    private static void insertSale(PreparedStatement pstmt, String product, double price, int quantity)
            throws SQLException {
        pstmt.setString(1, product);
        pstmt.setDouble(2, price);
        pstmt.setInt(3, quantity);
        pstmt.executeUpdate();
    }

    private static boolean isTableEmpty(Connection conn, String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static void selectAllSales() throws SQLException {
        try (Connection conn = getConnection(true);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM sales ORDER BY id")) {

            printSalesResultSet(rs);
        }
    }

    private static void selectWithLimit(int limit) throws SQLException {
        try (Connection conn = getConnection(true);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM sales ORDER BY id LIMIT " + limit)) {

            printSalesResultSet(rs);
        }
    }

    private static void calculateTotalValue() throws SQLException {
        try (Connection conn = getConnection(true);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT SUM(price * quantity) as total_value FROM sales")) {

            if (rs.next()) {
                double totalValue = rs.getDouble("total_value");
                System.out.printf("Загальна вартість: $%.2f%n", totalValue);
            }
        }
    }

    private static void groupByProduct() throws SQLException {
        try (Connection conn = getConnection(true);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT product, " +
                             "SUM(quantity) as total_quantity, " +
                             "AVG(price) as average_price, " +
                             "SUM(price * quantity) as total_value " +
                             "FROM sales " +
                             "GROUP BY product " +
                             "ORDER BY product")) {

            System.out.printf("%-10s %-15s %-15s %-15s%n",
                    "Product", "Total Quantity", "Average Price", "Total Value");
            System.out.println("------------------------------------------------------------");

            while (rs.next()) {
                String product = rs.getString("product");
                int totalQuantity = rs.getInt("total_quantity");
                double averagePrice = rs.getDouble("average_price");
                double totalValue = rs.getDouble("total_value");

                System.out.printf("%-10s %-15d $%-14.2f $%-14.2f%n",
                        product, totalQuantity, averagePrice, totalValue);
            }
        }
    }

    private static void printSalesResultSet(ResultSet rs) throws SQLException {
        System.out.printf("%-3s %-10s %-10s %-10s %-15s%n",
                "ID", "Product", "Price", "Quantity", "Total Value");
        System.out.println("--------------------------------------------------");

        while (rs.next()) {
            int id = rs.getInt("id");
            String product = rs.getString("product");
            double price = rs.getDouble("price");
            int quantity = rs.getInt("quantity");
            double totalValue = price * quantity;

            System.out.printf("%-3d %-10s $%-9.2f %-10d $%-14.2f%n",
                    id, product, price, quantity, totalValue);
        }
    }
}
