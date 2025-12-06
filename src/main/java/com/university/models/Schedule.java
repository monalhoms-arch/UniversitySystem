package com.university.models;

import java.sql.Time;

public class Schedule {

    private int scheduleId;
    private int courseId;
    private int professorId;
    private DayOfWeek dayOfWeek;
    private Time startTime;
    private Time endTime;
    private String room;
    private String semester;
    private String academicYear;
    private String courseName;
    private String courseCode;
    private String professorName;

    public enum DayOfWeek {
        SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY
    }

    public Schedule() {
    }

    // Getters and Setters
    public int getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(int id) {
        this.scheduleId = id;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int id) {
        this.courseId = id;
    }

    public int getProfessorId() {
        return professorId;
    }

    public void setProfessorId(int id) {
        this.professorId = id;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(DayOfWeek day) {
        this.dayOfWeek = day;
    }

    public Time getStartTime() {
        return startTime;
    }

    public void setStartTime(Time time) {
        this.startTime = time;
    }

    public Time getEndTime() {
        return endTime;
    }

    public void setEndTime(Time time) {
        this.endTime = time;
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = room;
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

    public String getProfessorName() {
        return professorName;
    }

    public void setProfessorName(String name) {
        this.professorName = name;
    }

    public String getTimeRange() {
        return startTime.toString().substring(0, 5) + " - "
                + endTime.toString().substring(0, 5);
    }
}
