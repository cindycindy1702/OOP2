import java.io.*;
import java.net.*;
import java.util.*;

public class ch18HW1 {
    static final int START_CHIPS = 100;   // 每位玩家起始籌碼
    // 排行榜：玩家名稱 → 勝場（所有執行緒共用，存取時要 synchronized）
    static final HashMap<String, Integer> wins = new HashMap<>();
    static int playerCount = 0;           // 玩家編號計數器

    public static void main(String[] args) throws IOException {
        ServerSocket svs;
        try {
            svs = new ServerSocket(2525);
        } catch (BindException e) {
            System.out.println("埠號 2525 已被佔用：舊的伺服器可能還在執行，請先把它關閉再啟動。");
            return;
        }
        System.out.println("骰子伺服器啟動（含排行榜版），等候玩家連線...");
        while (true) {
            Socket s = svs.accept();                  // 等候玩家連線
            new Thread(() -> serve(s)).start();   // 一位玩家一條執行緒
        }
    }

    static void serve(Socket s) {
        Random rnd = new Random();
        int chips = START_CHIPS;                      // 這位玩家目前的籌碼
        String name;
        synchronized (wins) {
            name = "玩家" + (++playerCount);
            wins.put(name, 0);                        // 加入排行榜，勝場從 0 開始
        }
        System.out.println(name + " 加入: " + s.getInetAddress());
        try (BufferedReader in = new BufferedReader(
                 new InputStreamReader(s.getInputStream(), "UTF-8"));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(
                 s.getOutputStream(), "UTF-8"), true)) {
            out.println("HELLO " + name);             // 告訴客戶端它是誰（同時當版本確認）
            String cmd;
            while ((cmd = in.readLine()) != null) {   // 讀取玩家指令
                if (cmd.startsWith("ROLL ")) {
                    int bet;
                    try {
                        bet = Integer.parseInt(cmd.substring(5).trim());
                    } catch (NumberFormatException e) {
                        out.println("ERR");           // 金額不是數字
                        continue;
                    }
                    if (bet < 1 || bet > chips) {     // 伺服器檢查下注金額（防止作弊）
                        out.println("ERR");
                        continue;
                    }
                    int p1 = roll(rnd), p2 = roll(rnd);   // 玩家兩顆
                    int d1 = roll(rnd), d2 = roll(rnd);   // 莊家兩顆
                    int p = p1 + p2, d = d1 + d2;
                    String r = (p > d) ? "WIN" : (p < d) ? "LOSE" : "TIE";
                    if (r.equals("WIN")) {
                        chips += bet;                         // 贏：籌碼增加
                        synchronized (wins) {                 // 勝場 +1
                            wins.put(name, wins.get(name) + 1);
                        }
                    } else if (r.equals("LOSE")) {
                        chips -= bet;                         // 輸：籌碼減少
                    }
                    out.println(p1 + "," + p2 + "," + d1 + "," + d2
                                + "," + r + "," + chips);     // 例: 3,5,2,4,WIN,120
                    // 籌碼輸光時不中斷連線：之後 ROLL 會回 ERR，但仍可查 RANK
                } else if (cmd.equals("RANK")) {
                    System.out.println(name + " 查詢排行榜");
                    out.println("RANK " + rank());    // 回傳前三名
                } else if (cmd.equals("BYE")) {
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("連線中斷: " + e.getMessage());
        }
        System.out.println(name + " 離開，剩餘籌碼 " + chips);
    }

    // 取得勝場前三名，格式：名稱=勝場,名稱=勝場,名稱=勝場
    static String rank() {
        HashMap<String, Integer> copy;
        synchronized (wins) { copy = new HashMap<>(wins); }   // 複製一份再排序
        ArrayList<Map.Entry<String, Integer>> list = new ArrayList<>(copy.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());     // 勝場多的在前
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(3, list.size()); i++) {
            if (i > 0) sb.append(",");
            sb.append(list.get(i).getKey()).append("=").append(list.get(i).getValue());
        }
        return sb.toString();
    }

    static int roll(Random rnd) { return rnd.nextInt(6) + 1; }   // 1~6 點
}
