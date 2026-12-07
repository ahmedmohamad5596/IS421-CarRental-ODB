package carrental_odb;

import javax.persistence.Entity;

@Entity
public class LuxuryCar extends Car {

    private Boolean chauffeurAvailable;

    public LuxuryCar() {
    }

    public LuxuryCar(String brand, String model, String plateNumber, Integer manufactureYear,
                     Double dailyPrice, Boolean available, Boolean chauffeurAvailable) {
        super(brand, model, plateNumber, manufactureYear, dailyPrice, available);
        this.chauffeurAvailable = chauffeurAvailable;
    }

    public Boolean getChauffeurAvailable() {
        return chauffeurAvailable;
    }

    public void setChauffeurAvailable(Boolean chauffeurAvailable) {
        this.chauffeurAvailable = chauffeurAvailable;
    }

    @Override
    public String toString() {
        return "LuxuryCar[id=" + getId() + ", brand=" + getBrand() + ", model=" + getModel()
                + ", plate=" + getPlateNumber() + ", year=" + getManufactureYear()
                + ", dailyPrice=" + getDailyPrice() + ", available=" + getAvailable()
                + ", chauffeurAvailable=" + chauffeurAvailable + "]";
    }
}
