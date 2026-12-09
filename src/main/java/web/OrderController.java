package web;

import exception.DuplicateClientException;
import exception.InvalidEmailException;
import exception.VanServiceNotFoundException;
import logistics.VanLogistics;
import exception.InvalidVanException;
import io.javalin.http.Context;
import model.CorporateOrder;
import model.Loader;
import model.VanService;
import model.PersonalOrder;
import web.dto.CreateOrderRequest;
import web.dto.PaymentRequest;

import java.util.Map;

public class OrderController {

    private final VanLogistics vanLogistics;

    public OrderController(VanLogistics vanLogistics) {
        this.vanLogistics = vanLogistics;
    }

    public void getAll(Context ctx) {
        ctx.status(200).json(vanLogistics.getAllVanServices());
    }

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

    public void create(Context ctx) {
        CreateOrderRequest req = ctx.bodyAsClass(CreateOrderRequest.class);

        if (req.getEmail() == null || req.getEmail().isBlank()) {
            throw new InvalidVanException("Поле 'email' обязательно для заполнения");
        }

        VanService ord;
        if ("CORPORATE".equalsIgnoreCase(req.getType())) {
            ord = new CorporateOrder(
                    req.getClientName(),
                    req.getEmail(),
                    req.getPhone(),
                    req.getBasePrice(),
                    req.getType(),
                    req.getDiscountRate(),
                    req.getLicensesCount()
            );
        } else if ("PERSONAL".equalsIgnoreCase(req.getType())) {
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

        try{
            vanLogistics.registerVanService(req.getEmail(), ord);
        }
        catch (InvalidEmailException e){
            //возможно надо будет обработать
        }
        catch (DuplicateClientException e){
            //возможно надо будет обработать
        }

        ctx.status(201).json(Map.of(
                "message", "Подписка успешно зарегистрирована",
                "email", req.getEmail(),
                "totalPrice", ord.calculateOrderPrice()
        ));
    }

    // POST /api/billing/pay
    public void pay(Context ctx) {
        PaymentRequest req = ctx.bodyAsClass(PaymentRequest.class);

        if (req.getEmail() == null || req.getEmail().isBlank()) {
            throw new IllegalArgumentException("Укажите 'email' для проведения оплаты");
        }

        // Находим подписку через Billing, чтобы узнать списанную сумму
        VanService ord = vanLogistics.getOrderByEmail(req.getEmail());
        double amount = ord.calculateOrderPrice();

        try{
            vanLogistics.processPaymentByEmail(req.getEmail());
        }
        catch (VanServiceNotFoundException e){
            //возможно надо будет обработать
        }

        ctx.status(200).json(Map.of(
                "status", "PAID",
                "message", "Оплата для " + req.getEmail() + " успешно проведена",
                "chargedAmount", amount
        ));
    }
}
