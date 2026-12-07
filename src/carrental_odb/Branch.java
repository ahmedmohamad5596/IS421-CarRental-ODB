package carrental_odb;

import java.util.ArrayList;
import java.util.List;

import javax.persistence.CascadeType;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.OneToMany;

/**
 * A branch office of the car rental company.
 */
@Entity
public class Branch {

    @Id
    @GeneratedValue
    private Long id;

    private String name;
    private String city;
    private String phone;

    @OneToMany(mappedBy = "branch", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Car> cars = new ArrayList<>();

    public Branch() {
    }

    public Branch(String name, String city, String phone) {
        this.name = name;
        this.city = city;
        this.phone = phone;
    }

    public void addCar(Car car) {
        cars.add(car);
        car.setBranch(this);
    }

    public void removeCar(Car car) {
        cars.remove(car);
        car.setBranch(null);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public List<Car> getCars() {
        return cars;
    }

    public void setCars(List<Car> cars) {
        this.cars = cars;
    }

    @Override
    public String toString() {
        return "Branch[id=" + id + ", name=" + name + ", city=" + city + ", phone=" + phone + "]";
    }
}
