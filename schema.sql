CREATE TABLE departments (
  id   SERIAL PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE
);
CREATE TABLE employees (
  id            SERIAL PRIMARY KEY,
  full_name     VARCHAR(150) NOT NULL,
  position      VARCHAR(100) NOT NULL,
  salary        NUMERIC(12,2) NOT NULL CHECK (salary >= 0),
  department_id INTEGER NOT NULL REFERENCES departments(id)
);
INSERT INTO departments (name) VALUES ('Бухгалтерія'), ('ІТ-відділ');
INSERT INTO employees (full_name, position, salary, department_id) VALUES
 ('Коваленко Олена', 'Бухгалтер', 22000, 1),
 ('Шевченко Ігор', 'Програміст', 45000, 2),
 ('Бондар Марія', 'Тестувальник', 32000, 2);
