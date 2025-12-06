package com.university.client;

import com.university.i18n.LanguageManager;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * مدير واجهة المستخدم - يفصل منطق الواجهة عن المنطق التجاري
 */
public class AppUIManager {
    private final UniversityClient client;
    private final LanguageManager langManager;
    
    public AppUIManager(UniversityClient client) {
        this.client = client;
        this.langManager = LanguageManager.getInstance();
    }
    
    public void showError(String message) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(client, message, 
                langManager.get("msg.error"), JOptionPane.ERROR_MESSAGE);
        });
    }
    
    public void showSuccess(String message) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(client, message, 
                langManager.get("msg.success"), JOptionPane.INFORMATION_MESSAGE);
        });
    }
    
    public void showConfirmation(String message, Runnable onConfirm) {
        SwingUtilities.invokeLater(() -> {
            int result = JOptionPane.showConfirmDialog(client, message, 
                langManager.get("msg.confirm"), JOptionPane.YES_NO_OPTION);
            if (result == JOptionPane.YES_OPTION) {
                onConfirm.run();
            }
        });
    }
    
    public JButton createStyledButton(String text, Color background, Runnable action) {
        JButton button = new JButton(text);
        button.setBackground(background);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> action.run());
        return button;
    }
    
    public JPanel createCardPanel(String title, String value, Color color, String emoji) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 2),
            BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        JPanel headerPanel = new JPanel(new FlowLayout(
            langManager.isRTL() ? FlowLayout.RIGHT : FlowLayout.LEFT
        ));
        headerPanel.setBackground(color);

        JLabel emojiLabel = new JLabel(emoji);
        emojiLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
        emojiLabel.setForeground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setForeground(Color.WHITE);

        if (langManager.isRTL()) {
            headerPanel.add(emojiLabel);
            headerPanel.add(Box.createRigidArea(new Dimension(10, 0)));
            headerPanel.add(titleLabel);
        } else {
            headerPanel.add(titleLabel);
            headerPanel.add(Box.createRigidArea(new Dimension(10, 0)));
            headerPanel.add(emojiLabel);
        }

        JLabel valueLabel = new JLabel(value, SwingConstants.CENTER);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 36));
        valueLabel.setForeground(color);

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);

        return card;
    }
    
    public JLabel createStatLabel(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 16));
        label.setForeground(color);
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 2),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        return label;
    }

    public JTextField createStyledTextField(int columns) {
        JTextField textField = new JTextField(columns);
        textField.setFont(new Font("Arial", Font.PLAIN, 14));
        textField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(189, 195, 199)),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        return textField;
    }

    public JPasswordField createStyledPasswordField(int columns) {
        JPasswordField passwordField = new JPasswordField(columns);
        passwordField.setFont(new Font("Arial", Font.PLAIN, 14));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(189, 195, 199)),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        return passwordField;
    }

    public JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.setRowHeight(35);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.getTableHeader().setBackground(new Color(52, 73, 94));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(52, 152, 219));
        table.setSelectionForeground(Color.WHITE);

        table.setComponentOrientation(
            langManager.isRTL() ? 
            ComponentOrientation.RIGHT_TO_LEFT : 
            ComponentOrientation.LEFT_TO_RIGHT
        );

        return table;
    }

    public JScrollPane createStyledScrollPane(Component component) {
        JScrollPane scrollPane = new JScrollPane(component);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    public JPanel createFormPanel(String title, Component... components) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(189, 195, 199), 1),
            BorderFactory.createEmptyBorder(20, 30, 20, 30)
        ));

        if (title != null) {
            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
            titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            panel.add(titleLabel);
            panel.add(Box.createRigidArea(new Dimension(0, 20)));
        }

        for (Component component : components) {
            panel.add(component);
            panel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        return panel;
    }

    public void showWarning(String message) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(client, message, 
                "تحذير", JOptionPane.WARNING_MESSAGE);
        });
    }

    public void showInfo(String message) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(client, message, 
                "معلومات", JOptionPane.INFORMATION_MESSAGE);
        });
    }
}