import javafx.application.Application;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.io.*;
import java.nio.file.*;

public class BankingManagementSystem extends Application {
    public static class LoanAccount {
        private final int accountId;
        private final String customerName, accountType;
        private final double interestRate, amount;

        public LoanAccount(int accountId, String customerName, String accountType,
                           double interestRate, double amount) {
            this.accountId = accountId;
            this.customerName = customerName;
            this.accountType = accountType;
            this.interestRate = interestRate;
            this.amount = amount;
        }

        public int getAccountId() { return accountId; }
        public String getCustomerName() { return customerName; }
        public String getAccountType() { return accountType; }
        public double getInterestRate() { return interestRate; }
        public double getAmount() { return amount; }

        public double getAnnualInterest() {
            return amount * (interestRate / 100.0);
        }

        public String toCSV() {
            return accountId + "," + customerName.replace(",", " ") + ","
                + accountType.replace(",", " ") + ","
                + interestRate + "," + amount;
        }

        public static LoanAccount fromCSV(String line) {
            String[] p = line.split(",");
            return new LoanAccount(
                Integer.parseInt(p[0].trim()),
                p[1].trim(),
                p[2].trim(),
                Double.parseDouble(p[3].trim()),
                Double.parseDouble(p[4].trim())
            );
        }
    }

    private static final String FILE_NAME = "accounts_loans.csv";
    private final ObservableList<LoanAccount> data =
        FXCollections.observableArrayList();
    private final Label summary = new Label();

    @Override
    public void start(Stage stage) {
        loadFromFile();

        TextField id = new TextField();
        id.setPromptText("Account ID");
        id.setPrefWidth(88);

        TextField customer = new TextField();
        customer.setPromptText("Customer Name");
        customer.setPrefWidth(145);

        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(
            "Savings Account", "Home Loan", "Personal Loan",
            "Education Loan", "Vehicle Loan", "Business Loan"));
        type.setPromptText("Account / Loan Type");
        type.setPrefWidth(155);

        TextField rate = new TextField();
        rate.setPromptText("Interest (%)");
        rate.setPrefWidth(88);

        TextField amount = new TextField();
        amount.setPromptText("Amount (Rs.)");
        amount.setPrefWidth(110);

        FilteredList<LoanAccount> filtered = new FilteredList<>(data, p -> true);
        TableView<LoanAccount> table = new TableView<>(filtered);

        TableColumn<LoanAccount, Integer> c1 = new TableColumn<>("Account ID");
        c1.setCellValueFactory(new PropertyValueFactory<>("accountId"));
        c1.setPrefWidth(95);

        TableColumn<LoanAccount, String> c2 = new TableColumn<>("Customer Name");
        c2.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        c2.setPrefWidth(185);

        TableColumn<LoanAccount, String> c3 = new TableColumn<>("Account / Loan Type");
        c3.setCellValueFactory(new PropertyValueFactory<>("accountType"));
        c3.setPrefWidth(175);

        TableColumn<LoanAccount, Double> c4 = new TableColumn<>("Interest (%)");
        c4.setCellValueFactory(new PropertyValueFactory<>("interestRate"));
        c4.setPrefWidth(110);

        TableColumn<LoanAccount, Double> c5 = new TableColumn<>("Amount (Rs.)");
        c5.setCellValueFactory(new PropertyValueFactory<>("amount"));
        c5.setPrefWidth(165);

        table.getColumns().add(c1);
        table.getColumns().add(c2);
        table.getColumns().add(c3);
        table.getColumns().add(c4);
        table.getColumns().add(c5);

        ComboBox<String> filter = new ComboBox<>(FXCollections.observableArrayList(
            "All", "Savings Account", "Home Loan", "Personal Loan",
            "Education Loan", "Vehicle Loan", "Business Loan"));
        filter.setValue("All");
        filter.setPrefWidth(145);
        filter.setOnAction(e -> filtered.setPredicate(acc ->
            filter.getValue().equals("All")
            || acc.getAccountType().equals(filter.getValue())));

        TextField search = new TextField();
        search.setPromptText("Search Account ID");
        search.setPrefWidth(135);

        Button find = new Button("Search");
        find.setMinWidth(Region.USE_PREF_SIZE);
        find.setOnAction(e -> {
            try {
                int key = Integer.parseInt(search.getText().trim());
                data.stream().filter(acc -> acc.getAccountId() == key).findFirst()
                    .ifPresentOrElse(acc -> {
                        filter.setValue("All");
                        table.getSelectionModel().select(acc);
                        table.scrollTo(acc);
                    }, () -> alert("Account or loan record not found!"));
            } catch (NumberFormatException ex) { alert("Enter a valid Account ID!"); }
        });

