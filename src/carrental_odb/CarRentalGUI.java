package carrental_odb;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Simple Swing front end for the Car Rental ObjectDB project.
 * Reuses CarRentalDAO for all persistence and CarRentalQueries for searches.
 */
public final class CarRentalGUI extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient CarRentalDAO dao;
    private final transient CarRentalQueries queries;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

    private final transient List<Branch> branchRows = new ArrayList<>();
    private final transient List<Car> carRows = new ArrayList<>();
    private final transient List<Customer> customerRows = new ArrayList<>();
    private final transient List<Rental> rentalRows = new ArrayList<>();

    private DefaultTableModel branchModel;
    private JTable branchTable;
    private JTextField branchName;
    private JTextField branchCity;
    private JTextField branchPhone;

    private DefaultTableModel carModel;
    private JTable carTable;
    private JTextField carBrand;
    private JTextField carModelField;
    private JTextField carPlate;
    private JTextField carYear;
    private JTextField carPrice;
    private JCheckBox carAvailable;
    private JComboBox<Branch> carBranchCombo;
    private JComboBox<String> carTypeCombo;
    private JLabel carExtraLabel;
    private JTextField carExtraField;
    private JPanel carExtraPanel;

    private DefaultTableModel customerModel;
    private JTable customerTable;
    private JTextField customerName;
    private JTextField customerEmail;
    private JTextField customerPhone;
    private JTextField customerLicense;
    private JTextField customerStreet;
    private JTextField customerArea;
    private JTextField customerPostal;

    private DefaultTableModel rentalModel;
    private JTable rentalTable;
    private JComboBox<Customer> rentalCustomerCombo;
    private JComboBox<Car> rentalCarCombo;
    private JTextField rentalStart;
    private JTextField rentalEnd;
    private JTextField rentalCost;

    private JTextField queryBrand;
    private JTextField queryCity;
    private JTextField queryPrice;
    private JTextArea queryOutput;

    public CarRentalGUI() {
        super("IS421 Car Rental - ObjectDB");
        this.dao = new CarRentalDAO(CarRentalDAO.DEFAULT_DB_URL);
        Runtime.getRuntime().addShutdownHook(new Thread(dao::close, "carrental-dao-close"));
        this.queries = new CarRentalQueries(dao.getEntityManagerFactory());

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dao.close();
            }
        });
        setSize(1050, 680);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Branches", buildBranchTab());
        tabs.addTab("Cars", buildCarTab());
        tabs.addTab("Customers", buildCustomerTab());
        tabs.addTab("Rentals", buildRentalTab());
        tabs.addTab("Search / Queries", buildQueryTab());
        setContentPane(tabs);

        refreshAll();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                System.out.println("Look and feel not changed: " + ex.getMessage());
            }
            new CarRentalGUI().setVisible(true);
        });
    }

    // ==================================================================
    // Branches
    // ==================================================================

    private JPanel buildBranchTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        branchModel = readOnlyModel(new Object[] { "ID", "Name", "City", "Phone", "Cars" });
        branchTable = new JTable(branchModel);
        branchTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        branchTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillBranchForm();
            }
        });

        branchName = new JTextField(18);
        branchCity = new JTextField(18);
        branchPhone = new JTextField(18);

        panel.add(formPanel(new String[] { "Name", "City", "Phone" },
                new JComponent[] { branchName, branchCity, branchPhone }), BorderLayout.NORTH);
        panel.add(new JScrollPane(branchTable), BorderLayout.CENTER);
        panel.add(buttonBar(
                button("Add", e -> addBranch()),
                button("Update", e -> updateBranch()),
                button("Delete", e -> deleteBranch()),
                button("Clear", e -> clearBranchForm())), BorderLayout.SOUTH);
        return panel;
    }

    private void refreshBranches() {
        branchRows.clear();
        branchRows.addAll(dao.listAllBranches());
        branchModel.setRowCount(0);
        for (Branch b : branchRows) {
            branchModel.addRow(new Object[] { b.getId(), b.getName(), b.getCity(), b.getPhone(),
                    b.getCars().size() });
        }
    }

    private void fillBranchForm() {
        int row = branchTable.getSelectedRow();
        if (row < 0 || row >= branchRows.size()) {
            return;
        }
        Branch b = branchRows.get(row);
        branchName.setText(b.getName());
        branchCity.setText(b.getCity());
        branchPhone.setText(b.getPhone());
    }

    private void addBranch() {
        if (isBlank(branchName.getText()) || isBlank(branchCity.getText())) {
            error("Name and city are required.");
            return;
        }
        Branch saved = dao.addBranch(new Branch(branchName.getText().trim(),
                branchCity.getText().trim(), textOrNull(branchPhone)));
        if (saved == null) {
            daoError();
            return;
        }
        refreshAll();
        clearBranchForm();
    }

    private void updateBranch() {
        int row = branchTable.getSelectedRow();
        if (row < 0) {
            error("Select a branch to update.");
            return;
        }
        Long id = (Long) branchModel.getValueAt(row, 0);
        Branch patch = new Branch();
        patch.setId(id);
        patch.setName(textOrNull(branchName));
        patch.setCity(textOrNull(branchCity));
        patch.setPhone(textOrNull(branchPhone));
        if (!dao.updateBranch(id, patch)) {
            daoError();
            return;
        }
        refreshAll();
    }

    private void deleteBranch() {
        int row = branchTable.getSelectedRow();
        if (row < 0) {
            error("Select a branch to delete.");
            return;
        }
        Branch b = branchRows.get(row);
        if (!confirm("Delete branch \"" + b.getName() + "\"?")) {
            return;
        }
        if (dao.deleteBranch(b.getId())) {
            refreshAll();
            clearBranchForm();
        } else {
            daoError();
        }
    }

    private void clearBranchForm() {
        branchName.setText("");
        branchCity.setText("");
        branchPhone.setText("");
        branchTable.clearSelection();
    }

    // ==================================================================
    // Cars
    // ==================================================================

    private JPanel buildCarTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        carModel = readOnlyModel(new Object[] { "ID", "Type", "Brand", "Model", "Plate", "Year",
                "Price", "Available", "Branch" });
        carTable = new JTable(carModel);
        carTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        carTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillCarForm();
            }
        });

        carBrand = new JTextField(12);
        carModelField = new JTextField(12);
        carPlate = new JTextField(12);
        carYear = new JTextField(6);
        carPrice = new JTextField(8);
        carAvailable = new JCheckBox("Available", true);
        carBranchCombo = new JComboBox<>();
        carBranchCombo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Branch) {
                    setText(((Branch) value).getName());
                }
                return this;
            }
        });
        carTypeCombo = new JComboBox<>(new String[] { "Car", "Truck", "LuxuryCar" });
        carExtraLabel = new JLabel("Extra");
        carExtraField = new JTextField(10);
        carExtraPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        carExtraPanel.add(carExtraLabel);
        carExtraPanel.add(carExtraField);
        carTypeCombo.addActionListener(e -> updateCarExtraField());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;
        addField(form, c, 0, 0, "Brand", carBrand);
        addField(form, c, 0, 2, "Model", carModelField);
        addField(form, c, 0, 4, "Plate", carPlate);
        addField(form, c, 1, 0, "Year", carYear);
        addField(form, c, 1, 2, "Daily price", carPrice);
        addField(form, c, 1, 4, "Branch", carBranchCombo);
        addField(form, c, 1, 6, "Type", carTypeCombo);
        c.gridx = 6;
        c.gridy = 0;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;
        form.add(carAvailable, c);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 8;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(carExtraPanel, c);
        updateCarExtraField();

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(carTable), BorderLayout.CENTER);
        panel.add(buttonBar(
                button("Add", e -> addCar()),
                button("Update", e -> updateCar()),
                button("Delete", e -> deleteCar()),
                button("Clear", e -> clearCarForm())), BorderLayout.SOUTH);
        return panel;
    }

    private void updateCarExtraField() {
        String type = (String) carTypeCombo.getSelectedItem();
        if ("Truck".equals(type)) {
            carExtraLabel.setText("Load capacity (kg)");
        } else if ("LuxuryCar".equals(type)) {
            carExtraLabel.setText("Chauffeur (true/false)");
        }
        carExtraField.setText("");
        carExtraPanel.setVisible(!"Car".equals(type));
        carExtraPanel.revalidate();
        carExtraPanel.repaint();
    }

    private void refreshCars() {
        carRows.clear();
        carRows.addAll(dao.listAllCars());
        carModel.setRowCount(0);
        for (Car car : carRows) {
            Branch b = car.getBranch();
            carModel.addRow(new Object[] { car.getId(), carType(car), car.getBrand(),
                    car.getModel(), car.getPlateNumber(), car.getManufactureYear(),
                    car.getDailyPrice(), car.getAvailable(), b == null ? "-" : b.getName() });
        }
    }

    private void refreshBranchCombo() {
        Long selectedId = selectedBranchId(carBranchCombo);
        carBranchCombo.removeAllItems();
        for (Branch b : dao.listAllBranches()) {
            carBranchCombo.addItem(b);
        }
        selectBranchInCombo(selectedId);
    }

    private void fillCarForm() {
        int row = carTable.getSelectedRow();
        if (row < 0 || row >= carRows.size()) {
            return;
        }
        Car car = carRows.get(row);
        carBrand.setText(car.getBrand());
        carModelField.setText(car.getModel());
        carPlate.setText(car.getPlateNumber());
        carYear.setText(car.getManufactureYear() == null ? "" : car.getManufactureYear().toString());
        carPrice.setText(car.getDailyPrice() == null ? "" : car.getDailyPrice().toString());
        carAvailable.setSelected(Boolean.TRUE.equals(car.getAvailable()));
        if (car instanceof Truck) {
            carTypeCombo.setSelectedItem("Truck");
            updateCarExtraField();
            carExtraField.setText(((Truck) car).getLoadCapacityKg() == null ? ""
                    : ((Truck) car).getLoadCapacityKg().toString());
        } else if (car instanceof LuxuryCar) {
            carTypeCombo.setSelectedItem("LuxuryCar");
            updateCarExtraField();
            carExtraField.setText(((LuxuryCar) car).getChauffeurAvailable() == null ? ""
                    : ((LuxuryCar) car).getChauffeurAvailable().toString());
        } else {
            carTypeCombo.setSelectedItem("Car");
            updateCarExtraField();
        }
        selectBranchInCombo(car.getBranch() == null ? null : car.getBranch().getId());
    }

    private void addCar() {
        if (isBlank(carBrand.getText()) || isBlank(carModelField.getText())
                || isBlank(carPlate.getText())) {
            error("Brand, model and plate are required.");
            return;
        }
        Branch branch = (Branch) carBranchCombo.getSelectedItem();
        if (branch == null) {
            error("Create a branch first.");
            return;
        }
        Integer year;
        Double price;
        try {
            year = isBlank(carYear.getText()) ? null : Integer.valueOf(carYear.getText().trim());
            price = isBlank(carPrice.getText()) ? null : Double.valueOf(carPrice.getText().trim());
        } catch (NumberFormatException ex) {
            error("Year must be an integer and price must be a number.");
            return;
        }
        Car car;
        String type = (String) carTypeCombo.getSelectedItem();
        try {
            if ("Truck".equals(type)) {
                Double load = isBlank(carExtraField.getText()) ? null
                        : Double.valueOf(carExtraField.getText().trim());
                car = new Truck(carBrand.getText().trim(), carModelField.getText().trim(),
                        carPlate.getText().trim(), year, price, carAvailable.isSelected(), load);
            } else if ("LuxuryCar".equals(type)) {
                Boolean chauffeur = parseBooleanField(carExtraField.getText(),
                        "Chauffeur available");
                car = new LuxuryCar(carBrand.getText().trim(), carModelField.getText().trim(),
                        carPlate.getText().trim(), year, price, carAvailable.isSelected(),
                        chauffeur);
            } else {
                car = new Car(carBrand.getText().trim(), carModelField.getText().trim(),
                        carPlate.getText().trim(), year, price, carAvailable.isSelected());
            }
        } catch (NumberFormatException ex) {
            error("Load capacity must be a number.");
            return;
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
            return;
        }
        car.setBranch(branch);
        if (dao.addCar(car) == null) {
            daoError();
            return;
        }
        refreshAll();
        clearCarForm();
    }

    private void updateCar() {
        int row = carTable.getSelectedRow();
        if (row < 0) {
            error("Select a car to update.");
            return;
        }
        Long id = (Long) carModel.getValueAt(row, 0);
        Car existing = carRows.get(row);
        String selectedType = (String) carTypeCombo.getSelectedItem();
        if (!carType(existing).equals(selectedType)) {
            error("Car type cannot be changed after creation.");
            return;
        }
        Car patch;
        try {
            if (existing instanceof Truck) {
                Truck truckPatch = new Truck();
                truckPatch.setLoadCapacityKg(isBlank(carExtraField.getText()) ? null
                        : Double.valueOf(carExtraField.getText().trim()));
                patch = truckPatch;
            } else if (existing instanceof LuxuryCar) {
                LuxuryCar luxuryPatch = new LuxuryCar();
                luxuryPatch.setChauffeurAvailable(parseBooleanField(carExtraField.getText(),
                        "Chauffeur available"));
                patch = luxuryPatch;
            } else {
                patch = new Car();
            }
        } catch (NumberFormatException ex) {
            error("Load capacity must be a number.");
            return;
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
            return;
        }
        patch.setId(id);
        patch.setBrand(textOrNull(carBrand));
        patch.setModel(textOrNull(carModelField));
        patch.setPlateNumber(textOrNull(carPlate));
        try {
            if (!isBlank(carYear.getText())) {
                patch.setManufactureYear(Integer.valueOf(carYear.getText().trim()));
            }
            if (!isBlank(carPrice.getText())) {
                patch.setDailyPrice(Double.valueOf(carPrice.getText().trim()));
            }
        } catch (NumberFormatException ex) {
            error("Year must be an integer and price must be a number.");
            return;
        }
        patch.setAvailable(carAvailable.isSelected());
        Branch branch = (Branch) carBranchCombo.getSelectedItem();
        if (branch != null) {
            patch.setBranch(branch);
        }
        if (!dao.updateCar(id, patch)) {
            daoError();
            return;
        }
        refreshAll();
    }

    private void deleteCar() {
        int row = carTable.getSelectedRow();
        if (row < 0) {
            error("Select a car to delete.");
            return;
        }
        Car car = carRows.get(row);
        if (!confirm("Delete car " + car.getPlateNumber() + "?")) {
            return;
        }
        if (dao.deleteCar(car.getId())) {
            refreshAll();
            clearCarForm();
        } else {
            daoError();
        }
    }

    private void clearCarForm() {
        carBrand.setText("");
        carModelField.setText("");
        carPlate.setText("");
        carYear.setText("");
        carPrice.setText("");
        carAvailable.setSelected(true);
        carTypeCombo.setSelectedItem("Car");
        carExtraField.setText("");
        updateCarExtraField();
        carTable.clearSelection();
    }

    // ==================================================================
    // Customers
    // ==================================================================

    private JPanel buildCustomerTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        customerModel = readOnlyModel(new Object[] { "ID", "Name", "Email", "Phone", "License",
                "Area", "Rentals" });
        customerTable = new JTable(customerModel);
        customerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        customerTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillCustomerForm();
            }
        });

        customerName = new JTextField(18);
        customerEmail = new JTextField(18);
        customerPhone = new JTextField(18);
        customerLicense = new JTextField(18);
        customerStreet = new JTextField(18);
        customerArea = new JTextField(18);
        customerPostal = new JTextField(18);

        panel.add(formPanel(new String[] { "Name", "Email", "Phone", "License", "Street", "Area",
                "Postal code" },
                new JComponent[] { customerName, customerEmail, customerPhone, customerLicense,
                        customerStreet, customerArea, customerPostal }),
                BorderLayout.NORTH);
        panel.add(new JScrollPane(customerTable), BorderLayout.CENTER);
        panel.add(buttonBar(
                button("Add", e -> addCustomer()),
                button("Update", e -> updateCustomer()),
                button("Delete", e -> deleteCustomer()),
                button("Clear", e -> clearCustomerForm())), BorderLayout.SOUTH);
        return panel;
    }

    private void refreshCustomers() {
        customerRows.clear();
        customerRows.addAll(dao.listAllCustomers());
        customerModel.setRowCount(0);
        for (Customer c : customerRows) {
            customerModel.addRow(new Object[] { c.getId(), c.getName(), c.getEmail(), c.getPhone(),
                    c.getLicenseNumber(),
                    c.getAddress() == null || c.getAddress().getArea() == null ? "-"
                            : c.getAddress().getArea(),
                    c.getRentals().size() });
        }
    }

    private void fillCustomerForm() {
        int row = customerTable.getSelectedRow();
        if (row < 0 || row >= customerRows.size()) {
            return;
        }
        Customer c = customerRows.get(row);
        customerName.setText(c.getName());
        customerEmail.setText(c.getEmail());
        customerPhone.setText(c.getPhone());
        customerLicense.setText(c.getLicenseNumber());
        Address address = c.getAddress();
        customerStreet.setText(address == null ? "" : nullToEmpty(address.getStreet()));
        customerArea.setText(address == null ? "" : nullToEmpty(address.getArea()));
        customerPostal.setText(address == null ? "" : nullToEmpty(address.getPostalCode()));
    }

    private void addCustomer() {
        if (isBlank(customerName.getText())) {
            error("Name is required.");
            return;
        }
        Customer saved = dao.addCustomer(new Customer(customerName.getText().trim(),
                textOrNull(customerEmail), textOrNull(customerPhone), textOrNull(customerLicense),
                addressFromFields()));
        if (saved == null) {
            daoError();
            return;
        }
        refreshAll();
        clearCustomerForm();
    }

    private void updateCustomer() {
        int row = customerTable.getSelectedRow();
        if (row < 0) {
            error("Select a customer to update.");
            return;
        }
        Long id = (Long) customerModel.getValueAt(row, 0);
        Customer patch = new Customer();
        patch.setId(id);
        patch.setName(textOrNull(customerName));
        patch.setEmail(textOrNull(customerEmail));
        patch.setPhone(textOrNull(customerPhone));
        patch.setLicenseNumber(textOrNull(customerLicense));
        patch.setAddress(addressFromFields());
        if (!dao.updateCustomer(id, patch)) {
            daoError();
            return;
        }
        refreshAll();
    }

    private void deleteCustomer() {
        int row = customerTable.getSelectedRow();
        if (row < 0) {
            error("Select a customer to delete.");
            return;
        }
        Customer c = customerRows.get(row);
        if (!confirm("Delete customer \"" + c.getName() + "\"?")) {
            return;
        }
        if (dao.deleteCustomer(c.getId())) {
            refreshAll();
            clearCustomerForm();
        } else {
            daoError();
        }
    }

    private void clearCustomerForm() {
        customerName.setText("");
        customerEmail.setText("");
        customerPhone.setText("");
        customerLicense.setText("");
        customerStreet.setText("");
        customerArea.setText("");
        customerPostal.setText("");
        customerTable.clearSelection();
    }

    // ==================================================================
    // Rentals
    // ==================================================================

    private JPanel buildRentalTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        rentalModel = readOnlyModel(new Object[] { "ID", "Customer", "Car", "Start", "End", "Cost" });
        rentalTable = new JTable(rentalModel);
        rentalTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rentalTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillRentalForm();
            }
        });

        rentalCustomerCombo = new JComboBox<>();
        rentalCustomerCombo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Customer) {
                    setText(((Customer) value).getName());
                }
                return this;
            }
        });
        rentalCarCombo = new JComboBox<>();
        rentalCarCombo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Car) {
                    Car car = (Car) value;
                    setText(car.getPlateNumber() + " (" + car.getBrand() + " " + car.getModel() + ")");
                }
                return this;
            }
        });
        rentalStart = new JTextField(10);
        rentalEnd = new JTextField(10);
        rentalCost = new JTextField(10);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;
        addField(form, c, 0, 0, "Customer", rentalCustomerCombo);
        addField(form, c, 0, 2, "Car", rentalCarCombo);
        addField(form, c, 1, 0, "Start (yyyy-MM-dd)", rentalStart);
        addField(form, c, 1, 2, "End (yyyy-MM-dd)", rentalEnd);
        addField(form, c, 2, 0, "Total cost (blank = auto)", rentalCost);

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(rentalTable), BorderLayout.CENTER);
        panel.add(buttonBar(
                button("Add", e -> addRental()),
                button("Update", e -> updateRental()),
                button("Delete", e -> deleteRental()),
                button("Clear", e -> clearRentalForm())), BorderLayout.SOUTH);
        return panel;
    }

    private void refreshRentals() {
        rentalRows.clear();
        rentalRows.addAll(dao.listAllRentals());
        rentalModel.setRowCount(0);
        for (Rental r : rentalRows) {
            rentalModel.addRow(new Object[] { r.getId(),
                    r.getCustomer() == null ? "-" : r.getCustomer().getName(),
                    r.getCar() == null ? "-" : r.getCar().getPlateNumber(),
                    r.getStartDate() == null ? "-" : dateFormat.format(r.getStartDate()),
                    r.getEndDate() == null ? "-" : dateFormat.format(r.getEndDate()),
                    r.getTotalCost() });
        }
    }

    private void refreshRentalCombos() {
        Long customerId = selectedCustomerId();
        Long carId = selectedCarId();

        rentalCustomerCombo.removeAllItems();
        for (Customer c : dao.listAllCustomers()) {
            rentalCustomerCombo.addItem(c);
        }
        rentalCarCombo.removeAllItems();
        for (Car car : dao.listAllCars()) {
            rentalCarCombo.addItem(car);
        }
        selectCustomerInCombo(customerId);
        selectCarInCombo(carId);
    }

    private void fillRentalForm() {
        int row = rentalTable.getSelectedRow();
        if (row < 0 || row >= rentalRows.size()) {
            return;
        }
        Rental r = rentalRows.get(row);
        rentalStart.setText(r.getStartDate() == null ? "" : dateFormat.format(r.getStartDate()));
        rentalEnd.setText(r.getEndDate() == null ? "" : dateFormat.format(r.getEndDate()));
        rentalCost.setText(r.getTotalCost() == null ? "" : r.getTotalCost().toString());
        selectCustomerInCombo(r.getCustomer() == null ? null : r.getCustomer().getId());
        selectCarInCombo(r.getCar() == null ? null : r.getCar().getId());
    }

    private void addRental() {
        Customer customer = (Customer) rentalCustomerCombo.getSelectedItem();
        Car car = (Car) rentalCarCombo.getSelectedItem();
        if (customer == null || car == null) {
            error("A customer and a car are required.");
            return;
        }
        Date start;
        Date end;
        try {
            start = parseDate(rentalStart.getText());
            end = parseDate(rentalEnd.getText());
        } catch (ParseException ex) {
            error("Dates must use yyyy-MM-dd.");
            return;
        }
        if (start == null || end == null) {
            error("Both start and end dates are required.");
            return;
        }
        if (end.before(start)) {
            error("End date must be after the start date.");
            return;
        }
        Double cost;
        try {
            cost = isBlank(rentalCost.getText()) ? null : Double.valueOf(rentalCost.getText().trim());
        } catch (NumberFormatException ex) {
            error("Total cost must be a number.");
            return;
        }
        Rental rental = new Rental(start, end, cost);
        rental.setCustomer(customer);
        rental.setCar(car);
        if (dao.addRental(rental) == null) {
            daoError();
            return;
        }
        refreshAll();
        clearRentalForm();
    }

    private void updateRental() {
        int row = rentalTable.getSelectedRow();
        if (row < 0) {
            error("Select a rental to update.");
            return;
        }
        Long id = (Long) rentalModel.getValueAt(row, 0);
        Rental patch = new Rental();
        patch.setId(id);
        try {
            if (!isBlank(rentalStart.getText())) {
                patch.setStartDate(parseDate(rentalStart.getText()));
            }
            if (!isBlank(rentalEnd.getText())) {
                patch.setEndDate(parseDate(rentalEnd.getText()));
            }
        } catch (ParseException ex) {
            error("Dates must use yyyy-MM-dd.");
            return;
        }
        if (!isBlank(rentalCost.getText())) {
            try {
                patch.setTotalCost(Double.valueOf(rentalCost.getText().trim()));
            } catch (NumberFormatException ex) {
                error("Total cost must be a number.");
                return;
            }
        }
        Customer customer = (Customer) rentalCustomerCombo.getSelectedItem();
        if (customer != null) {
            patch.setCustomer(customer);
        }
        Car car = (Car) rentalCarCombo.getSelectedItem();
        if (car != null) {
            patch.setCar(car);
        }
        if (!dao.updateRental(id, patch)) {
            daoError();
            return;
        }
        refreshAll();
    }

    private void deleteRental() {
        int row = rentalTable.getSelectedRow();
        if (row < 0) {
            error("Select a rental to delete.");
            return;
        }
        Rental r = rentalRows.get(row);
        if (!confirm("Delete rental id " + r.getId() + "?")) {
            return;
        }
        if (dao.deleteRental(r.getId())) {
            refreshAll();
            clearRentalForm();
        } else {
            daoError();
        }
    }

    private void clearRentalForm() {
        rentalStart.setText("");
        rentalEnd.setText("");
        rentalCost.setText("");
        rentalTable.clearSelection();
    }

    // ==================================================================
    // Search / Queries
    // ==================================================================

    private JPanel buildQueryTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        queryBrand = new JTextField(12);
        queryCity = new JTextField(12);
        queryPrice = new JTextField(8);
        queryOutput = new JTextArea();
        queryOutput.setEditable(false);
        queryOutput.setBorder(BorderFactory.createTitledBorder("Output"));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;
        addField(form, c, 0, 0, "Brand", queryBrand);
        addField(form, c, 0, 2, "City", queryCity);
        addField(form, c, 0, 4, "Max price", queryPrice);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(button("By brand", e -> runByBrand()));
        buttons.add(button("Available", e -> runAvailable()));
        buttons.add(button("By city", e -> runByCity()));
        buttons.add(button("Under price", e -> runUnderPrice()));
        buttons.add(button("All cars", e -> runAllCars()));
        buttons.add(button("Cars per branch", e -> runCarsPerBranch()));
        buttons.add(button("Aggregates", e -> runAggregates()));
        buttons.add(button("Clear output", e -> queryOutput.setText("")));

        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.NORTH);
        top.add(buttons, BorderLayout.SOUTH);

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(queryOutput), BorderLayout.CENTER);
        return panel;
    }

    private void runByBrand() {
        if (isBlank(queryBrand.getText())) {
            error("Enter a brand.");
            return;
        }
        appendResult("Cars by brand '" + queryBrand.getText().trim() + "'",
                queries.namedFindByBrand(queryBrand.getText().trim()));
    }

    private void runAvailable() {
        appendResult("Available cars", queries.namedFindAvailable());
    }

    private void runByCity() {
        if (isBlank(queryCity.getText())) {
            error("Enter a city.");
            return;
        }
        appendResult("Cars in city '" + queryCity.getText().trim() + "'",
                queries.findCarsByCity(queryCity.getText().trim()));
    }

    private void runUnderPrice() {
        if (isBlank(queryPrice.getText())) {
            error("Enter a maximum price.");
            return;
        }
        double price;
        try {
            price = Double.parseDouble(queryPrice.getText().trim());
        } catch (NumberFormatException ex) {
            error("Max price must be a number.");
            return;
        }
        appendResult("Cars under " + price, queries.findCarsUnderPrice(price));
    }

    private void runAllCars() {
        appendResult("All cars (typed query)", queries.typedQuery());
    }

    private void runCarsPerBranch() {
        queryOutput.append("== Cars per branch (GROUP BY) ==\n");
        for (Object[] row : queries.carsPerBranch()) {
            queryOutput.append("   " + row[0] + " -> " + row[1] + " car(s)\n");
        }
        queryOutput.append("\n");
    }

    private void runAggregates() {
        queryOutput.append("== Aggregate queries ==\n");
        queryOutput.append("   COUNT cars         = " + queries.countCars() + "\n");
        queryOutput.append("   SUM rental revenue = " + queries.totalRevenue() + "\n");
        queryOutput.append("   AVG daily price    = " + queries.averageDailyPrice() + "\n");
        queryOutput.append("   MIN daily price    = " + queries.minDailyPrice() + "\n");
        queryOutput.append("   MAX daily price    = " + queries.maxDailyPrice() + "\n\n");
    }

    private void appendResult(String title, List<?> items) {
        queryOutput.append("== " + title + " (" + items.size() + ") ==\n");
        for (Object item : items) {
            queryOutput.append("   " + item + "\n");
        }
        queryOutput.append("\n");
    }

    // ==================================================================
    // Shared helpers
    // ==================================================================

    private String carType(Car car) {
        if (car instanceof Truck) {
            return "Truck";
        }
        if (car instanceof LuxuryCar) {
            return "LuxuryCar";
        }
        return "Car";
    }

    private Boolean parseBooleanField(String text, String label) {
        if (isBlank(text)) {
            return null;
        }
        String value = text.trim();
        if ("true".equalsIgnoreCase(value)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(value)) {
            return Boolean.FALSE;
        }
        throw new IllegalArgumentException(label + " must be true or false.");
    }

    private Address addressFromFields() {
        String street = textOrNull(customerStreet);
        String area = textOrNull(customerArea);
        String postal = textOrNull(customerPostal);
        if (street == null && area == null && postal == null) {
            return null;
        }
        return new Address(street, area, postal);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private void daoError() {
        String message = dao.getLastError();
        error(message == null ? "Operation failed." : message);
    }

    private void refreshAll() {
        refreshBranches();
        refreshCars();
        refreshCustomers();
        refreshRentals();
        refreshBranchCombo();
        refreshRentalCombos();
    }

    private DefaultTableModel readOnlyModel(Object[] columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JPanel formPanel(String[] labels, JComponent[] fields) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 5, 3, 5);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0;
            c.gridy = i;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            panel.add(new JLabel(labels[i]), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            panel.add(fields[i], c);
        }
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, int column, String label,
            JComponent field) {
        c.gridx = column;
        c.gridy = row;
        c.gridwidth = 1;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(label), c);
        c.gridx = column + 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
    }

    private JPanel buttonBar(JButton... buttons) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JButton b : buttons) {
            panel.add(b);
        }
        return panel;
    }

    private JButton button(String text, ActionListener listener) {
        JButton b = new JButton(text);
        b.addActionListener(listener);
        return b;
    }

    private Long selectedBranchId(JComboBox<Branch> combo) {
        Branch b = (Branch) combo.getSelectedItem();
        return b == null ? null : b.getId();
    }

    private Long selectedCustomerId() {
        Customer c = (Customer) rentalCustomerCombo.getSelectedItem();
        return c == null ? null : c.getId();
    }

    private Long selectedCarId() {
        Car c = (Car) rentalCarCombo.getSelectedItem();
        return c == null ? null : c.getId();
    }

    private void selectBranchInCombo(Long id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < carBranchCombo.getItemCount(); i++) {
            Branch b = carBranchCombo.getItemAt(i);
            if (id.equals(b.getId())) {
                carBranchCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectCustomerInCombo(Long id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < rentalCustomerCombo.getItemCount(); i++) {
            Customer c = rentalCustomerCombo.getItemAt(i);
            if (id.equals(c.getId())) {
                rentalCustomerCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectCarInCombo(Long id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < rentalCarCombo.getItemCount(); i++) {
            Car c = rentalCarCombo.getItemAt(i);
            if (id.equals(c.getId())) {
                rentalCarCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private Date parseDate(String text) throws ParseException {
        if (isBlank(text)) {
            return null;
        }
        dateFormat.setLenient(false);
        return dateFormat.parse(text.trim());
    }

    private String textOrNull(JTextField field) {
        return isBlank(field.getText()) ? null : field.getText().trim();
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
