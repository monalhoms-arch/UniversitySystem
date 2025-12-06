package com.university.models;

import java.sql.Date;

public class Professor {

    private int professorId;
    private int userId;
    private String employeeNumber;
    private String department;
    private String specialization;
    private String phone;
    private String officeLocation;
    private Date hireDate;
    private String fullName;
    private String email;

    public Professor() {
    }

    // Getters and Setters
    public int getProfessorId() {
        return professorId;
    }

    public void setProfessorId(int id) {
        this.professorId = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getEmployeeNumber() {
        return employeeNumber;
    }

    public void setEmployeeNumber(String num) {
        this.employeeNumber = num;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String dept) {
        this.department = dept;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String spec) {
        this.specialization = spec;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getOfficeLocation() {
        return officeLocation;
    }

    public void setOfficeLocation(String loc) {
        this.officeLocation = loc;
    }

    public Date getHireDate() {
        return hireDate;
    }

    public void setHireDate(Date date) {
        this.hireDate = date;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String name) {
        this.fullName = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