        Button add = new Button("Add Record");
        add.setMinWidth(Region.USE_PREF_SIZE);
        add.setOnAction(e -> {
            try {
                int key = Integer.parseInt(id.getText().trim());
                double interest = Double.parseDouble(rate.getText().trim());
                double principal = Double.parseDouble(amount.getText().trim());
                if (key <= 0 || customer.getText().isBlank() || type.getValue() == null
                    || interest <= 0 || interest > 50 || principal <= 0) {
                    alert("Enter valid banking and loan details!"); return;
                }
                if (data.stream().anyMatch(acc -> acc.getAccountId() == key)) {
                    alert("Account ID already exists!"); return;
                }
                LoanAccount acc = new LoanAccount(key, customer.getText().trim(),
                    type.getValue(), interest, principal);
                appendToFile(acc); data.add(acc); updateSummary();
                clear(id, customer, type, rate, amount);
            } catch (NumberFormatException ex) { alert("Enter valid numeric ID, rate, and amount!"); }
              catch (IOException ex) { alert("Unable to save record!"); }
        });

        Button update = new Button("Update Selected");
        update.setMinWidth(Region.USE_PREF_SIZE);
        update.setOnAction(e -> {
            LoanAccount old = table.getSelectionModel().getSelectedItem();
            if (old == null) { alert("Select an account or loan record!"); return; }
            try {
                double interest = Double.parseDouble(rate.getText().trim());
                double principal = Double.parseDouble(amount.getText().trim());
                if (customer.getText().isBlank() || type.getValue() == null
                    || interest <= 0 || interest > 50 || principal <= 0) {
                    alert("Enter valid updated details!"); return;
                }
                LoanAccount revised = new LoanAccount(old.getAccountId(),
                    customer.getText().trim(), type.getValue(), interest, principal);
                data.set(data.indexOf(old), revised);
                saveAllToFile(); updateSummary();
                clear(id, customer, type, rate, amount);
            } catch (Exception ex) { alert("Check record details and file access!"); }
        });

        Button delete = new Button("Delete Selected");
        delete.setMinWidth(Region.USE_PREF_SIZE);
        delete.setOnAction(e -> {
            LoanAccount selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { alert("Select an account or loan record!"); return; }
            data.remove(selected);
            try {
                saveAllToFile(); updateSummary();
                clear(id, customer, type, rate, amount);
            } catch (IOException ex) { alert("Unable to update file!"); }
        });

        table.setOnMouseClicked(e -> {
            LoanAccount acc = table.getSelectionModel().getSelectedItem();
            if (acc != null) {
                id.setText(String.valueOf(acc.getAccountId())); id.setDisable(true);
                customer.setText(acc.getCustomerName()); type.setValue(acc.getAccountType());
                rate.setText(String.valueOf(acc.getInterestRate()));
                amount.setText(String.valueOf(acc.getAmount()));
            }
        });

        Label header = new Label("BANKING AND LOAN MANAGEMENT SYSTEM");
        header.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        HBox form = new HBox(6, id, customer, type, rate, amount, add);
        HBox actions = new HBox(8, update, delete, new Label("Filter:"), filter,
            search, find);
        form.setPadding(new Insets(6));
        actions.setPadding(new Insets(6));

        VBox root = new VBox(8, header, form, table, actions, summary);
        root.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);
        updateSummary();

        stage.setTitle("Banking and Loan Management System");
        stage.setScene(new Scene(root, 760, 520));
        stage.centerOnScreen();
        stage.show();
    }

    private void clear(TextField id, TextField customer, ComboBox<String> type,
                       TextField rate, TextField amount) {
        id.clear(); id.setDisable(false); customer.clear(); type.setValue(null);
        rate.clear(); amount.clear();
    }

    private void alert(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }

    private void loadFromFile() {
        Path path = Paths.get(FILE_NAME);
        if (!Files.exists(path)) return;
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null)
                if (!line.isBlank()) data.add(LoanAccount.fromCSV(line));
        } catch (IOException | RuntimeException ex) {
            System.err.println("Error loading file: " + ex.getMessage());
        }
    }

    private void appendToFile(LoanAccount acc) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(FILE_NAME),
            StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(acc.toCSV()); writer.newLine();
        }
    }

    private void saveAllToFile() throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(FILE_NAME))) {
            for (LoanAccount acc : data) {
                writer.write(acc.toCSV()); writer.newLine();
            }
        }
    }

    private void updateSummary() {
        double totalAmount = data.stream().mapToDouble(LoanAccount::getAmount).sum();
        double totalInterest = data.stream().mapToDouble(LoanAccount::getAnnualInterest).sum();
        summary.setText(String.format(
            "Total Accounts: %d   Total Portfolio Amount: Rs. %.2f   Annual Interest: Rs. %.2f",
            data.size(), totalAmount, totalInterest));
    }

    public static void main(String[] args) { launch(args); }
}