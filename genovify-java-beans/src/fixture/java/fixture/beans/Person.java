package fixture.beans;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Someone.
 */
public class Person {

    private String name;

    private boolean active = true;

    private List<Address> addresses = new ArrayList<>();

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isActive() {
        return this.active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<Address> getAddresses() {
        return this.addresses;
    }

    public void setAddresses(List<Address> addresses) {
        this.addresses = addresses;
    }

    public void addAddress(Address address) {
        this.addresses.add(address);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.name, this.active, this.addresses);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Person other = (Person) obj;
        return Objects.equals(this.name, other.name)
                && this.active == other.active
                && Objects.equals(this.addresses, other.addresses);
    }

    @Override
    public String toString() {
        return "Person [name=" + this.name + ", active=" + this.active + ", addresses=" + this.addresses + "]";
    }
}
