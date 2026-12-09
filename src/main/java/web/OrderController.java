package web;

import exception.DuplicateClientException;
import exception.InvalidEmailException;
import exception.InvalidVanException;
import exception.VanServiceNotFoundException;
import io.javalin.http.Context;
import logistics.VanLogistics;
import model.CorporateOrder;
import model.Loader;
import model.PersonalOrder;
import model.VanService;
import web.dto.CreateOrderRequest;
import web.dto.PaymentRequest;

import java.util.Map;

public class OrderController {

    private static final String TYPE_PERSONAL = "PERSONAL";
    private static final String TYPE_CORPORATE = "CORPORATE";

    private final VanLogistics vanLogistics;

    public OrderController(VanLogistics vanLogistics) {
        this.vanLogistics = vanLogistics;
    }

    // GET /api/orders
    public void getAll(Context ctx) {
        ctx.status(200).json(vanLogistics.getAllVanServices());
    }

    // GET /api/orders/vip?min=1000
    public void getVip(Context ctx) {
        String minParam = ctx.queryParam("min");
        double minPrice = 1000.0;
        if (minParam != null && !minParam.isBlank()) {
            try {
                minPrice = Double.parseDouble(minParam);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Параметр 'min' должен быть числом");
            }
        }
        ctx.status(200).json(vanLogistics.findVipClients(minPrice));
    }

    // POST /api/orders
    // Исключения не глотаем: их перехватывает app.exception(...) в VanServiceWebApp
    // и отдаёт корректный код ответа (400 / 404 / 409 / 500).
    public void create(Context ctx) throws InvalidVanException, InvalidEmailException, DuplicateClientException {
        CreateOrderRequest req = ctx.bodyAsClass(CreateOrderRequest.class);

        if (req.getEmail() == null || req.getEmail().isBlank()) {
            throw new InvalidVanException("Поле 'email' обязательно для заполнения");
        }
        if (req.getVanType() == null || req.getVanType().isBlank()) {
            throw new InvalidVanException("Поле 'vanType' обязательно для заполнения");
        }

        // ВАЖНО: в конструктор базового класса передаём именно vanType (тип машины),
        // а не type (PERSONAL/CORPORATE) — иначе в БД уезжает "CORPORATE" вместо "BIG".
        VanService ord;
        if (TYPE_CORPORATE.equalsIgnoreCase(req.getType())) {
            ord = new CorporateOrder(
                    req.getClientName(),
                    req.getEmail(),
                    req.getPhone(),
                    req.getBasePrice(),
                    req.getVanType(),
                    req.getDiscountRate(),
                    req.getLicensesCount()
            );
        } else if (TYPE_PERSONAL.equalsIgnoreCase(req.getType())) {
            ord = new PersonalOrder(
                    req.getClientName(),
                    req.getEmail(),
                    req.getPhone(),
                    req.getBasePrice(),
                    req.getVanType()
            );
        } else {
            throw new InvalidVanException("Неизвестный тип заказа: " + req.getType() + ". Ожидается PERSONAL или CORPORATE");
        }

        if (req.getLoaders() != null) {
            for (Loader loader : req.getLoaders()) {
                ord.addLoader(loader);
            }
        }

        vanLogistics.registerVanService(req.getEmail(), ord);

        ctx.status(201).json(Map.of(
                "message", "Подписка успешно зарегистрирована",
                "email", req.getEmail(),
                "totalPrice", ord.calculateOrderPrice()
        ));
    }

    // POST /api/vanLogistics/pay
    public void pay(Context ctx) throws VanServiceNotFoundException {
        PaymentRequest req = ctx.bodyAsClass(PaymentRequest.class);

        if (req.getEmail() == null || req.getEmail().isBlank()) {
            throw new IllegalArgumentException("Укажите 'email' для проведения оплаты");
        }

        // processPaymentByEmail сам бросит VanServiceNotFoundException (-> 404),
        // а сумму списания вернёт через getLastChargedAmount().
        vanLogistics.processPaymentByEmail(req.getEmail());

        ctx.status(200).json(Map.of(
                "status", "PAID",
                "message", "Оплата для " + req.getEmail() + " успешно проведена",
                "chargedAmount", vanLogistics.getLastChargedAmount()
        ));
    }
}
