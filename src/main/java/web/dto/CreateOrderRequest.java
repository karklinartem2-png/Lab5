package web.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import model.Loader;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class CreateOrderRequest {
    private String email;
    private String phone;
    private String clientName;
    private String type; // "USER, CORPORATE"
    private String vanType;
    private double basePrice;
    private double discountRate = 0;
    private int licensesCount = 1;
    private List<Loader> loaders = new ArrayList<>();
}
