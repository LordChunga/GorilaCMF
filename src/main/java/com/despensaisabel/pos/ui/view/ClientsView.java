package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.ClientActionsCell;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.dialog.ClientAccountDialog;
import com.despensaisabel.pos.ui.dialog.ClientFormDialog;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ClientsView extends VBox {

    private final AppStateController controller;
    private final ObservableList<Client> clients = FXCollections.observableArrayList();
    private final TextField searchField = new TextField();
    private final Label footerCountLabel = new Label("Mostrando 0 cliente(s)");

    public ClientsView(AppStateController controller) {
        this.controller = controller;
        setSpacing(16);

        // Header
        Label title = new Label("Clientes");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Gestiona tus clientes, cuentas corrientes y abonos parciales.");
        subtitle.getStyleClass().add("muted-text");
        subtitle.setWrapText(true);
        VBox titleBox = new VBox(4, title, subtitle);
        titleBox.setMinWidth(180);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        Button exportBtn = new Button("Exportar CSV");
        exportBtn.getStyleClass().add("rounded-button");
        exportBtn.setOnAction(e -> exportCsv());

        Button newClientBtn = new Button("+ Nuevo Cliente");
        newClientBtn.getStyleClass().add("primary-button");
        newClientBtn.setOnAction(e -> openClientForm(null));

        UiButtonHelper.preventTruncation(exportBtn, newClientBtn);

        HBox header = new HBox(10, titleBox, exportBtn, newClientBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        // Search card
        VBox searchCard = new VBox(8);
        searchCard.getStyleClass().add("panel");
        searchCard.setPadding(new Insets(16));
        Label searchLbl = new Label("Buscar cliente por nombre, CUIT o contacto");
        searchLbl.getStyleClass().add("muted-text");
        searchField.setStyle("-fx-font-size: 15px;");
        searchField.textProperty().addListener((o, a, b) -> refresh());
        searchField.setOnAction(e -> refresh());
        searchCard.getChildren().addAll(searchLbl, searchField);

        // Table card
        VBox tableCard = new VBox();
        tableCard.getStyleClass().add("panel");
        tableCard.setPadding(new Insets(16));
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        TableView<Client> table = new TableView<>(clients);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay clientes registrados."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Client, String> nameCol = new TableColumn<>("Cliente");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombre()));

        TableColumn<Client, String> cuitCol = new TableColumn<>("CUIT");
        cuitCol.setPrefWidth(120);
        cuitCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCuit()));

        TableColumn<Client, String> ivaCol = new TableColumn<>("Cond. IVA");
        ivaCol.setPrefWidth(145);
        ivaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCondicionIvaLabel()));

        TableColumn<Client, String> phoneCol = new TableColumn<>("Contacto");
        phoneCol.setPrefWidth(125);
        phoneCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTelefono()));

        TableColumn<Client, Number> purchasesCol = new TableColumn<>("Compras");
        purchasesCol.setPrefWidth(80);
        purchasesCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getTotalCompras()));

        TableColumn<Client, BigDecimal> debtCol = new TableColumn<>("Deuda Total");
        debtCol.setPrefWidth(115);
        debtCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getDeudaTotal()));
        debtCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<Client, Void> actionsCol = new TableColumn<>("Acciones");
        actionsCol.setPrefWidth(190);
        actionsCol.setMinWidth(185);
        actionsCol.setCellFactory(col -> new ClientActionsCell(
                this::openClientAccount,
                this::openClientForm,
                this::deleteClient
        ));

        table.getColumns().addAll(List.of(nameCol, cuitCol, ivaCol, phoneCol, purchasesCol, debtCol, actionsCol));
        tableCard.getChildren().add(table);

        // Footer
        HBox footer = new HBox(footerCountLabel);
        footer.getStyleClass().add("panel");
        footer.setPadding(new Insets(10, 14, 10, 14));
        footerCountLabel.getStyleClass().add("muted-text");
        footerCountLabel.setStyle("-fx-font-size: 12px;");

        getChildren().addAll(header, searchCard, tableCard, footer);
    }

    public void refresh() {
        String q = searchField.getText();
        AsyncRunner.run(
                () -> controller.getServices().getClientService().searchClients(q),
                rows -> {
                    clients.setAll(rows);
                    footerCountLabel.setText("Mostrando " + rows.size() + " cliente(s)");
                },
                ex -> controller.setStatus("Error al cargar clientes: " + ex.getMessage())
        );
    }

    private void openClientForm(Client client) {
        ClientFormDialog dialog = new ClientFormDialog(controller, client, () -> {
            refresh();
            controller.notifyDataChanged();
        });
        controller.showModal(dialog, true);
    }

    private void openClientAccount(Client client) {
        ClientAccountDialog dialog = new ClientAccountDialog(controller, client, () -> {
            refresh();
            controller.notifyDataChanged();
        });
        controller.showModal(dialog, true);
    }

    private void deleteClient(Client client) {
        try {
            controller.getServices().getClientService().deleteClient(client);
            controller.setStatus("Cliente '" + client.getNombre() + "' eliminado.");
            refresh();
            controller.notifyDataChanged();
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void exportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exportar clientes y cuentas corrientes");
        chooser.setInitialFileName("gorillacmf_clientes.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (*.csv)", "*.csv"));
        File file = chooser.showSaveDialog(getScene() != null ? getScene().getWindow() : null);
        if (file == null) {
            return;
        }
        List<Client> snapshot = new ArrayList<>(clients);
        AsyncRunner.runVoid(
                () -> controller.getServices().getCsvExportService().exportClients(snapshot, file.toPath()),
                () -> controller.setStatus("Clientes exportados a: " + file.getName()),
                ex -> controller.setStatus("Error al exportar clientes: " + ex.getMessage())
        );
    }
}
