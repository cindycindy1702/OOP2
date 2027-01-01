import java.io.*;
import java.net.*;
import java.util.Random;

class Extend1Server {
    static final int START_CHIPS = 100;            // 起始籌碼

    public static void main(String[] args) throws IOException {
        ServerSocket svs = new ServerSocket(2525);
        System.out.println("骰子伺服器啟動，等候玩家連線...");
        while (true) {
            Socket s = svs.accept();               // 等候玩家連線
            System.out.println("玩家加入: " + s.getInetAddress());
            new Thread(() -> serve(s)).start();    // 一位玩家一條執行緒
        }
    }

    static void serve(Socket s) {
        Random rnd = new Random();
        int chips = START_CHIPS;                   // 籌碼由伺服器保管（防止作弊）
        try (BufferedReader in = new BufferedReader(
                 new InputStreamReader(s.getInputStream(), "UTF-8"));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(
                 s.getOutputStream(), "UTF-8"), true)) {
            String cmd;
            while ((cmd = in.readLine()) != null) {
                if (cmd.equals("BYE")) break;

                int bet = parseBet(cmd);
                if (bet < 1 || bet > chips) {      // 檢查下注金額
                    out.println("ERR,下注金額必須介於 1 ~ " + chips);
                    continue;
                }
                int p1 = roll(rnd), p2 = roll(rnd);   // 玩家兩顆
                int d1 = roll(rnd), d2 = roll(rnd);   // 莊家兩顆
                int p = p1 + p2, d = d1 + d2;
                String r;
                if (p > d)      { r = "WIN";  chips += bet; }
                else if (p < d) { r = "LOSE"; chips -= bet; }
                else            { r = "TIE"; }        // 平手退回賭注
                out.println(p1 + "," + p2 + "," + d1 + "," + d2
                            + "," + r + "," + chips);

                if (chips == 0) break;             // 輸光就結束
            }
        } catch (IOException e) {
            System.out.println("連線中斷: " + e.getMessage());
        }
        System.out.println("玩家離開");
    }

    // 解析 "ROLL 20"，格式錯誤傳回 -1
    static int parseBet(String cmd) {
        String[] part = cmd.split(" ");
        if (part.length != 2 || !part[0].equals("ROLL")) return -1;
        try {
            return Integer.parseInt(part[1]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static int roll(Random rnd) { return rnd.nextInt(6) + 1; }   // 1~6 點
}
