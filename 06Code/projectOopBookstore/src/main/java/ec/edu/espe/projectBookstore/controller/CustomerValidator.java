package ec.edu.espe.projectBookstore.controller;

import ec.edu.espe.projectBookstore.model.Address;
import ec.edu.espe.projectBookstore.model.Customer;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public final class CustomerValidator {

    private static final Pattern NAME = Pattern.compile("^[\\p{L} .'-]{3,60}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^0\\d{9}$");
    private static final int MIN_AGE = 18;
    private static final int MAX_AGE = 100;
    private static final int MIN_PASSWORD = 8;

    private CustomerValidator() { }

    public static void validate(Customer customer, boolean checkPassword) {
        List<String> errors = errors(customer, checkPassword);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
    }

    public static List<String> errors(Customer customer, boolean checkPassword) {
        List<String> errors = new ArrayList<>();
        if (customer == null) {
            errors.add("El cliente no puede ser nulo.");
            return errors;
        }

        String name = customer.getName() == null ? "" : customer.getName().trim();
        if (name.isEmpty()) {
            errors.add("El nombre no puede estar vacío.");
        } else if (!NAME.matcher(name).matches()) {
            errors.add("El nombre debe tener entre 3 y 60 letras (sin números).");
        }

        String email = customer.getEmail() == null ? "" : customer.getEmail().trim();
        if (!EMAIL.matcher(email).matches()) {
            errors.add("El correo no es válido.");
        }

        String phone = customer.getPhone() == null ? "" : customer.getPhone().trim();
        if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) {
            errors.add("El teléfono debe tener 10 dígitos y empezar con 0 (ej. 0991112233).");
        }

        LocalDate birthDate = customer.getBirthDate();
        if (birthDate == null) {
            errors.add("Selecciona la fecha de nacimiento.");
        } else if (birthDate.isAfter(LocalDate.now())) {
            errors.add("La fecha de nacimiento no puede ser futura.");
        } else {
            int age = Period.between(birthDate, LocalDate.now()).getYears();
            if (age < MIN_AGE || age > MAX_AGE) {
                errors.add("La edad debe estar entre " + MIN_AGE + " y " + MAX_AGE + " años.");
            }
        }

        Address address = customer.getAddress();
        if (address == null || isBlank(address.getMainStreet())) {
            errors.add("La calle principal es obligatoria.");
        }
        if (address == null || isBlank(address.getSector())) {
            errors.add("El sector es obligatorio.");
        }

        if (checkPassword && !strongPassword(customer.getPassword())) {
            errors.add("La contraseña debe tener mínimo " + MIN_PASSWORD + " caracteres, con letras y números.");
        }
        return errors;
    }

    static void checkPassword(String password) {
        if (!strongPassword(password)) {
            throw new IllegalArgumentException("La contraseña debe tener mínimo " + MIN_PASSWORD
                    + " caracteres, con letras y números.");
        }
    }

    private static boolean strongPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD) {
            return false;
        }
        boolean letter = false;
        boolean digit = false;
        for (char c : password.toCharArray()) {
            letter |= Character.isLetter(c);
            digit |= Character.isDigit(c);
        }
        return letter && digit;
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}

