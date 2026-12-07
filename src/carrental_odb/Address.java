package carrental_odb;

import javax.persistence.Embeddable;

@Embeddable
public class Address {

    private String street;
    private String area;
    private String postalCode;

    public Address() {
    }

    public Address(String street, String area, String postalCode) {
        this.street = street;
        this.area = area;
        this.postalCode = postalCode;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    @Override
    public String toString() {
        return "Address[street=" + street + ", area=" + area + ", postalCode=" + postalCode + "]";
    }
}
