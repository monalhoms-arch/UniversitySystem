package com.university.models;

import java.sql.Date;
import java.sql.Timestamp;

public class Attendance {

    private int attendanceId;
    private int enrollmentId;
    private int scheduleId;
    private Date attendanceDate;
    private AttendanceStatus status;
    private String notes;
    private int recordedBy;
    private Timestamp recordedAt;
    private String studentName;
    private String courseName;

    public enum AttendanceStatus {
        PRESENT, ABSENT, LATE, EXCUSED
    }

    public Attendance() {
    }

    // Getters and Setters
    public int getAttendanceId() {
        return attendanceId;
    }

    public void setAttendanceId(int id) {
        this.attendanceId = id;
    }

    public int getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(int id) {
        this.enrollmentId = id;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(int id) {
        this.scheduleId = id;
    }

    public Date getAttendanceDate() {
        return attendanceDate;
    }

    public void setAttendanceDate(Date date) {
        this.attendanceDate = date;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public int getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(int id) {
        this.recordedBy = id;
    }

    public Timestamp getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Timestamp time) {
        this.recordedAt = time;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String name) {
        this.studentName = name;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String name) {
        this.courseName = name;
    }
}
