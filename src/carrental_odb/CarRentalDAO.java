package carrental_odb;

import java.time.Year;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;
import javax.persistence.Persistence;
import javax.persistence.TypedQuery;

/**
 * Data Access Object (DAO) for the Car Rental ObjectDB database.
 *
 * All modifying operations run inside a transaction and follow:
 *   begin -> work -> commit, with rollback on error and a finally that closes
 *   the EntityManager.
 */
public class CarRentalDAO {

    /** Relative path so the database file lives inside the project folder. */
    public static final String DEFAULT_DB_URL = "carrental.odb";

    private final EntityManagerFactory emf;
    private String lastError;

    public CarRentalDAO() {
        this(DEFAULT_DB_URL);
    }

    public CarRentalDAO(String dbUrl) {
        this.emf = Persistence.createEntityManagerFactory(dbUrl);
    }

    public EntityManagerFactory getEntityManagerFactory() {
        return emf;
    }

    public String getLastError() {
        return lastError;
    }

    public void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }

    // ------------------------------------------------------------------
    // Transaction helper
    // ------------------------------------------------------------------

    private <T> T execute(String action, Function<EntityManager, T> work) {
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            lastError = null;
            System.out.println("SUCCESS: " + action);
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            System.out.println("ERROR: " + action + " -> " + lastError);
            return null;
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // Create
    // ------------------------------------------------------------------

    public Branch addBranch(Branch branch) {
        if (branch == null) {
            return fail("Branch is null");
        }
        return execute("add branch " + branch.getName(),
                em -> {
                    validateBranch(branch);
                    em.persist(branch);
                    return branch;
                });
    }

    public Car addCar(Car car) {
        if (car == null) {
            return fail("Car is null");
        }
        return execute("add car " + car.getPlateNumber(),
                em -> {
                    attachBranch(em, car);
                    validateCar(em, car);
                    em.persist(car);
                    return car;
                });
    }

    public Truck addTruck(Truck truck) {
        Car saved = addCar(truck);
        return saved instanceof Truck ? (Truck) saved : null;
    }

    public LuxuryCar addLuxuryCar(LuxuryCar luxuryCar) {
        Car saved = addCar(luxuryCar);
        return saved instanceof LuxuryCar ? (LuxuryCar) saved : null;
    }

    public Customer addCustomer(Customer customer) {
        if (customer == null) {
            return fail("Customer is null");
        }
        return execute("add customer " + customer.getName(),
                em -> {
                    validateCustomer(em, customer);
                    em.persist(customer);
                    return customer;
                });
    }

    public Rental addRental(Rental rental) {
        if (rental == null) {
            return fail("Rental is null");
        }
        return execute("add rental",
                em -> {
                    attachCustomer(em, rental);
                    attachCar(em, rental);
                    validateRental(em, rental);
                    if (rental.getTotalCost() == null) {
                        rental.setTotalCost(calculateCost(rental));
                    }
                    em.persist(rental);
                    em.flush();
                    refreshCarAvailability(em, rental.getCar().getId());
                    return rental;
                });
    }

    // ------------------------------------------------------------------
    // Retrieve (single)
    // ------------------------------------------------------------------

    public Branch getBranchById(Long id) {
        return find(Branch.class, id);
    }

    public Car getCarById(Long id) {
        return find(Car.class, id);
    }

    public Customer getCustomerById(Long id) {
        return find(Customer.class, id);
    }

    public Rental getRentalById(Long id) {
        return find(Rental.class, id);
    }

    private <T> T find(Class<T> type, Long id) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.find(type, id);
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // Retrieve (list all)
    // ------------------------------------------------------------------

    public List<Branch> listAllBranches() {
        return listAll("SELECT b FROM Branch b", Branch.class);
    }

    public List<Car> listAllCars() {
        return listAll("SELECT c FROM Car c", Car.class);
    }

    public List<Customer> listAllCustomers() {
        return listAll("SELECT c FROM Customer c", Customer.class);
    }

    public List<Rental> listAllRentals() {
        return listAll("SELECT r FROM Rental r", Rental.class);
    }

    private <T> List<T> listAll(String jpql, Class<T> type) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(jpql, type).getResultList();
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // Update (only non-null fields are applied)
    // ------------------------------------------------------------------

    public boolean updateBranch(Branch patch) {
        if (patch == null || patch.getId() == null) {
            return falseWithError("Branch patch or id is null");
        }
        return updateBranch(patch.getId(), patch);
    }

    public boolean updateBranch(Long id, Branch patch) {
        if (patch == null) {
            return falseWithError("Branch patch is null");
        }
        return Boolean.TRUE.equals(execute("update branch id=" + id,
                em -> {
                    Branch existing = em.find(Branch.class, id);
                    if (existing == null) {
                        throw new IllegalArgumentException("Branch not found: " + id);
                    }
                    if (patch.getName() != null) {
                        existing.setName(patch.getName());
                    }
                    if (patch.getCity() != null) {
                        existing.setCity(patch.getCity());
                    }
                    if (patch.getPhone() != null) {
                        existing.setPhone(patch.getPhone());
                    }
                    validateBranch(existing);
                    return true;
                }));
    }

    public boolean updateCar(Car patch) {
        if (patch == null || patch.getId() == null) {
            return falseWithError("Car patch or id is null");
        }
        return updateCar(patch.getId(), patch);
    }

    public boolean updateCar(Long id, Car patch) {
        if (patch == null) {
            return falseWithError("Car patch is null");
        }
        return Boolean.TRUE.equals(execute("update car id=" + id,
                em -> {
                    Car existing = em.find(Car.class, id);
                    if (existing == null) {
                        throw new IllegalArgumentException("Car not found: " + id);
                    }
                    if (patch.getBrand() != null) {
                        existing.setBrand(patch.getBrand());
                    }
                    if (patch.getModel() != null) {
                        existing.setModel(patch.getModel());
                    }
                    if (patch.getPlateNumber() != null) {
                        existing.setPlateNumber(patch.getPlateNumber());
                    }
                    if (patch.getManufactureYear() != null) {
                        existing.setManufactureYear(patch.getManufactureYear());
                    }
                    if (patch.getDailyPrice() != null) {
                        existing.setDailyPrice(patch.getDailyPrice());
                    }
                    if (patch.getAvailable() != null) {
                        existing.setAvailable(patch.getAvailable());
                    }
                    if (patch.getBranch() != null && patch.getBranch().getId() != null) {
                        Branch target = em.find(Branch.class, patch.getBranch().getId());
                        if (target == null) {
                            throw new IllegalArgumentException(
                                    "Branch not found: " + patch.getBranch().getId());
                        }
                        existing.setBranch(target);
                    }
                    if (existing instanceof Truck && patch instanceof Truck
                            && ((Truck) patch).getLoadCapacityKg() != null) {
                        ((Truck) existing).setLoadCapacityKg(((Truck) patch).getLoadCapacityKg());
                    }
                    if (existing instanceof LuxuryCar && patch instanceof LuxuryCar
                            && ((LuxuryCar) patch).getChauffeurAvailable() != null) {
                        ((LuxuryCar) existing).setChauffeurAvailable(
                                ((LuxuryCar) patch).getChauffeurAvailable());
                    }
                    validateCar(em, existing);
                    return true;
                }));
    }

    public boolean updateCustomer(Customer patch) {
        if (patch == null || patch.getId() == null) {
            return falseWithError("Customer patch or id is null");
        }
        return updateCustomer(patch.getId(), patch);
    }

    public boolean updateCustomer(Long id, Customer patch) {
        if (patch == null) {
            return falseWithError("Customer patch is null");
        }
        return Boolean.TRUE.equals(execute("update customer id=" + id,
                em -> {
                    Customer existing = em.find(Customer.class, id);
                    if (existing == null) {
                        throw new IllegalArgumentException("Customer not found: " + id);
                    }
                    if (patch.getName() != null) {
                        existing.setName(patch.getName());
                    }
                    if (patch.getEmail() != null) {
                        existing.setEmail(patch.getEmail());
                    }
                    if (patch.getPhone() != null) {
                        existing.setPhone(patch.getPhone());
                    }
                    if (patch.getLicenseNumber() != null) {
                        existing.setLicenseNumber(patch.getLicenseNumber());
                    }
                    if (patch.getAddress() != null) {
                        existing.setAddress(patch.getAddress());
                    }
                    validateCustomer(em, existing);
                    return true;
                }));
    }

    public boolean updateRental(Rental patch) {
        if (patch == null || patch.getId() == null) {
            return falseWithError("Rental patch or id is null");
        }
        return updateRental(patch.getId(), patch);
    }

    public boolean updateRental(Long id, Rental patch) {
        if (patch == null) {
            return falseWithError("Rental patch is null");
        }
        return Boolean.TRUE.equals(execute("update rental id=" + id,
                em -> {
                    Rental existing = em.find(Rental.class, id);
                    if (existing == null) {
                        throw new IllegalArgumentException("Rental not found: " + id);
                    }
                    Long oldCarId = existing.getCar() == null ? null : existing.getCar().getId();
                    if (patch.getStartDate() != null) {
                        existing.setStartDate(patch.getStartDate());
                    }
                    if (patch.getEndDate() != null) {
                        existing.setEndDate(patch.getEndDate());
                    }
                    if (patch.getTotalCost() != null) {
                        existing.setTotalCost(patch.getTotalCost());
                    }
                    if (patch.getCustomer() != null && patch.getCustomer().getId() != null) {
                        Customer target = em.find(Customer.class, patch.getCustomer().getId());
                        if (target == null) {
                            throw new IllegalArgumentException(
                                    "Customer not found: " + patch.getCustomer().getId());
                        }
                        existing.setCustomer(target);
                    }
                    if (patch.getCar() != null && patch.getCar().getId() != null) {
                        Car target = em.find(Car.class, patch.getCar().getId());
                        if (target == null) {
                            throw new IllegalArgumentException(
                                    "Car not found: " + patch.getCar().getId());
                        }
                        existing.setCar(target);
                    }
                    validateRental(em, existing);
                    em.flush();
                    refreshCarAvailability(em, oldCarId);
                    Long newCarId = existing.getCar() == null ? null : existing.getCar().getId();
                    if (!Objects.equals(oldCarId, newCarId)) {
                        refreshCarAvailability(em, newCarId);
                    }
                    return true;
                }));
    }

    // ------------------------------------------------------------------
    // Delete
    // ------------------------------------------------------------------

    public boolean deleteBranch(Long id) {
        return Boolean.TRUE.equals(execute("delete branch id=" + id,
                em -> {
                    Branch branch = em.find(Branch.class, id);
                    if (branch == null) {
                        throw new IllegalArgumentException("Branch not found: " + id);
                    }
                    long cars = count(em, "SELECT COUNT(c) FROM Car c WHERE c.branch.id = :id", id);
                    if (cars > 0) {
                        throw new IllegalArgumentException(
                                "Branch has " + cars + " car(s); delete them first");
                    }
                    em.remove(branch);
                    return true;
                }));
    }

    public boolean deleteCar(Long id) {
        return Boolean.TRUE.equals(execute("delete car id=" + id,
                em -> {
                    Car car = em.find(Car.class, id);
                    if (car == null) {
                        throw new IllegalArgumentException("Car not found: " + id);
                    }
                    long rentals = count(em,
                            "SELECT COUNT(r) FROM Rental r WHERE r.car.id = :id", id);
                    if (rentals > 0) {
                        throw new IllegalArgumentException(
                                "Car has " + rentals + " rental(s); delete them first");
                    }
                    em.remove(car);
                    return true;
                }));
    }

    public boolean deleteCustomer(Long id) {
        return Boolean.TRUE.equals(execute("delete customer id=" + id,
                em -> {
                    Customer customer = em.find(Customer.class, id);
                    if (customer == null) {
                        throw new IllegalArgumentException("Customer not found: " + id);
                    }
                    long rentals = count(em,
                            "SELECT COUNT(r) FROM Rental r WHERE r.customer.id = :id", id);
                    if (rentals > 0) {
                        throw new IllegalArgumentException(
                                "Customer has " + rentals + " rental(s); delete them first");
                    }
                    em.remove(customer);
                    return true;
                }));
    }

    public boolean deleteRental(Long id) {
        return Boolean.TRUE.equals(execute("delete rental id=" + id,
                em -> {
                    Rental rental = em.find(Rental.class, id);
                    if (rental == null) {
                        throw new IllegalArgumentException("Rental not found: " + id);
                    }
                    Long carId = rental.getCar() == null ? null : rental.getCar().getId();
                    em.remove(rental);
                    em.flush();
                    refreshCarAvailability(em, carId);
                    return true;
                }));
    }

    // ------------------------------------------------------------------
    // Business rules
    // ------------------------------------------------------------------

    private void validateBranch(Branch branch) {
        if (isBlank(branch.getName())) {
            throw new IllegalArgumentException("Branch name is required");
        }
        if (isBlank(branch.getCity())) {
            throw new IllegalArgumentException("Branch city is required");
        }
    }

    private void validateCar(EntityManager em, Car car) {
        if (isBlank(car.getBrand())) {
            throw new IllegalArgumentException("Car brand is required");
        }
        if (isBlank(car.getModel())) {
            throw new IllegalArgumentException("Car model is required");
        }
        if (isBlank(car.getPlateNumber())) {
            throw new IllegalArgumentException("Car plate number is required");
        }
        int currentYear = Year.now().getValue();
        if (car.getManufactureYear() != null
                && (car.getManufactureYear() < 1980 || car.getManufactureYear() > currentYear + 1)) {
            throw new IllegalArgumentException(
                    "Manufacture year must be between 1980 and " + (currentYear + 1));
        }
        if (car.getDailyPrice() != null && car.getDailyPrice() <= 0) {
            throw new IllegalArgumentException("Daily price must be greater than 0");
        }
        String plate = normalize(car.getPlateNumber());
        List<Car> cars = em.createQuery("SELECT c FROM Car c", Car.class).getResultList();
        for (Car other : cars) {
            if (sameId(car.getId(), other.getId())) {
                continue;
            }
            if (plate.equals(normalize(other.getPlateNumber()))) {
                throw new IllegalArgumentException(
                        "Car plate number already exists: " + car.getPlateNumber().trim());
            }
        }
    }

    private void validateCustomer(EntityManager em, Customer customer) {
        if (isBlank(customer.getName())) {
            throw new IllegalArgumentException("Customer name is required");
        }
        String license = normalize(customer.getLicenseNumber());
        String email = normalize(customer.getEmail());
        List<Customer> customers = em.createQuery("SELECT c FROM Customer c", Customer.class)
                .getResultList();
        for (Customer other : customers) {
            if (sameId(customer.getId(), other.getId())) {
                continue;
            }
            if (license != null && license.equals(normalize(other.getLicenseNumber()))) {
                throw new IllegalArgumentException(
                        "Customer license number already exists: "
                                + customer.getLicenseNumber().trim());
            }
            if (email != null && email.equals(normalize(other.getEmail()))) {
                throw new IllegalArgumentException(
                        "Customer email already exists: " + customer.getEmail().trim());
            }
        }
    }

    private void validateRental(EntityManager em, Rental rental) {
        if (rental.getCar() == null) {
            throw new IllegalArgumentException("Rental requires a car");
        }
        if (rental.getCustomer() == null) {
            throw new IllegalArgumentException("Rental requires a customer");
        }
        if (rental.getStartDate() != null && rental.getEndDate() != null
                && rental.getEndDate().before(rental.getStartDate())) {
            throw new IllegalArgumentException("Rental end date must not be before start date");
        }
        if (rental.getStartDate() == null || rental.getEndDate() == null
                || rental.getCar().getId() == null) {
            return;
        }
        String jpql = "SELECT COUNT(r) FROM Rental r WHERE r.car.id = :carId "
                + "AND r.startDate <= :endDate AND r.endDate >= :startDate";
        if (rental.getId() != null) {
            jpql += " AND r.id <> :rentalId";
        }
        TypedQuery<Long> query = em.createQuery(jpql, Long.class)
                .setParameter("carId", rental.getCar().getId())
                .setParameter("startDate", rental.getStartDate())
                .setParameter("endDate", rental.getEndDate());
        if (rental.getId() != null) {
            query.setParameter("rentalId", rental.getId());
        }
        if (query.getSingleResult() > 0) {
            throw new IllegalArgumentException(
                    "Car has an overlapping rental for the requested period");
        }
    }

    private void refreshCarAvailability(EntityManager em, Long carId) {
        if (carId == null) {
            return;
        }
        Car car = em.find(Car.class, carId);
        if (car == null) {
            return;
        }
        Date now = new Date();
        TypedQuery<Long> query = em.createQuery(
                "SELECT COUNT(r) FROM Rental r WHERE r.car.id = :carId "
                        + "AND r.startDate <= :now AND r.endDate >= :now",
                Long.class)
                .setParameter("carId", carId)
                .setParameter("now", now);
        car.setAvailable(query.getSingleResult() == 0);
    }

    private long count(EntityManager em, String jpql, Long id) {
        return em.createQuery(jpql, Long.class).setParameter("id", id).getSingleResult();
    }

    private static boolean sameId(Long first, Long second) {
        return first != null && first.equals(second);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed.toLowerCase(Locale.ROOT);
    }

    private <T> T fail(String message) {
        lastError = message;
        System.out.println("ERROR: " + message);
        return null;
    }

    private boolean falseWithError(String message) {
        lastError = message;
        System.out.println("ERROR: " + message);
        return false;
    }

    // ------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------

    private void attachBranch(EntityManager em, Car car) {
        if (car.getBranch() != null && car.getBranch().getId() != null) {
            Branch managed = em.find(Branch.class, car.getBranch().getId());
            if (managed == null) {
                throw new IllegalArgumentException(
                        "Branch not found: " + car.getBranch().getId());
            }
            car.setBranch(managed);
        }
    }

    private void attachCustomer(EntityManager em, Rental rental) {
        if (rental.getCustomer() == null || rental.getCustomer().getId() == null) {
            throw new IllegalArgumentException("Rental requires a persisted customer");
        }
        Customer managed = em.find(Customer.class, rental.getCustomer().getId());
        if (managed == null) {
            throw new IllegalArgumentException(
                    "Customer not found: " + rental.getCustomer().getId());
        }
        rental.setCustomer(managed);
    }

    private void attachCar(EntityManager em, Rental rental) {
        if (rental.getCar() == null || rental.getCar().getId() == null) {
            throw new IllegalArgumentException("Rental requires a persisted car");
        }
        Car managed = em.find(Car.class, rental.getCar().getId());
        if (managed == null) {
            throw new IllegalArgumentException("Car not found: " + rental.getCar().getId());
        }
        rental.setCar(managed);
    }

    private Double calculateCost(Rental rental) {
        if (rental.getStartDate() == null || rental.getEndDate() == null
                || rental.getCar() == null || rental.getCar().getDailyPrice() == null) {
            return null;
        }
        long diff = rental.getEndDate().getTime() - rental.getStartDate().getTime();
        long days = diff / (1000L * 60 * 60 * 24);
        if (days < 1) {
            days = 1;
        }
        return days * rental.getCar().getDailyPrice();
    }
}
