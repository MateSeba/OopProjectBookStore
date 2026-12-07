package ec.edu.espe.projectBookstore.model;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

/**
 * @author Andres
 */
public class Customer {

    private int id;
    private String name;
    private String email;
    private String phone;
    private LocalDate birthDate;
    private String password;
    private Address address;

    public Customer(int id, String name, String email, String phone, LocalDate birthDate, String password, Address address) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        // The setters are used so the validations also apply when the object is created
        setBirthDate(birthDate);
        // Blank = "keep the stored password" (used when a customer is edited without a new password)
        if (password != null && password.isEmpty()) {
            this.password = password;
        } else {
            setPassword(password);
        }
        setAddress(address);
    }
    
    
    /**
     * @return the id
     */
    public int getId() {
        return id;
    }

    /**
     * @param id the id to set
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * @param name the name to set
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * @return the email
     */
    public String getEmail() {
        return email;
    }

    /**
     * @param email the email to set
     */
    public void setEmail(String email) {
        if (email == null || !java.util.regex.Pattern
                .matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$", email)) {
            throw new IllegalArgumentException("Invalid email format");
        }
        this.email = email;
    }

    /**
     * @return the phone
     */
    public String getPhone() {
        return phone;
    }

    /**
     * @param phone the phone to set
     */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * @return the birth date
     */
    public LocalDate getBirthDate() {
        return birthDate;
    }

    /**
     * @param birthDate the birth date to set (the customer must be between 18 and 100 years old)
     */
    public void setBirthDate(LocalDate birthDate) {
        if (birthDate == null || birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no es válida.");
        }
        int years = Period.between(birthDate, LocalDate.now()).getYears();
        if (years < 18 || years > 100) {
            throw new IllegalArgumentException("El cliente debe tener entre 18 y 100 años.");
        }
        this.birthDate = birthDate;
    }

    /** The age is calculated from the birth date, so it is never stored. */
    public int getAge() {
        return birthDate == null ? 0 : Period.between(birthDate, LocalDate.now()).getYears();
    }

    /**
     * @return the password
     */
    public String getPassword() {
        return password;
    }

    /**
     * @param password the password to set
     */
    public void setPassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("The password must have at least 8 characters");
        }
        this.password = password;
    }

    /**
     * @return the address
     */
    public Address getAddress() {
        return address;
    }

    /**
     * @param address the address to set
     */
    public void setAddress(Address address) {
        if (address == null) {
            throw new IllegalArgumentException("The address is invalid");
        }
        this.address = address;
    }

    @Override
    public String toString() {
        return "Customer{id=" + id + ", name=" + name + ", email=" + email
                + ", phone=" + phone + ", birthDate=" + birthDate + ", address=" + address + "}";
    }
    
    public boolean register(List<Customer> customers) {
        if (customers == null) {
            throw new IllegalArgumentException("The customers list is invalid");
        }
        for (Customer customer : customers) {
            if (customer.getEmail().equalsIgnoreCase(this.email)) {
                return false;
            }
        }
        customers.add(this);
        return true;
    }
    
    public static Customer login(List<Customer> customers, String email, String password) {
    if (customers == null || email == null || password == null) {
        return null;
    }
    for (Customer customer : customers) {
        if (customer.getEmail().equalsIgnoreCase(email.trim()) && customer.getPassword().equals(password)) {
            return customer;
            }
    }
    return null;
    }
    
}

