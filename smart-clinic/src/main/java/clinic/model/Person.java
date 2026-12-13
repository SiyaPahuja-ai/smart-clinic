package clinic.model;

import clinic.repository.Identifiable;

public abstract class Person implements Identifiable<Integer> {
    private static int counter = 0;            // static member: ids for brand-new in-memory objects
    private int id;
    protected String name, phone;
    protected int age;

    protected Person(String name, int age, String phone) { this(++counter, name, age, phone); }
    protected Person(int id, String name, int age, String phone) {   // constructor chaining
        this.id = id; this.name = name; this.age = age; this.phone = phone;
    }
    public abstract String getRole();
    @Override public Integer getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String n) { this.name = n; }
    public String getPhone() { return phone; }
    public void setPhone(String p) { this.phone = p; }
    public int getAge() { return age; }
    public void setAge(int a) { this.age = a; }
    @Override public String toString() { return getRole() + "#" + id + " " + name; }
}
