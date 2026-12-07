package carrental_odb;

import java.util.List;
import java.util.function.Function;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;
import javax.persistence.Persistence;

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

    public CarRentalDAO() {
        this(DEFAULT_DB_URL);
    }

    public CarRentalDAO(String dbUrl) {
        this.emf = Persistence.createEntityManagerFactory(dbUrl);
    }

    public EntityManagerFactory getEntityManagerFactory() {
        return emf;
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
            System.out.println("SUCCESS: " + action);
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            System.out.println("ERROR: " + action + " -> " + e.getMessage());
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
            System.out.println("ERROR: addBranch -> branch is null");
            return null;
        }
        return execute("add branch " + branch.getName(),
                em -> {
                    em.persist(branch);
                    return branch;
                });
    }

    public Car addCar(Car car) {
        if (car == null) {
            System.out.println("ERROR: addCar -> car is null");
            return null;
        }
        return execute("add car " + car.getPlateNumber(),
                em -> {
                    attachBranch(em, car);
                    em.persist(car);
                    return car;
                });
    }

    public Customer addCustomer(Customer customer) {
        if (customer == null) {
            System.out.println("ERROR: addCustomer -> customer is null");
            return null;
        }
        return execute("add customer " + customer.getName(),
                em -> {
                    em.persist(customer);
                    return customer;
                });
    }

    public Rental addRental(Rental rental) {
        if (rental == null) {
            System.out.println("ERROR: addRental -> rental is null");
            return null;
        }
        return execute("add rental",
                em -> {
                    attachCustomer(em, rental);
                    attachCar(em, rental);
                    if (rental.getTotalCost() == null) {
                        rental.setTotalCost(calculateCost(rental));
                    }
                    em.persist(rental);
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
            System.out.println("ERROR: updateBranch -> patch or id is null");
            return false;
        }
        return updateBranch(patch.getId(), patch);
    }

    public boolean updateBranch(Long id, Branch patch) {
        if (patch == null) {
            System.out.println("ERROR: updateBranch -> patch is null");
            return false;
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
                    return true;
                }));
    }

    public boolean updateCar(Car patch) {
        if (patch == null || patch.getId() == null) {
            System.out.println("ERROR: updateCar -> patch or id is null");
            return false;
        }
        return updateCar(patch.getId(), patch);
    }

    public boolean updateCar(Long id, Car patch) {
        if (patch == null) {
            System.out.println("ERROR: updateCar -> patch is null");
            return false;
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
                    return true;
                }));
    }

    public boolean updateCustomer(Customer patch) {
        if (patch == null || patch.getId() == null) {
            System.out.println("ERROR: updateCustomer -> patch or id is null");
            return false;
        }
        return updateCustomer(patch.getId(), patch);
    }

    public boolean updateCustomer(Long id, Customer patch) {
        if (patch == null) {
            System.out.println("ERROR: updateCustomer -> patch is null");
            return false;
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
                    return true;
                }));
    }

    public boolean updateRental(Rental patch) {
        if (patch == null || patch.getId() == null) {
            System.out.println("ERROR: updateRental -> patch or id is null");
            return false;
        }
        return updateRental(patch.getId(), patch);
    }

    public boolean updateRental(Long id, Rental patch) {
        if (patch == null) {
            System.out.println("ERROR: updateRental -> patch is null");
            return false;
        }
        return Boolean.TRUE.equals(execute("update rental id=" + id,
                em -> {
                    Rental existing = em.find(Rental.class, id);
                    if (existing == null) {
                        throw new IllegalArgumentException("Rental not found: " + id);
                    }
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
                    return true;
                }));
    }

    // ------------------------------------------------------------------
    // Delete
    // ------------------------------------------------------------------

    public boolean deleteBranch(Long id) {
        return Boolean.TRUE.equals(execute("delete branch id=" + id,
                em -> removeOrFail(em, Branch.class, id)));
    }

    public boolean deleteCar(Long id) {
        return Boolean.TRUE.equals(execute("delete car id=" + id,
                em -> removeOrFail(em, Car.class, id)));
    }

    public boolean deleteCustomer(Long id) {
        return Boolean.TRUE.equals(execute("delete customer id=" + id,
                em -> removeOrFail(em, Customer.class, id)));
    }

    public boolean deleteRental(Long id) {
        return Boolean.TRUE.equals(execute("delete rental id=" + id,
                em -> removeOrFail(em, Rental.class, id)));
    }

    private <T> boolean removeOrFail(EntityManager em, Class<T> type, Long id) {
        T entity = em.find(type, id);
        if (entity == null) {
            throw new IllegalArgumentException(type.getSimpleName() + " not found: " + id);
        }
        em.remove(entity);
        return true;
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
