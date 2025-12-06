/*package com.university.client;

import javax.swing.*;
import java.awt.*;

class StudentDashboardPanel extends JPanel {
    public StudentDashboardPanel(UniversityClient client) {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Student Dashboard", SwingConstants.CENTER);
        label.setFont(new Font("Arial", Font.BOLD, 32));
        add(label, BorderLayout.CENTER);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> client.getCardLayout().show(client.getMainPanel(), "LOGIN"));
        add(logoutBtn, BorderLayout.SOUTH);
    }
}

class TeacherDashboardPanel extends JPanel {
    public TeacherDashboardPanel(UniversityClient client) {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Teacher Dashboard", SwingConstants.CENTER);
        label.setFont(new Font("Arial", Font.BOLD, 32));
        add(label, BorderLayout.CENTER);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> client.getCardLayout().show(client.getMainPanel(), "LOGIN"));
        add(logoutBtn, BorderLayout.SOUTH);
    }
}
*/