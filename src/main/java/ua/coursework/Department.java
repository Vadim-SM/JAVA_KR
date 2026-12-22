package ua.coursework;

public record Department(int id, String name) {
    @Override public String toString() { return name; }
}
