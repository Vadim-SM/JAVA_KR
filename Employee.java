package ua.coursework;

import java.math.BigDecimal;

public record Employee(int id, String fullName, String position, BigDecimal salary, int departmentId) {
    public Employee {
        if (fullName == null || fullName.isBlank() || fullName.length() > 150)
            throw new IllegalArgumentException("Ім'я: від 1 до 150 символів");
        if (position == null || position.isBlank() || position.length() > 100)
            throw new IllegalArgumentException("Посада: від 1 до 100 символів");
        if (salary == null || salary.signum() < 0 || salary.compareTo(new BigDecimal("9999999999.99")) > 0)
            throw new IllegalArgumentException("Некоректна зарплата");
    }
}
