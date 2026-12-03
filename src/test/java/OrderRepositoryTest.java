import exception.VanServiceNotFoundException;
import logistics.VanLogistics;
import model.CorporateOrder;
import model.Loader;
import model.PersonalOrder;
import model.VanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import repository.OrderRepository;
import service.impl.EmailNotification;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class OrderRepositoryTest {

    private static final String TEST_JDBC_URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    private OrderRepository repository;
    private VanLogistics vanLogistics;

    @BeforeEach
    void setUp() throws Exception {
        repository = new OrderRepository(TEST_JDBC_URL, "sa", "");
        repository.initDatabase();

        // Очищаем таблицы перед каждым тестом для полной изоляции
        try (Connection conn = DriverManager.getConnection(TEST_JDBC_URL, "sa", "");
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM order_options");
            stmt.execute("DELETE FROM orders");
        }

        vanLogistics = new VanLogistics(new EmailNotification(), repository);
    }

    @Test
    @DisplayName("Полный цикл Save & Load: сохранение PersonalOrder с грузчиками")
    void shouldSaveAndLoadPersonalOrderWithLoaders() throws Exception {
        // Arrange
        String email = "ivan@sky.ru";
        // 500 + 2ч*100 + 3ч*100 = 1000.0
        PersonalOrder originalOrd = PersonalOrder.builder()
                .clientName("Иван Петров")
                .email(email)
                .phone("+7 900 123-45-67")
                .basePrice(500.0)
                .vanType("STANDARD")
                .build();
        originalOrd.addLoader(new Loader("Андрей", 2, 100.0));
        originalOrd.addLoader(new Loader("Арсений", 3, 100.0));

        double expectedPrice = originalOrd.calculateOrderPrice();

        // Act
        vanLogistics.registerVanService(email, originalOrd);
        VanService loadedOrd = repository.findByEmail(email);

        // Assert
        assertNotNull(loadedOrd, "Заказ должен быть найден в БД");
        assertInstanceOf(PersonalOrder.class, loadedOrd, "Тип восстановленного объекта должен быть PersonalOrder");
        assertEquals("Иван Петров", loadedOrd.getClientName());
        assertEquals(email, loadedOrd.getEmail(), "Email клиента должен сохраниться в БД");
        assertEquals("+7 900 123-45-67", loadedOrd.getPhone(), "Телефон клиента должен сохраниться в БД");
        assertEquals(2, loadedOrd.getHiredLoaders().size(), "Должны загрузиться оба грузчика из второй таблицы");
        assertEquals(expectedPrice, loadedOrd.calculateOrderPrice(), 0.01,
                "Расчетная цена после загрузки из БД должна совпадать с исходной");
    }

    @Test
    @DisplayName("Сохранение и загрузка CorporateOrder с учетом количества заказов и грузчиков")
    void shouldSaveAndLoadCorporateOrder() throws Exception {
        // Arrange
        String email = "corp@vector.ru";
        // (400 + 1ч*100) * (1 - 0.1) * 4 заказа = 1800.0
        CorporateOrder corpOrd = CorporateOrder.builder()
                .clientName("ООО Вектор")
                .email(email)
                .phone("+7 900 765-43-21")
                .basePrice(400.0)
                .vanType("BASIC")
                .discountRate(0.1)
                .activeOrders(4)
                .build();
        corpOrd.addLoader(new Loader("Выделенный грузчик", 1, 100.0));

        // Act
        vanLogistics.registerVanService(email, corpOrd);
        VanService loaded = repository.findByEmail(email);

        // Assert
        assertNotNull(loaded);
        assertInstanceOf(CorporateOrder.class, loaded);
        assertEquals(4, ((CorporateOrder) loaded).getActiveOrders());
        assertEquals(1800.0, loaded.calculateOrderPrice(), 0.01);
    }

    @Test
    @DisplayName("Выброс VanServiceNotFoundException при поиске несуществующего email в БД")
    void shouldThrowExceptionWhenEmailNotInDatabase() {
        assertThrows(VanServiceNotFoundException.class, () -> {
            vanLogistics.processPaymentByEmail("missing@sky.ru");
        });
    }
}
