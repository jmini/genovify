package fixture.beans;

import java.util.Objects;

public class Address {

    /**
     * With the number.
     */
    private String street;

    private String city = "Paris";

    public String getStreet() {
        return this.street;
    }

    public Address setStreet(String street) {
        this.street = street;
        return this;
    }

    public String getCity() {
        return this.city;
    }

    public Address setCity(String city) {
        this.city = city;
        return this;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.street, this.city);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Address other = (Address) obj;
        return Objects.equals(this.street, other.street)
                && Objects.equals(this.city, other.city);
    }

    @Override
    public String toString() {
        return "Address [street=" + this.street + ", city=" + this.city + "]";
    }
}
