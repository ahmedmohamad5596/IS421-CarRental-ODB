package carrental_odb;

import javax.persistence.Entity;

@Entity
public class Truck extends Car {

    private Double loadCapacityKg;

    public Truck() {
    }

    public Truck(String brand, String model, String plateNumber, Integer manufactureYear,
                 Double dailyPrice, Boolean available, Double loadCapacityKg) {
        super(brand, model, plateNumber, manufactureYear, dailyPrice, available);
        this.loadCapacityKg = loadCapacityKg;
    }

    public Double getLoadCapacityKg() {
        return loadCapacityKg;
    }

    public void setLoadCapacityKg(Double loadCapacityKg) {
        this.loadCapacityKg = loadCapacityKg;
    }

    @Override
    public String toString() {
        return "Truck[id=" + getId() + ", brand=" + getBrand() + ", model=" + getModel()
                + ", plate=" + getPlateNumber() + ", year=" + getManufactureYear()
                + ", dailyPrice=" + getDailyPrice() + ", available=" + getAvailable()
                + ", loadCapacityKg=" + loadCapacityKg + "]";
    }
}
