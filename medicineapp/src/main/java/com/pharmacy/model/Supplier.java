package com.pharmacy.model;
public class Supplier {
    private Long id;
    private String name;
    private String contactPerson;
    private String phone;

    public Supplier() {}

    public Supplier(Long id, String name, String contactPerson, String phone) {
        this.id = id;
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Override
    public String toString() {
        return String.format("Поставщик [id=%d, название='%s', контакт='%s', телефон='%s']",
                id, name, contactPerson, phone);
    }
}