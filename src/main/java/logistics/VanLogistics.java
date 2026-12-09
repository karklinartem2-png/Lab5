package logistics;

import exception.DuplicateClientException;
import exception.InvalidEmailException;
import exception.InvalidVanException;
import exception.VanServiceNotFoundException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import model.VanService;
import repository.OrderRepository;
import service.NotificationService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class VanLogistics {
    @Getter
    private final NotificationService notificationService;
    private final OrderRepository repository;
    private final java.util.concurrent.ExecutorService notificationExecutor =
            java.util.concurrent.Executors.newFixedThreadPool(3);


    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[А-Яа-яA-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public void registerVanService(String email, VanService serv) throws InvalidEmailException, DuplicateClientException{
        validateEmail(email);
        if (repository.findByEmail(email) != null) {
            throw new DuplicateClientException("Клиент с email " + email + " уже зарегистрирован!");
        }
        repository.save(email, serv);
    }

    /** Списанная сумма последней успешной оплаты (нужна REST-слою для поля chargedAmount). */
    @Getter
    private double lastChargedAmount;

    public void processPaymentByEmail(String email) throws VanServiceNotFoundException {
        VanService serv = repository.findByEmail(email);

        if (serv == null) {
            lastChargedAmount = 0;
            throw new VanServiceNotFoundException("Клиент с email " + email + " не зарегистрирован!");
        }

        double finalPrice = serv.calculateOrderPrice();
        lastChargedAmount = finalPrice;

        serv.setPaid(true);
        repository.save(email, serv);

        String message = String.format("Уважаемый %s, списание за заказ прошло успешно. Итоговая сумма: %.2f руб.",
                serv.getClientName(), finalPrice);

        java.util.concurrent.CompletableFuture.runAsync(
                () ->
                        notificationService.sendNotification(message, email), notificationExecutor);
    }

    public List<VanService> getAllVanServices() {
        return repository.findAll();
    }

    public List<VanService> findVipClients(double minAmount) {
        return repository.findAll().stream()
                .filter(serv -> serv.calculateOrderPrice() > minAmount)
                .toList();
    }

    public VanService getOrderByEmail(String email){
        return repository.findByEmail(email);
    }

    public double calculateTotalRevenue() {
        double total = repository.findAll().stream()
                .mapToDouble(VanService::calculateOrderPrice)
                .sum();
        return Math.round(total * 100.0) / 100.0;
    }

    public long countByVan(String vanType) {
        return repository.findAll().stream()
                .filter(serv -> serv.getVanType().equalsIgnoreCase(vanType))
                .count();
    }

    public Map<String, List<VanService>> groupByPlan() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(VanService::getVanType));
    }

    private void validateEmail(String email) throws InvalidEmailException {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmailException("Некорректный формат email: " + email);
        }
    }

    public int getTotalOrdersCount() {
        return repository.findAll().size();
    }
}