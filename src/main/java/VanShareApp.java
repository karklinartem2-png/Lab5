import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import logistics.VanLogistics;
import repository.OrderRepository;
import service.impl.EmailNotification;
import ui.MainController;

public class VanShareApp extends Application {

    private static final String JDBC_URL = "jdbc:h2:./data/vanservice_db";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    private VanLogistics vanLogistics;

    @Override
    public void init() {
        OrderRepository repository = new OrderRepository(JDBC_URL, DB_USER, DB_PASSWORD);
        repository.initDatabase();
        this.vanLogistics = new VanLogistics(new EmailNotification(), repository);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/main_view.fxml"));
        Parent root = loader.load();

        MainController controller = loader.getController();
        controller.setVanLogistics(vanLogistics);

        primaryStage.setTitle("VanShare — Управление заказами");
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
