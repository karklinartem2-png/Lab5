import exception.DuplicateClientException;
import exception.InvalidEmailException;
import exception.InvalidVanException;
import exception.VanServiceNotFoundException;
import model.*;
import net.datafaker.Faker;
import repository.OrderRepository;
import service.ConsoleNotificationService;
import service.NotificationService;
import logistics.*;
import service.impl.EmailNotification;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Main {
    // Файловая база H2: данные сохранятся на диске после остановки программы
    private static final String JDBC_URL = "jdbc:h2:./data/vanservice_db";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    public static void main(String[] args) {


        // 1. Инициализируем репозиторий и создаем таблицы
        OrderRepository repository = new OrderRepository(JDBC_URL, DB_USER, DB_PASSWORD);
        repository.initDatabase();

        NotificationService emailService = new EmailNotification();
        VanLogistics vanLogistics = new VanLogistics(emailService, repository);

        // 2. ПЕРВЫЙ ЗАПУСК: Генерируем 30 пользователей в БД.
        // ВТОРОЙ ЗАПУСК: Закомментируйте строчку ниже, чтобы доказать чтение из файла БД!
        if (vanLogistics.getTotalOrdersCount() == 0) {
            generateTestUsers(vanLogistics, 30);
        } else {
            System.out.println("[Система] Данные успешно загружены из существующего файла БД H2.");
        }

        // 3. Читаем аналитику из БД через Stream API
        System.out.println("\n=== СТАТИСТИКА ИЗ БАЗЫ ДАННЫХ H2 ===");
        System.out.println("Всего заказов в БД: " + vanLogistics.getTotalOrdersCount());
        System.out.println("Общая прогнозируемая выручка: " + vanLogistics.calculateTotalRevenue() + " руб.");
        System.out.println("Количество грузовиков типа BIG: " + vanLogistics.countByVan("BIG"));

        List<VanService> vipClients = vanLogistics.findVipClients(1000.0);
        System.out.println("VIP-клиентов (чек > 1000 руб.): " + vipClients.size());
        vipClients.stream()
                .limit(5)
                .forEach(ord -> System.out.printf("  * %s | %s | %s | %s — %.2f руб. (грузчиков: %d)%n",
                        ord.getClientName(), ord.getEmail(), ord.getPhone(), ord.getVanType(),
                        ord.calculateOrderPrice(), ord.getHiredLoaders().size()));

        // 4. Проверка обработки исключения при поиске в БД
        System.out.println("\n=== ПРОВЕРКА ПОИСКА НЕСУЩЕСТВУЮЩЕГО КЛИЕНТА ===");
        try {
            vanLogistics.processPaymentByEmail("unknown_client@van.ru");
        } catch (VanServiceNotFoundException e) {
            System.out.println("[Перехвачено исключение]: " + e.getMessage());
        }

        // 5. Вывод всех записей из базы данных для визуальной проверки
        System.out.println("\n=== ПОЛНЫЙ СПИСОК ПОДПИСОК В БД H2 ===");
        repository.findAll().forEach(ord -> System.out.printf("Имя: %s | Email: %s | Телефон: %s | Тип грузовика: %s%n",
                ord.getClientName(), ord.getEmail(), ord.getPhone(), ord.getVanType()));


    }

    private static void generateTestUsers(VanLogistics vanLogistics, int count) {
        Faker faker = new Faker(new Locale("ru"));
        String[] plans = {"SMALL", "AVERAGE", "BIG"};
        String[] availableOptions = {"Арсений", "Игнат", "Макар", "Моисей"};

        for (int i = 0; i < count; i++) {
            String email = "user_" + i + "_" + faker.internet().emailAddress();
            String plan = plans[faker.random().nextInt(plans.length)];
            double basePrice = faker.number().randomDouble(2, 200, 600);
            String phone = faker.phoneNumber().phoneNumber();

            VanService ord;
            if (i % 5 == 0) {
                ord = CorporateOrder.builder()
                        .clientName(faker.company().name())
                        .email(email)
                        .phone(phone)
                        .basePrice(basePrice)
                        .vanType(plan)
                        .activeOrders(faker.number().numberBetween(2, 10))
                        .build();
            } else {
                ord = PersonalOrder.builder()
                        .clientName(faker.name().fullName())
                        .email(email)
                        .phone(phone)
                        .basePrice(basePrice)
                        .vanType(plan)
                        .build();

                int optionsCount = faker.number().numberBetween(1, 3);
                for (int j = 0; j < optionsCount; j++) {
                    ord.addLoader(new Loader(
                            availableOptions[faker.random().nextInt(availableOptions.length)],
                            faker.number().numberBetween(1, 10),
                            faker.number().numberBetween(100,600)
                    ));
                }
            }

            try {
                vanLogistics.registerVanService(email, ord);
            }
            catch (InvalidEmailException e){
                System.out.println("[Перехвачено исключение]: " + e.getMessage());
            }
            catch (DuplicateClientException e){
                System.out.println("[Перехвачено исключение]: " + e.getMessage());
            }
        }
        System.out.println("[Система] Сгенерировано и сохранено в БД клиентов: " + count);
    }
}