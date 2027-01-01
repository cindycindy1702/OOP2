import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import javax.swing.*;

public class Extend2Client extends JFrame {
    private DicePanel[] dice = new DicePanel[4];  // 0,1 玩家; 2,3 莊家
    private JLabel lblMsg = new JLabel("請下注後按「擲骰子」", JLabel.CENTER);
    private JLabel lblScore = new JLabel("勝0 敗0 和0", JLabel.CENTER);
    private JLabel lblChips = new JLabel("籌碼：100", JLabel.CENTER);
    // 參數：初始值、最小值、最大值、間距
    private SpinnerNumberModel betModel = new SpinnerNumberModel(10, 1, 100, 1);
    private JSpinner spnBet = new JSpinner(betModel);
    private JButton btnRoll = new JButton("擲骰子");
    private int win, lose, tie;
    private BufferedReader in;
    private PrintWriter out;

    @SuppressWarnings("resource")              // 連線需保持到視窗關閉
    public Extend2Client(String host) throws IOException {
        super("網路骰子對戰");
        Socket s = new Socket(host, 2525);            // 連上伺服器
        in = new BufferedReader(
                 new InputStreamReader(s.getInputStream(), "UTF-8"));
        out = new PrintWriter(new OutputStreamWriter(
                 s.getOutputStream(), "UTF-8"), true);   // 自動 flush

        JPanel board = new JPanel(new GridLayout(2, 3, 12, 12));
        board.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        Color blue = new Color(30, 110, 200);
        Color red = new Color(210, 60, 50);
        board.add(new JLabel("玩家", JLabel.CENTER));
        board.add(dice[0] = new DicePanel(blue));
        board.add(dice[1] = new DicePanel(blue));
        board.add(new JLabel("莊家", JLabel.CENTER));
        board.add(dice[2] = new DicePanel(red));
        board.add(dice[3] = new DicePanel(red));

        JPanel betPanel = new JPanel();               // 下注列
        betPanel.add(new JLabel("下注金額："));
        betPanel.add(spnBet);
        betPanel.add(btnRoll);

        lblMsg.setFont(new Font(Font.DIALOG, Font.BOLD, 20));
        lblChips.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        JPanel bottom = new JPanel(new GridLayout(4, 1, 5, 5));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 15, 15, 15));
        bottom.add(lblMsg);
        bottom.add(lblChips);
        bottom.add(lblScore);
        bottom.add(betPanel);
        add(board, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        btnRoll.addActionListener(e -> roll());
        addWindowListener(new WindowAdapter() {   // 關窗時通知伺服器
            public void windowClosing(WindowEvent e) {
                out.println("BYE");
            }
        });
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    private void roll() {
        int bet = betModel.getNumber().intValue();    // 讀取 JSpinner 的值
        setBetEnabled(false);
        new SwingWorker<String, Void>() {
            protected String doInBackground() throws Exception {
                out.println("ROLL " + bet);           // 例: ROLL 20
                return in.readLine();                 // 等候伺服器回應
            }
            protected void done() {
                try {
                    String[] r = get().split(",");
                    if (r[0].equals("ERR")) {
                        lblMsg.setText(r[1]);
                        setBetEnabled(true);
                    } else {
                        animate(r);
                    }
                } catch (Exception ex) {
                    lblMsg.setText("與伺服器的連線中斷");
                }
            }
        }.execute();
    }

    private void setBetEnabled(boolean b) {
        btnRoll.setEnabled(b);
        spnBet.setEnabled(b);
    }

    private void animate(String[] r) {                // 骰子滾動動畫
        int[] tick = {0};
        Timer t = new Timer(60, e -> {
            for (DicePanel d : dice)
                d.setValue((int) (Math.random() * 6) + 1);
            if (++tick[0] == 12) {
                ((Timer) e.getSource()).stop();
                showResult(r);
            }
        });
        t.start();
    }

    private void showResult(String[] r) {
        for (int i = 0; i < 4; i++)
            dice[i].setValue(Integer.parseInt(r[i]));
        int p = dice[0].getValue() + dice[1].getValue();
        int d = dice[2].getValue() + dice[3].getValue();
        String msg;
        if (r[4].equals("WIN"))       { win++;  msg = "你贏了！"; }
        else if (r[4].equals("LOSE")) { lose++; msg = "莊家贏！"; }
        else                          { tie++;  msg = "平手！"; }
        int chips = Integer.parseInt(r[5]);           // 以伺服器的籌碼為準
        String pName = (dice[0].getValue() == dice[1].getValue()) ? "豹子 " : "";
        String dName = (dice[2].getValue() == dice[3].getValue()) ? "豹子 " : "";
        lblMsg.setText(msg + " " + pName + p + " : " + dName + d);
        lblChips.setText("籌碼：" + chips);
        lblScore.setText("勝" + win + " 敗" + lose + " 和" + tie);

        if (chips == 0) {                             // 輸光就結束
            setBetEnabled(false);
            JOptionPane.showMessageDialog(this, "籌碼輸光了，遊戲結束！");
        } else {
            betModel.setMaximum(chips);               // 下注上限 = 剩餘籌碼
            if (betModel.getNumber().intValue() > chips)
                betModel.setValue(chips);
            setBetEnabled(true);
        }
    }

    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "127.0.0.1";
        SwingUtilities.invokeLater(() -> {
            try {
                new Extend2Client(host).setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "無法連線，請先執行 Extend2Server 伺服器");
            }
        });
    }
}

// 骰子面板：用 Graphics 畫出 1~6 點
class DicePanel extends JPanel {
    private int value = 1;
    private Color color;

    DicePanel(Color color) {
        this.color = color;
        setPreferredSize(new Dimension(90, 90));
    }

    void setValue(int v) { value = v; repaint(); }   // 改點數後重畫
    int getValue() { return value; }

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 10, h = getHeight() - 10;
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(5, 5, w, h, 20, 20);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(3));
        g2.drawRoundRect(5, 5, w, h, 20, 20);

        int L = 5 + w / 4, M = 5 + w / 2, R = 5 + w * 3 / 4;   // 左中右
        int T = 5 + h / 4, C = 5 + h / 2, B = 5 + h * 3 / 4;   // 上中下
        int[][][] pips = {
            {},
            {{M, C}},
            {{L, T}, {R, B}},
            {{L, T}, {M, C}, {R, B}},
            {{L, T}, {R, T}, {L, B}, {R, B}},
            {{L, T}, {R, T}, {M, C}, {L, B}, {R, B}},
            {{L, T}, {R, T}, {L, C}, {R, C}, {L, B}, {R, B}}
        };
        int rad = w / 10;
        for (int[] p : pips[value])
            g2.fillOval(p[0] - rad, p[1] - rad, rad * 2, rad * 2);
    }
}
