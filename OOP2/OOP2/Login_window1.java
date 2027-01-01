import javax.swing.*;
import java.awt.*;

public class Login_window1 extends JFrame {
    private final JTextField nameField = new JTextField(15);

    public Login_window1() {
        super("登入");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new FlowLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel nameLabel = new JLabel("使用者名稱：");
        nameLabel.setLabelFor(nameField);
        JButton loginButton = new JButton("登入");
        loginButton.addActionListener(e -> login());

        panel.add(nameLabel);
        panel.add(nameField);
        panel.add(loginButton);

        add(panel);
        getRootPane().setDefaultButton(loginButton); // 按 Enter 即可登入

        pack();
        setLocationRelativeTo(null); // 視窗置中
    }

    private void login() {
        String name = nameField.getText().trim();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "請輸入使用者名稱",
                    "提示", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "登入成功，歡迎 " + name);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Login_window1().setVisible(true));
    }
}
