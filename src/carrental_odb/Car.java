package carrental_odb;

import java.util.ArrayList;
import java.util.List;

import javax.persistence.CascadeType;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.OneToMany;

/**
 * A car that belongs to a branch and can be rented.
 */
@Entity
@NamedQueries({
        @NamedQuery(name = "Car.findAll", query = "SELECT c FROM Car c"),
        @NamedQuery(name = "Car.findByBrand", query = "SELECT c FROM Car c WHERE c.brand = :brand"),
        @NamedQuery(name = "Car.findAvailable", query = "SELECT c FROM Car c WHERE c.available = true")
})
public class Car {

    @Id
    @GeneratedValue
    private Long id;

    private String brand;
    private String model;
    private String plateNumber;
    private Integer manufactureYear;
    private Double dailyPrice;
    private Boolean available;

    @ManyToOne
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @OneToMany(mappedBy = "car", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Rental> rentals = new ArrayList<>();

    public Car() {
    }

    public Car(String brand, String model, String plateNumber, Integer manufactureYear,
               Double dailyPrice, Boolean available) {
        this.brand = brand;
        this.model = model;
        this.plateNumber = plateNumber;
        this.manufactureYear = manufactureYear;
        this.dailyPrice = dailyPrice;
        this.available = available;
    }

    public void addRental(Rental rental) {
        rentals.add(rental);
        rental.setCar(this);
    }

    public void removeRental(Rental rental) {
        rentals.remove(rental);
        rental.setCar(null);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getPlateNumber() {
        return plateNumber;
    }

    public void setPlateNumber(String plateNumber) {
        this.plateNumber = plateNumber;
    }

    public Integer getManufactureYear() {
        return manufactureYear;
    }

    public void setManufactureYear(Integer manufactureYear) {
        this.manufactureYear = manufactureYear;
    }

    public Double getDailyPrice() {
        return dailyPrice;
    }

    public void setDailyPrice(Double dailyPrice) {
        this.dailyPrice = dailyPrice;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public List<Rental> getRentals() {
        return rentals;
    }

    public void setRentals(List<Rental> rentals) {
        this.rentals = rentals;
    }

    @Override
    public String toString() {
        return "Car[id=" + id + ", brand=" + brand + ", model=" + model
                + ", plate=" + plateNumber + ", year=" + manufactureYear
                + ", dailyPrice=" + dailyPrice + ", available=" + available + "]";
    }
}
