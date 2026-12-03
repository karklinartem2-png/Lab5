package model;

import lombok.Builder;
import lombok.experimental.SuperBuilder;

@SuperBuilder
public class PersonalOrder extends VanService {

    public PersonalOrder(String clientName, String email, String phone, double basePrice, String vanType){
        super(clientName, email, phone, basePrice, vanType);
    }

    @Override
    public double calculateOrderPrice() {
        double totalPrice = getBasePrice();
        for (Loader loader: getHiredLoaders()) {
            totalPrice += loader.getTotalPrice();
        }
        return totalPrice;
    }
}
