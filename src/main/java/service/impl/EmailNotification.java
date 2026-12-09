package service.impl;
import service.NotificationService;

public class EmailNotification implements NotificationService {
    @Override
    public void sendNotification(String message, String recipient) {
        System.out.println("[" + Thread.currentThread().getName() + "] Начинаем отправку чека...");
        try {
            Thread.sleep(2000); // Имитация долгой сетевой отправки (2 секунды)
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("[" + Thread.currentThread().getName() + "] Чек успешно отправлен!");

    }
}
