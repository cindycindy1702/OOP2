import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import javax.swing.*;

public class ch18HW2 extends JFrame {
    private DicePanel[] dice = new DicePanel[4];  // 0,1 玩家; 2,3 莊家
    private JLabel lblMsg = new JLabel("選擇下注金額，按「擲骰子」開始", JLabel.CENTER);
    private JLabel lblScore = new JLabel("勝0 敗0 和0", JLabel.CENTER);
    private JLabel lblChips = new JLabel("籌碼：100", JLabel.CENTER);
    private SpinnerNumberModel betModel = new SpinnerNumberModel(10, 1, 100, 1);
    private JSpinner spnBet = new JSpinner(betModel);   // 下注金額選擇器
    private JButton btnRoll = new JButton("擲骰子");
    private JButton btnRank = new JButton("排行榜");
    private int win, lose, tie, chips = 100;      // 起始 100 枚籌碼
    private String myName;                        // 伺服器給的玩家名稱
    private BufferedReader in;
    private PrintWriter out;

    public ch18HW2(String host) throws IOException {
        super("網路骰子對戰");
        Socket s = new Socket(host, 2525);            // 連上伺服器
        s.setSoTimeout(5000);                         // 等待回應最多 5 秒，避免一直卡住
        in = new BufferedReader(
                 new InputStreamReader(s.getInputStream(), "UTF-8"));
        out = new PrintWriter(new OutputStreamWriter(
                 s.getOutputStream(), "UTF-8"), true);   // 自動 flush

        String hello = in.readLine();                 // 新版伺服器一連線就會送 HELLO
        if (hello == null || !hello.startsWith("HELLO ")) {
            s.close();
            throw new IOException("伺服器版本不符");
        }
        myName = hello.substring(6).trim();
        setTitle("網路骰子對戰 - " + myName);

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

        lblMsg.setFont(new Font(Font.DIALOG, Font.BOLD, 20));
        lblChips.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        JPanel betPanel = new JPanel();               // 下注列：標籤 + JSpinner
        betPanel.add(new JLabel("下注金額："));
        betPanel.add(spnBet);
        JPanel btnPanel = new JPanel(new GridLayout(1, 2, 5, 5));   // 擲骰子 + 排行榜
        btnPanel.add(btnRoll);
        btnPanel.add(btnRank);

        JPanel bottom = new JPanel(new GridLayout(5, 1, 5, 5));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 15, 15, 15));
        bottom.add(lblMsg);
        bottom.add(lblScore);
        bottom.add(lblChips);
        bottom.add(betPanel);
        bottom.add(btnPanel);
        add(board, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        btnRoll.addActionListener(e -> roll());
        btnRank.addActionListener(e -> rank());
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
        btnRoll.setEnabled(false);
        btnRank.setEnabled(false);                    // 等待回應時，不能同時送別的指令
        spnBet.setEnabled(false);                     // 擲骰期間不能改下注金額
        int bet = (Integer) spnBet.getValue();        // 取得 JSpinner 的值
        new SwingWorker<String, Void>() {
            protected String doInBackground() throws Exception {
                out.println("ROLL " + bet);           // 送出擲骰請求與下注金額
                return in.readLine();                 // 等候伺服器回應
            }
            protected void done() {
                try {
                    String[] r = get().split(",");
                    if (r.length < 6) {               // 伺服器回 ERR
                        lblMsg.setText("下注金額不正確");
                        btnRoll.setEnabled(true);
                        btnRank.setEnabled(true);
                        spnBet.setEnabled(true);
                    } else {
                        animate(r);
                    }
                } catch (Exception ex) {
                    lblMsg.setText("與伺服器的連線中斷");
                }
            }
        }.execute();
    }

    private void rank() {                             // 查詢排行榜
        btnRoll.setEnabled(false);
        btnRank.setEnabled(false);
        spnBet.setEnabled(false);
        new SwingWorker<String, Void>() {
            protected String doInBackground() throws Exception {
                out.println("RANK");                  // 送出 RANK 指令
                return in.readLine();                 // 例: RANK 玩家1=3,玩家2=2
            }
            protected void done() {
                try {
                    showRank(get());
                } catch (Exception ex) {
                    lblMsg.setText("查詢排行榜失敗：" + ex.getCause());
                }
                btnRank.setEnabled(true);
                if (chips > 0) {                      // 還有籌碼才能繼續擲骰
                    btnRoll.setEnabled(true);
                    spnBet.setEnabled(true);
                }
            }
        }.execute();
    }

    private void showRank(String line) {              // 把伺服器的字串排成表
        String data = line.substring(4).trim();       // 去掉開頭的 "RANK"
        StringBuilder sb = new StringBuilder();
        if (data.isEmpty()) {
            sb.append("目前沒有資料");
        } else {
            String[] items = data.split(",");
            for (int i = 0; i < items.length; i++) {
                String[] kv = items[i].split("=");    // kv[0] 名稱, kv[1] 勝場
                sb.append("第 ").append(i + 1).append(" 名　")
                  .append(kv[0]).append("　勝 ").append(kv[1]).append(" 場");
                if (kv[0].equals(myName)) sb.append("　← 你");
                sb.append("\n");
            }
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "排行榜（前三名）",
                                      JOptionPane.INFORMATION_MESSAGE);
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
        chips = Integer.parseInt(r[5]);               // 以伺服器的籌碼為準
        lblScore.setText("勝" + win + " 敗" + lose + " 和" + tie);
        lblChips.setText("籌碼：" + chips);
        btnRank.setEnabled(true);                     // 輸光後仍可查看排行榜

        if (chips <= 0) {                             // 輸光就結束
            lblMsg.setText(msg + " 籌碼輸光了，遊戲結束！");
            return;                                   // 擲骰子與 JSpinner 維持停用
        }
        lblMsg.setText(msg + " " + p + " : " + d);
        betModel.setMaximum(chips);                   // 下注上限 = 目前籌碼
        if ((Integer) betModel.getValue() > chips)
            betModel.setValue(chips);
        btnRoll.setEnabled(true);
        spnBet.setEnabled(true);
    }

    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "127.0.0.1";
        SwingUtilities.invokeLater(() -> {
            try {
                new ch18HW2(host).setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "無法連線，或伺服器版本不符。\n"
                      + "請先關閉舊的伺服器，重新執行 ch18HW1 後再開客戶端。\n(" + e + ")");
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
