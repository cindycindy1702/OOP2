import java.io.*;
import java.net.*;
import java.util.Random;

public class Dice2Server {
    public static void main(String[] args) throws IOException {
        ServerSocket svs = new ServerSocket(2525);
        System.out.println("骰子伺服器啟動，等候玩家連線...");
        while (true) {
            Socket s = svs.accept();                  // 等候玩家連線
            System.out.println("玩家加入: " + s.getInetAddress());
            new Thread(() -> serve(s)).start();   // 一位玩家一條執行緒
        }
    }

    static void serve(Socket s) {
        Random rnd = new Random();
        try (BufferedReader in = new BufferedReader(
                 new InputStreamReader(s.getInputStream(), "UTF-8"));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(
                 s.getOutputStream(), "UTF-8"), true)) {
            String cmd;
            while ((cmd = in.readLine()) != null) {   // 讀取玩家指令
                if (cmd.equals("ROLL")) {
                    int p1 = roll(rnd), p2 = roll(rnd);   // 玩家兩顆
                    int d1 = roll(rnd), d2 = roll(rnd);   // 莊家兩顆
                    int p = p1 + p2, d = d1 + d2;
                    String r = (p > d) ? "WIN" : (p < d) ? "LOSE" : "TIE";
                    out.println(p1 + "," + p2 + "," + d1 + "," + d2
                                + "," + r);       // 例: 3,5,2,4,WIN
                } else if (cmd.equals("BYE")) {
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("連線中斷: " + e.getMessage());
        }
        System.out.println("玩家離開");
    }

    static int roll(Random rnd) { return rnd.nextInt(6) + 1; }   // 1~6 點
}
