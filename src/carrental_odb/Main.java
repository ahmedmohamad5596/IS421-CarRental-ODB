package carrental_odb;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Date;
import java.util.List;

/**
 * Entry point / demo for the IS421 Car Rental ObjectDB project.
 *
 * The demo clears the database, inserts sample data (3 branches, 8 cars,
 * 3 customers, 4 rentals), then exercises every CRUD operation and every
 * required JPQL query type, printing clear results to the console.
 */
public class Main {

    private static CarRentalDAO dao;
    private static CarRentalQueries queries;

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println(" IS421 - Object Oriented Database");
        System.out.println(" Car Rental System - ObjectDB / JPA Demo");
        System.out.println("==================================================");

        section("0. Reset database (safe re-run)");
        resetDatabaseFile(CarRentalDAO.DEFAULT_DB_URL);

        dao = new CarRentalDAO(CarRentalDAO.DEFAULT_DB_URL);
        queries = new CarRentalQueries(dao.getEntityManagerFactory());

        try {
            section("1. Populate sample data (Create)");
            Branch downtown = dao.addBranch(new Branch("Downtown Branch", "Cairo", "0100-111-2222"));
            Branch airport = dao.addBranch(new Branch("Airport Branch", "Giza", "0100-333-4444"));
            Branch marina = dao.addBranch(new Branch("Marina Branch", "Alexandria", "0100-555-6666"));

            Car corolla = addCar(downtown, "Toyota", "Corolla", "ABC-123", 2020, 50.0, true);
            Car civic = addCar(downtown, "Honda", "Civic", "XYZ-789", 2019, 55.0, true);
            Car bmw = addCar(airport, "BMW", "X5", "BMW-001", 2021, 120.0, true);
            Car tesla = addCar(airport, "Tesla", "Model 3", "TSLA-01", 2022, 150.0, false);
            Car sunny = addCar(marina, "Nissan", "Sunny", "NSR-55", 2018, 40.0, true);
            Car elantra = addCar(marina, "Hyundai", "Elantra", "HYD-77", 2020, 60.0, true);

            Truck truck = new Truck("Ford", "F-150", "TRK-100", 2021, 95.0, true, 1200.0);
            truck.setBranch(airport);
            dao.addTruck(truck);

            LuxuryCar luxury = new LuxuryCar("Mercedes", "S-Class", "LUX-001", 2023, 200.0,
                    true, true);
            luxury.setBranch(marina);
            dao.addLuxuryCar(luxury);

            Customer ali = dao.addCustomer(new Customer("Ali Hassan", "ali@example.com",
                    "011-1111-1111", "LIC-1001", new Address("12 Nile St", "Downtown", "11511")));
            Customer sara = dao.addCustomer(new Customer("Sara Adel", "sara@example.com",
                    "012-2222-2222", "LIC-1002", new Address("5 Palm Ave", "Maadi", "11431")));
            Customer omar = dao.addCustomer(new Customer("Omar Nabil", "omar@example.com", "013-3333-3333", "LIC-1003"));

            Rental r1 = addRental(ali, tesla, daysFromNow(0), daysFromNow(2));
            Rental r2 = addRental(sara, corolla, daysFromNow(0), daysFromNow(3));
            Rental r3 = addRental(omar, bmw, daysFromNow(1), daysFromNow(2));
            Rental r4 = addRental(ali, civic, daysFromNow(0), daysFromNow(5));

            section("2. Retrieve by id");
            System.out.println("Branch   -> " + dao.getBranchById(downtown.getId()));
            System.out.println("Car      -> " + dao.getCarById(corolla.getId()));
            System.out.println("Customer -> " + dao.getCustomerById(ali.getId()));
            System.out.println("Rental   -> " + dao.getRentalById(r1.getId()));

            section("3. List all entities");
            show("Branches", dao.listAllBranches());
            show("Cars", dao.listAllCars());
            show("Customers", dao.listAllCustomers());
            show("Rentals", dao.listAllRentals());

            section("4. Update (only non-null fields are applied)");
            Branch branchPatch = new Branch();
            branchPatch.setId(downtown.getId());
            branchPatch.setPhone("0100-999-0000");
            System.out.println("updateBranch -> " + dao.updateBranch(branchPatch));

            Car carPatch = new Car();
            carPatch.setId(corolla.getId());
            carPatch.setDailyPrice(52.0);
            System.out.println("updateCar -> " + dao.updateCar(carPatch));

            Customer customerPatch = new Customer();
            customerPatch.setId(sara.getId());
            customerPatch.setPhone("012-9999-9999");
            System.out.println("updateCustomer -> " + dao.updateCustomer(customerPatch));

            Rental rentalPatch = new Rental();
            rentalPatch.setId(r2.getId());
            rentalPatch.setTotalCost(400.0);
            System.out.println("updateRental -> " + dao.updateRental(rentalPatch));

            System.out.println("After update branch   -> " + dao.getBranchById(downtown.getId()));
            System.out.println("After update car      -> " + dao.getCarById(corolla.getId()));
            System.out.println("After update customer -> " + dao.getCustomerById(sara.getId()));
            System.out.println("After update rental   -> " + dao.getRentalById(r2.getId()));

            section("5. Create + Delete a temporary record set");
            Branch tempBranch = dao.addBranch(new Branch("Temporary Branch", "Cairo", "000"));
            Car tempCar = new Car("Kia", "Rio", "TMP-000", 2023, 45.0, true);
            tempCar.setBranch(tempBranch);
            tempCar = dao.addCar(tempCar);
            Customer tempCustomer = dao.addCustomer(new Customer("Temp User", "temp@example.com", "000", "LIC-TMP"));
            Rental tempRental = new Rental(daysFromNow(0), daysFromNow(1), null);
            tempRental.setCustomer(tempCustomer);
            tempRental.setCar(tempCar);
            tempRental = dao.addRental(tempRental);

            System.out.println("deleteRental   -> " + dao.deleteRental(tempRental.getId()));
            System.out.println("deleteCar      -> " + dao.deleteCar(tempCar.getId()));
            System.out.println("deleteCustomer -> " + dao.deleteCustomer(tempCustomer.getId()));
            System.out.println("deleteBranch   -> " + dao.deleteBranch(tempBranch.getId()));

            section("6. Untyped Query with casting");
            show("Cars", queries.untypedQueryWithCasting());

            section("7. TypedQuery");
            show("Cars", queries.typedQuery());

            section("8. @NamedQuery (Car.findAll / Car.findByBrand / Car.findAvailable)");
            show("Car.findAll", queries.namedFindAll());
            show("Car.findByBrand(Toyota)", queries.namedFindByBrand("Toyota"));
            show("Car.findAvailable", queries.namedFindAvailable());

            section("9. Named parameter (:price) - cars cheaper than 60");
            show("Cars", queries.findCarsUnderPrice(60.0));

            section("10. Ordinal parameter (?1) - cars in Cairo");
            show("Cars", queries.findCarsByCity("Cairo"));

            section("11. Aggregate queries");
            System.out.println("COUNT cars          = " + queries.countCars());
            System.out.println("SUM rental revenue  = " + queries.totalRevenue());
            System.out.println("AVG daily price     = " + queries.averageDailyPrice());
            System.out.println("MIN daily price     = " + queries.minDailyPrice());
            System.out.println("MAX daily price     = " + queries.maxDailyPrice());

            section("12. GROUP BY - cars per branch");
            for (Object[] row : queries.carsPerBranch()) {
                System.out.println("   " + row[0] + " -> " + row[1] + " car(s)");
            }

            section("13. JOIN over relationship - cars rented by " + ali.getName());
            show("Cars", queries.findCarsRentedByCustomer(ali.getId()));

            section("14. Relationship WHERE - rentals of " + downtown.getName());
            show("Rentals", queries.findRentalsByBranch(downtown.getId()));

            section("15. Business rules");
            Car duplicatePlate = new Car("Toyota", "Corolla", " abc-123 ", 2020, 50.0, true);
            duplicatePlate.setBranch(downtown);
            dao.addCar(duplicatePlate);
            System.out.println("duplicate plate rejected -> " + dao.getLastError());

            Rental badDates = new Rental(daysFromNow(3), daysFromNow(1), null);
            badDates.setCustomer(ali);
            badDates.setCar(sunny);
            dao.addRental(badDates);
            System.out.println("end before start rejected -> " + dao.getLastError());

            Rental overlap = new Rental(daysFromNow(1), daysFromNow(3), null);
            overlap.setCustomer(omar);
            overlap.setCar(tesla);
            dao.addRental(overlap);
            System.out.println("overlapping rental rejected -> " + dao.getLastError());

            Car negativePrice = new Car("Test", "Negative", "NEG-001", 2020, -5.0, true);
            negativePrice.setBranch(marina);
            dao.addCar(negativePrice);
            System.out.println("negative price rejected -> " + dao.getLastError());

            dao.deleteCar(tesla.getId());
            System.out.println("car delete with rentals rejected -> " + dao.getLastError());

            dao.deleteBranch(downtown.getId());
            System.out.println("branch delete with cars rejected -> " + dao.getLastError());

            show("Trucks", queries.findAllTrucks());
            show("Cars by TYPE Truck", queries.findCarsByType("Truck"));
            show("Customers in Downtown", queries.findCustomersByArea("Downtown"));

            System.out.println("\n==================================================");
            System.out.println(" DEMO COMPLETED SUCCESSFULLY");
            System.out.println(" Database file: " + CarRentalDAO.DEFAULT_DB_URL);
            System.out.println("==================================================");
        } finally {
            dao.close();
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void resetDatabaseFile(String dbPath) {
        Path path = Paths.get(dbPath);
        Path recovery = Paths.get(dbPath + "$");
        try {
            boolean deletedDb = Files.deleteIfExists(path);
            boolean deletedRecovery = Files.deleteIfExists(recovery);
            if (deletedDb || deletedRecovery) {
                System.out.println("Deleted existing database file(s): " + path.toAbsolutePath());
            } else {
                System.out.println("No existing database file; starting fresh: " + path.toAbsolutePath());
            }
        } catch (IOException e) {
            System.out.println("WARNING: could not delete database file (" + e.getMessage()
                    + "). Existing data may remain.");
        }
    }

    private static Car addCar(Branch branch, String brand, String model, String plate,
                              int year, double price, boolean available) {
        Car car = new Car(brand, model, plate, year, price, available);
        car.setBranch(branch);
        return dao.addCar(car);
    }

    private static Rental addRental(Customer customer, Car car, Date start, Date end) {
        Rental rental = new Rental(start, end, null);
        rental.setCustomer(customer);
        rental.setCar(car);
        return dao.addRental(rental);
    }

    private static Date daysFromNow(int days) {
        return new Date(System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L);
    }

    private static void section(String title) {
        System.out.println("\n===== " + title + " =====");
    }

    private static void show(String label, List<?> items) {
        System.out.println(label + " (" + items.size() + "):");
        for (Object item : items) {
            System.out.println("   " + item);
        }
    }
}
