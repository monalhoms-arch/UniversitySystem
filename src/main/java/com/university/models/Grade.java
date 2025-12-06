package com.university.models;

import java.sql.Timestamp;

public class Grade {

    private int enrollmentId;
    private int studentId;
    private int courseId;
    private String semester;
    private String academicYear;
    private Double grade;
    private EnrollmentStatus status;
    private Timestamp enrollmentDate;
    private String courseName;
    private String courseCode;
    private int credits;
    private String studentName;
    private Double midtermScore;
    private Double finalScore;

    public enum EnrollmentStatus {
        ENROLLED, COMPLETED, FAILED, WITHDRAWN
    }

    public Grade() {
        this.status = EnrollmentStatus.ENROLLED;
    }

    // Getters and Setters
    public int getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(int id) {
        this.enrollmentId = id;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int id) {
        this.studentId = id;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int id) {
        this.courseId = id;
    }

    public String getSemester() {
        return semester;
    }

    public void setSemester(String sem) {
        this.semester = sem;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String year) {
        this.academicYear = year;
    }

    public Double getGrade() {
        return grade;
    }

    public void setGrade(Double grade) {
        this.grade = grade;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public Timestamp getEnrollmentDate() {
        return enrollmentDate;
    }

    public void setEnrollmentDate(Timestamp date) {
        this.enrollmentDate = date;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String name) {
        this.courseName = name;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String code) {
        this.courseCode = code;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String name) {
        this.studentName = name;
    }

    public Double getMidtermScore() {
        return midtermScore;
    }

    public void setMidtermScore(Double score) {
        this.midtermScore = score;
    }

    public Double getFinalScore() {
        return finalScore;
    }

    public void setFinalScore(Double score) {
        this.finalScore = score;
    }

    public boolean isPassed() {
        return grade != null && grade >= 10.0;
    }

    public double getGradePoints() {
        if (grade == null || !isPassed()) {
            return 0.0;
        }
        return grade * credits;
    }
}
