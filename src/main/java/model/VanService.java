package model;

import exception.InvalidVanException;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@SuperBuilder
public abstract class VanService {

    @Getter
    private final String clientName;
    @Getter
    private final String email;
    @Getter
    private final String phone;
    @Getter
    private final double basePrice;
    @Getter
    private final List<Loader> hiredLoaders = new ArrayList<>();
    @Getter
    private final String vanType;
    @Getter
    @Setter
    private boolean paid = false;

    private static final Pattern EMPTY_PATTERN = Pattern.compile("^\\s*$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[78]?[\\s-]?\\(?\\d{3}\\)?[\\s-]?\\d{3}[\\s-]?\\d{2}[\\s-]?\\d{2}$");

    public VanService(String clientName, String email, String phone, double basePrice, String vanType){
        this.clientName = clientName;
        this.email = email;
        this.phone = phone;
        this.vanType = vanType;
        if(basePrice <= 0){
            throw new InvalidVanException("[Система] ВНИМАНИЕ: попытка присвоить недопустимое значение. Передано basePrice = " + basePrice);
        }
        if(clientName == null || EMPTY_PATTERN.matcher(clientName).matches()){
            throw new InvalidVanException("[Система] ВНИМАНИЕ: попытка пустое имя клиента");
        }
        if(phone == null || !PHONE_PATTERN.matcher(phone).matches()){
            throw new InvalidVanException("[Система] ВНИМАНИЕ: некорректный номер телефона: " + phone);
        }
        this.basePrice = basePrice;
    }

    public void addLoader(Loader loader) {
        if (loader == null) {
            throw new IllegalArgumentException("Объъект грузчика равен null!");
        }
        this.hiredLoaders.add(loader);
    }

    public abstract double calculateOrderPrice();
}