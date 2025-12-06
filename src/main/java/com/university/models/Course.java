package com.university.models;

public class Course {

    private int courseId;
    private String courseCode;
    private String courseNameAr;
    private String courseNameFr;
    private String courseNameEn;
    private int credits;
    private String department;
    private int semester;
    private String descriptionAr;
    private String descriptionFr;
    private String descriptionEn;
    private boolean isMandatory;
    private String professorName;
    private int professorId;

    public Course() {
        this.isMandatory = true;
        this.credits = 6;
    }

    // Getters and Setters
    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int id) {
        this.courseId = id;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String code) {
        this.courseCode = code;
    }

    public String getCourseNameAr() {
        return courseNameAr;
    }

    public void setCourseNameAr(String name) {
        this.courseNameAr = name;
    }

    public String getCourseNameFr() {
        return courseNameFr;
    }

    public void setCourseNameFr(String name) {
        this.courseNameFr = name;
    }

    public String getCourseNameEn() {
        return courseNameEn;
    }

    public void setCourseNameEn(String name) {
        this.courseNameEn = name;
    }

    public String getCourseName(String lang) {
        if ("ar".equals(lang)) {
            return courseNameAr;
        }
        if ("fr".equals(lang)) {
            return courseNameFr;
        }
        if ("en".equals(lang)) {
            return courseNameEn;
        }
        return courseNameAr;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String dept) {
        this.department = dept;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int sem) {
        this.semester = sem;
    }

    public String getDescriptionAr() {
        return descriptionAr;
    }

    public void setDescriptionAr(String desc) {
        this.descriptionAr = desc;
    }

    public String getDescriptionFr() {
        return descriptionFr;
    }

    public void setDescriptionFr(String desc) {
        this.descriptionFr = desc;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    public void setDescriptionEn(String desc) {
        this.descriptionEn = desc;
    }

    public boolean isMandatory() {
        return isMandatory;
    }

    public void setMandatory(boolean mandatory) {
        this.isMandatory = mandatory;
    }

    public String getProfessorName() {
        return professorName;
    }

    public void setProfessorName(String name) {
        this.professorName = name;
    }

    public int getProfessorId() {
        return professorId;
    }

    public void setProfessorId(int id) {
        this.professorId = id;
    }
}
