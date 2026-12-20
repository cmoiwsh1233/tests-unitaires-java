package com.unittesting.checkout.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

/** Run explicitly on a desktop with mvn test -Dtest=LongReceiptIT. */
class LongReceiptIT {
    @Test
    void canServeNextCustomerAfterLongReceipt() throws Exception {
        var test = new FutureTask<Void>(() -> {
            Stage stage = new Stage();
            stage.setOpacity(0);
            try {
                new CheckoutApp().start(stage);
                BorderPane root = (BorderPane) stage.getScene().getRoot();
                var bananas = root.lookupAll(".label").stream()
                        .filter(n -> n instanceof Label l && l.getText().equals("Bananes"))
                        .findFirst().orElseThrow().getParent();
                for (int i = 0; i < 80; i++) {
                    bananas.getOnMouseClicked().handle(null);
                }
                button(root, "PAYER").fire();
                root.applyCss();
                root.layout();

                Button next = button((Parent) root.getCenter(), "Client suivant");
                var bounds = next.localToScene(next.getBoundsInLocal());
                assertThat(bounds.getMaxY()).isLessThanOrEqualTo(stage.getScene().getHeight());
                assertThat(bounds.getMinY()).isGreaterThanOrEqualTo(0);
                next.fire();
                assertThat(button(root, "PAYER").getText()).endsWith("0,00 €");
            } finally {
                stage.close();
            }
            return null;
        });
        Platform.startup(test);
        test.get(30, TimeUnit.SECONDS);
    }

    private static Button button(Parent parent, String text) {
        return parent.lookupAll(".button").stream()
                .filter(n -> n instanceof Button b && b.getText().startsWith(text))
                .map(Button.class::cast).findFirst().orElseThrow();
    }
}
