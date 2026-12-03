package ui;

import exception.DataAccessException;
import exception.DuplicateClientException;
import exception.InvalidEmailException;
import exception.InvalidVanException;
import exception.VanServiceNotFoundException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import logistics.VanLogistics;
import model.CorporateOrder;
import model.Loader;
import model.PersonalOrder;
import model.VanService;

import java.util.List;
import java.util.stream.Collectors;

public class MainController {

    @FXML private TableView<VanService> ordersTable;
    @FXML private TableColumn<VanService, Void> indexCol;
    @FXML private TableColumn<VanService, String> emailCol;
    @FXML private TableColumn<VanService, String> phoneCol;
    @FXML private TableColumn<VanService, String> clientNameCol;
    @FXML private TableColumn<VanService, String> typeCol;
    @FXML private TableColumn<VanService, String> vanTypeCol;
    @FXML private TableColumn<VanService, Double> priceCol;
    @FXML private TableColumn<VanService, String> loadersCol;
    @FXML private TableColumn<VanService, String> statusCol;

    @FXML private TextField payEmailField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField clientNameField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private ComboBox<String> vanTypeCombo;
    @FXML private TextField priceField;
    @FXML private TextField activeOrdersField;

    @FXML private CheckBox cbLoader1;
    @FXML private CheckBox cbLoader2;
    @FXML private CheckBox cbLoader3;

    @FXML private Label totalClientsLabel;
    @FXML private Label totalRevenueLabel;

    private VanLogistics vanLogistics;
    private final ObservableList<VanService> tableData = FXCollections.observableArrayList();

    public void setVanLogistics(VanLogistics vanLogistics) {
        this.vanLogistics = vanLogistics;
        refreshData();
    }

    @FXML
    public void initialize() {
        // 1. Настройка выпадающих списков
        typeCombo.setItems(FXCollections.observableArrayList("USER", "CORPORATE"));
        typeCombo.setValue("USER");
        vanTypeCombo.setItems(FXCollections.observableArrayList("SMALL", "AVERAGE", "BIG"));
        vanTypeCombo.setValue("AVERAGE");

        // Активация поля количества заказов только для CORPORATE
        typeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isCorp = "CORPORATE".equals(newVal);
            activeOrdersField.setDisable(!isCorp);
            if (!isCorp) activeOrdersField.setText("1");
        });

        // При клике по строке таблицы подставляем Email в поле оплаты
        ordersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null && newSel.getEmail() != null) {
                payEmailField.setText(newSel.getEmail());
            }
        });

        // 2. Настройка колонок TableView
        indexCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
            }
        });

        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        phoneCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        clientNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getClientName()));
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue() instanceof CorporateOrder ? "Корпоративный" : "Личный"));
        vanTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVanType()));
        priceCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().calculateOrderPrice()));
        loadersCol.setCellValueFactory(c -> {
            List<Loader> loaders = c.getValue().getHiredLoaders();
            String text = (loaders == null || loaders.isEmpty())
                    ? "—"
                    : loaders.stream().map(Loader::getLoadersName).collect(Collectors.joining(", "));
            return new SimpleStringProperty(text);
        });

        statusCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isPaid() ? "Оплачено" : "Не оплачено"));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    setStyle("Оплачено".equals(status)
                            ? "-fx-text-fill: #2e7d32; -fx-font-weight: bold;"
                            : "-fx-text-fill: #c62828;");
                }
            }
        });

        ordersTable.setItems(tableData);
    }

    @FXML
    private void handleRegister() {
        try {
            String email = emailField.getText().trim();
            if (email.isEmpty()) {
                throw new InvalidVanException("Email клиента не может быть пустым!");
            }
            String phone = phoneField.getText().trim();
            String clientName = clientNameField.getText().trim();
            String type = typeCombo.getValue();
            String vanType = vanTypeCombo.getValue();
            double basePrice = Double.parseDouble(priceField.getText().trim());

            VanService ord;
            if ("CORPORATE".equals(type)) {
                int activeOrders = Integer.parseInt(activeOrdersField.getText().trim());
                ord = new CorporateOrder(clientName, email, phone, basePrice, vanType, 0.0, activeOrders);
            } else {
                ord = new PersonalOrder(clientName, email, phone, basePrice, vanType);
            }

            if (cbLoader1.isSelected()) ord.addLoader(new Loader("Андрей", 1, 200.0));
            if (cbLoader2.isSelected()) ord.addLoader(new Loader("Игнат", 1, 100.0));
            if (cbLoader3.isSelected()) ord.addLoader(new Loader("Макар", 1, 150.0));

            vanLogistics.registerVanService(email, ord);

            clearForm();
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Успех", "Заказ для " + email + " успешно зарегистрирован!");

        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Ошибка ввода", "Проверьте корректность чисел (стоимость и количество заказов).");
        } catch (InvalidVanException | InvalidEmailException | DuplicateClientException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка регистрации", e.getMessage());
        }
    }

    @FXML
    private void handlePay() {
        try {
            String email = payEmailField.getText().trim();
            if (email.isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Внимание", "Выберите клиента в таблице или введите Email.");
                return;
            }
            vanLogistics.processPaymentByEmail(email);
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Оплата проведена",
                    "Оплата для " + email + " успешно выполнена. Уведомление отправлено!");
        } catch (VanServiceNotFoundException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка оплаты", e.getMessage());
        }
    }

    private void refreshData() {
        if (vanLogistics == null) return;
        tableData.setAll(vanLogistics.getAllVanServices());
        totalClientsLabel.setText("Активных клиентов: " + vanLogistics.getTotalOrdersCount());
        totalRevenueLabel.setText(String.format("Прогнозируемая выручка: %.2f руб.", vanLogistics.calculateTotalRevenue()));
    }

    private void clearForm() {
        emailField.clear();
        phoneField.clear();
        clientNameField.clear();
        priceField.clear();
        activeOrdersField.setText("1");
        cbLoader1.setSelected(false);
        cbLoader2.setSelected(false);
        cbLoader3.setSelected(false);
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
