/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.university.messaging;


public enum MessageType {
    DIRECT_MESSAGE("رسالة مباشرة"),
    COURSE_ANNOUNCEMENT("إعلان مادة"),
    DEPARTMENT_NEWS("أخبار قسم"),
    UNIVERSITY_NEWS("أخبار جامعة"),
    ASSIGNMENT_NOTICE("إشعار واجب"),
    EXAM_NOTIFICATION("إشعار امتحان"),
    GRADE_NOTIFICATION("إشعار علامة"),
    SYSTEM_ALERT("تنبيه نظام");
    
    private final String arabicName;
    
    MessageType(String arabicName) {
        this.arabicName = arabicName;
    }
    
    public String getArabicName() {
        return arabicName;
    }
}