import com.fastcgi.FCGIInterface;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// FastCGI, порт берётся из -DFCGI_PORT=<порт>.
// javac -cp jar/fastcgi-lib.jar java/FastCGIServer.java -d java_class
// java -DFCGI_PORT=9000 -cp jar/fastcgi-lib.jar:java_class FastCGIServer
public class FastCGIServer {
    private static final Set<Integer> X_VALUES = Set.of(-5, -4, -3, -2, -1, 0, 1, 2, 3);
    private static final double[] R_VALUES = {1, 1.5, 2, 2.5, 3};
    private static final double Y_MIN = -5;
    private static final double Y_MAX = 5;

    private static final double EPS = 1e-9;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) {
        FCGIInterface fcgi = new FCGIInterface();
        while (fcgi.FCGIaccept() >= 0) {
            long start = System.nanoTime();
            try {
                handle(start);
            } catch (Exception e) {
                send("500", errorJson("Внутренняя ошибка сервера"));
            }
        }
    }

    private static void handle(long start) {
        Map<String, String> perem_okr = new HashMap<>();
        FCGIInterface.request.params.forEach((k, v) -> perem_okr.put(String.valueOf(k), String.valueOf(v)));

        if (!"GET".equals(perem_okr.get("REQUEST_METHOD"))) {
            send("405", errorJson("Допустим только GET"));
            return;
        }

        String query = perem_okr.getOrDefault("QUERY_STRING", "");
        Map<String, String> params = new HashMap<>();
        if (query != null && !query.isEmpty()){
            for (String pair : query.split("&")) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2) {
                    String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
                    String val = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                    params.putIfAbsent(key, val);
                }
            }
        };

        String xstr = params.get("x"), ystr = params.get("y"), rstr = params.get("r");
        if (xstr == null || ystr == null || rstr == null) {
            send("400", errorJson("Отсутствуют параметры x, y или r"));
            return;
        }

        double x, y, r;
        try {
            x = Double.parseDouble(xstr.trim());
            y = Double.parseDouble(ystr.trim().replace(',', '.'));
            r = Double.parseDouble(rstr.trim());
        } catch (NumberFormatException e) {
            send("400", errorJson("Параметры должны быть корректными числами"));
            return;
        }
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(r)) {
            send("400", errorJson("Параметры должны быть конечными числами"));
            return;
        }

        if (x != Math.rint(x) || !X_VALUES.contains((int) x)) {
            send("400", errorJson("X должен быть целым от -5 до 3"));
            return;
        }
        if (y < Y_MIN || y > Y_MAX) {
            send("400", errorJson("Y должен быть в диапазоне от -5 до 5"));
            return;
        }
        
        if (!isAllowedR(r)) {
            send("400", errorJson("R должен быть одним из: 1, 1.5, 2, 2.5, 3"));
            return;
        }

        boolean hit = isHit(x, y, r);
        String now = LocalDateTime.now().format(TIME_FMT);
        double execMs = (System.nanoTime() - start) / 1_000_000.0;

        String body = "{"
                + "\"received\": true, "
                + "\"x\": " + (int) x + ", "
                + "\"y\": " + y + ", "
                + "\"r\": " + r + ", "
                + "\"hit\": " + hit + ", "
                + "\"currentTime\": \"" + now + "\", "
                + "\"executionTime\": " + String.format(Locale.ROOT, "%.3f", execMs)
                + "}";
        send("200 OK", body);
    }

    private static boolean isHit(double x, double y, double r) {
        if (x >= 0 && y >= 0) {
            return x + y <= r / 2 + EPS;
        }
        if (x <= 0 && y >= 0) {
            return x >= -r - EPS && y <= r / 2 + EPS;
        }
        if (x <= 0 && y <= 0) {
            return x * x + y * y <= r * r + EPS;
        }
        return false;
    }

    private static boolean isAllowedR(double r) {
        for (double v : R_VALUES) {
            if (Math.abs(v - r) < EPS) return true;
        }
        return false;
    }

    private static String errorJson(String message) {
        return "{\"received\": false, \"error\": \"" + message + "\"}";
    }

    // CGI-стиль ответа
    private static void send(String status, String body) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String head = "Status: " + status + "\r\n"
                + "Content-Type: application/json; charset=UTF-8\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "\r\n";
        byte[] headBytes = head.getBytes(StandardCharsets.UTF_8);
        System.out.write(headBytes, 0, headBytes.length);
        System.out.write(bytes, 0, bytes.length);
        System.out.flush();
    }
}