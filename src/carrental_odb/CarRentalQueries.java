package carrental_odb;

import java.util.ArrayList;
import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Query;
import javax.persistence.TypedQuery;

/**
 * Demonstrates every required JPQL query style against the Car Rental model.
 * All methods are read-only and reuse the EntityManagerFactory of CarRentalDAO.
 */
public class CarRentalQueries {

    private final EntityManagerFactory emf;

    public CarRentalQueries(EntityManagerFactory emf) {
        this.emf = emf;
    }

    // ------------------------------------------------------------------
    // 1) Untyped Query with casting
    // ------------------------------------------------------------------

    public List<Car> untypedQueryWithCasting() {
        EntityManager em = emf.createEntityManager();
        try {
            Query query = em.createQuery("SELECT c FROM Car c");
            List<?> raw = query.getResultList();
            List<Car> cars = new ArrayList<>();
            for (Object row : raw) {
                cars.add((Car) row);
            }
            return cars;
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // 2) TypedQuery
    // ------------------------------------------------------------------

    public List<Car> typedQuery() {
        EntityManager em = emf.createEntityManager();
        try {
            TypedQuery<Car> query = em.createQuery("SELECT c FROM Car c", Car.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // 3) @NamedQuery on Car
    // ------------------------------------------------------------------

    public List<Car> namedFindAll() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createNamedQuery("Car.findAll", Car.class).getResultList();
        } finally {
            em.close();
        }
    }

    public List<Car> namedFindByBrand(String brand) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createNamedQuery("Car.findByBrand", Car.class)
                    .setParameter("brand", brand)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Car> namedFindAvailable() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createNamedQuery("Car.findAvailable", Car.class).getResultList();
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // 4) Named parameter (:price) on a normal JPQL query
    // ------------------------------------------------------------------

    public List<Car> findCarsUnderPrice(double maxPrice) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT c FROM Car c WHERE c.dailyPrice < :price ORDER BY c.dailyPrice",
                    Car.class)
                    .setParameter("price", maxPrice)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // 5) Ordinal parameter (?1)
    // ------------------------------------------------------------------

    public List<Car> findCarsByCity(String city) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT c FROM Car c WHERE c.branch.city = ?1 ORDER BY c.plateNumber",
                    Car.class)
                    .setParameter(1, city)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // 6) Aggregate queries
    // ------------------------------------------------------------------

    public long countCars() {
        EntityManager em = emf.createEntityManager();
        try {
            Number n = (Number) em.createQuery("SELECT COUNT(c) FROM Car c")
                    .getSingleResult();
            return n.longValue();
        } finally {
            em.close();
        }
    }

    public double totalRevenue() {
        EntityManager em = emf.createEntityManager();
        try {
            Object result = em.createQuery("SELECT SUM(r.totalCost) FROM Rental r")
                    .getSingleResult();
            return result == null ? 0.0 : ((Number) result).doubleValue();
        } finally {
            em.close();
        }
    }

    public double averageDailyPrice() {
        return aggregate("SELECT AVG(c.dailyPrice) FROM Car c");
    }

    public double minDailyPrice() {
        return aggregate("SELECT MIN(c.dailyPrice) FROM Car c");
    }

    public double maxDailyPrice() {
        return aggregate("SELECT MAX(c.dailyPrice) FROM Car c");
    }

    private double aggregate(String jpql) {
        EntityManager em = emf.createEntityManager();
        try {
            Object result = em.createQuery(jpql).getSingleResult();
            return result == null ? 0.0 : ((Number) result).doubleValue();
        } finally {
            em.close();
        }
    }

    /** GROUP BY: number of cars per branch. Each row = [branchName, carCount]. */
    @SuppressWarnings("unchecked")
    public List<Object[]> carsPerBranch() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT b.name, COUNT(c) FROM Branch b LEFT JOIN b.cars c "
                            + "GROUP BY b.name ORDER BY b.name")
                    .getResultList();
        } finally {
            em.close();
        }
    }

    // ------------------------------------------------------------------
    // 7) JOIN / relationship queries
    // ------------------------------------------------------------------

    /** Explicit JOIN over the rental -> car relationship. */
    public List<Car> findCarsRentedByCustomer(Long customerId) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT DISTINCT c FROM Rental r JOIN r.car c "
                            + "WHERE r.customer.id = :customerId",
                    Car.class)
                    .setParameter("customerId", customerId)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /** WHERE condition over a relationship path (rental -> car -> branch). */
    public List<Rental> findRentalsByBranch(Long branchId) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT r FROM Rental r WHERE r.car.branch.id = :branchId "
                            + "ORDER BY r.startDate",
                    Rental.class)
                    .setParameter("branchId", branchId)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Truck> findAllTrucks() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery("SELECT t FROM Truck t ORDER BY t.plateNumber", Truck.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Car> findCarsByType(String typeName) {
        String type = typeName == null ? "" : typeName.trim().toLowerCase(java.util.Locale.ROOT);
        String entity;
        if ("car".equals(type)) {
            entity = "Car";
        } else if ("truck".equals(type)) {
            entity = "Truck";
        } else if ("luxurycar".equals(type) || "luxury".equals(type)) {
            entity = "LuxuryCar";
        } else {
            throw new IllegalArgumentException("Unsupported car type: " + typeName);
        }
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT c FROM Car c WHERE TYPE(c) = " + entity + " ORDER BY c.plateNumber",
                    Car.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Customer> findCustomersByArea(String area) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery(
                    "SELECT c FROM Customer c WHERE c.address.area = :area ORDER BY c.name",
                    Customer.class)
                    .setParameter("area", area)
                    .getResultList();
        } finally {
            em.close();
        }
    }
}
