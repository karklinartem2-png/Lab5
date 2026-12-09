import exception.DataAccessException;
import exception.DuplicateClientException;
import exception.InvalidEmailException;
import exception.InvalidVanException;
import exception.VanServiceNotFoundException;
import io.javalin.Javalin;
import logistics.VanLogistics;
import repository.OrderRepository;
import web.OrderController;

import java.util.Map;

public class VanServiceWebApp {

    private static final String JDBC_URL = "jdbc:h2:./data/vanservice_db";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    public static void main(String[] args) {
        // 1. Инициализация слоев БД и бизнес-логики
        OrderRepository repository = new OrderRepository(JDBC_URL, DB_USER, DB_PASSWORD);
        repository.initDatabase();
        VanLogistics vanLogistics = new VanLogistics(new service.impl.EmailNotification(), repository);

        OrderController controller = new OrderController(vanLogistics);

        // 2. Запуск веб-сервера Javalin на порту 8080
        Javalin app = Javalin.create(config -> {
            config.http.defaultContentType = "application/json; charset=utf-8";
            config.showJavalinBanner = false;
        });

        // 3. Регистрация маршрутов (эндпоинтов)
        app.get("/api/orders", controller::getAll);
        app.get("/api/orders/vip", controller::getVip);
        app.post("/api/orders", controller::create);
        app.post("/api/vanLogistics/pay", controller::pay);

        // 4. Глобальная обработка исключений (Exception Mapping)
        app.exception(InvalidVanException.class, (e, ctx) -> {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        });

        app.exception(IllegalArgumentException.class, (e, ctx) -> {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        });

        app.exception(InvalidEmailException.class, (e, ctx) -> {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        });

        app.exception(DuplicateClientException.class, (e, ctx) -> {
            ctx.status(409).json(Map.of("error", e.getMessage()));
        });

        app.exception(VanServiceNotFoundException.class, (e, ctx) -> {
            ctx.status(404).json(Map.of("error", e.getMessage()));
        });

        app.exception(DataAccessException.class, (e, ctx) -> {
            ctx.status(500).json(Map.of("error", "Ошибка базы данных: " + e.getMessage()));
        });

        app.exception(Exception.class, (e, ctx) -> {
            ctx.status(500).json(Map.of("error", "Внутренняя ошибка сервера: " + e.getMessage()));
        });

        app.start(8080);
        System.out.println("VanService REST API запущен: http://localhost:8080/api/orders");
        System.out.println("  GET  /api/orders                 — список всех заказов");
        System.out.println("  GET  /api/orders/vip?min=1000    — VIP-клиенты");
        System.out.println("  POST /api/orders                 — создание заказа");
        System.out.println("  POST /api/vanLogistics/pay       — оплата заказа");
    }
}
