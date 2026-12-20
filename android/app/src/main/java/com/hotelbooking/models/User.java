package com.hotelbooking.models;

import org.json.JSONObject;

public class User {

    private final int id;
    private final String username;
    private final String email;
    private final String firstName;
    private final String lastName;
    private final String phone;
    private final String role;

    public User(JSONObject json) {

        id = json.optInt("id");
        username = json.optString("username");
        email = json.optString("email");
        firstName = json.optString("first_name");
        lastName = json.optString("last_name");
        phone = json.optString("phone");
        role = json.optString("role");
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getPhone() {
        return phone;
    }

    public String getRole() {
        return role;
    }

    public String getFullName() {

        String name = (firstName + " " + lastName).trim();

        return name.isEmpty() ? username : name;
    }

    public boolean isManager() {
        return "manager".equals(role);
    }

    public boolean isClient() {
        return "client".equals(role);
    }
}