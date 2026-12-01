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
// java -DFCGI_PORT=9000 -cp fastcgi-lib.jar:. FastCGIServer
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
                send("500 Internal Server Error", errorJson("Внутренняя ошибка сервера"));
            }
        }
    }

    private static void handle(long start) {
        Map<String, String> env = new HashMap<>();
        FCGIInterface.request.params.forEach((k, v) -> env.put(String.valueOf(k), String.valueOf(v)));

        if (!"GET".equals(env.get("REQUEST_METHOD"))) {
            send("405 Method Not Allowed", errorJson("Допустим только GET"));
            return;
        }

        Map<String, String> params = parseQuery(env.getOrDefault("QUERY_STRING", ""));
        String xs = params.get("x"), ys = params.get("y"), rs = params.get("r");
        if (xs == null || ys == null || rs == null) {
            send("400 Bad Request", errorJson("Отсутствуют параметры x, y или r"));
            return;
        }

        double x, y, r;
        try {
            x = Double.parseDouble(xs.trim());
            y = Double.parseDouble(ys.trim().replace(',', '.'));
            r = Double.parseDouble(rs.trim());
        } catch (NumberFormatException e) {
            send("400 Bad Request", errorJson("Параметры должны быть числами"));
            return;
        }
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(r)) {
            send("400 Bad Request", errorJson("Параметры должны быть конечными числами"));
            return;
        }

        if (x != Math.rint(x) || !X_VALUES.contains((int) x)) {
            send("400 Bad Request", errorJson("X должен быть целым от -5 до 3"));
            return;
        }
        if (y < Y_MIN || y > Y_MAX) {
            send("400 Bad Request", errorJson("Y должен быть в диапазоне от -5 до 5"));
            return;
        }
        if (!isAllowedR(r)) {
            send("400 Bad Request", errorJson("R должен быть одним из: 1, 1.5, 2, 2.5, 3"));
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

    // Область: треугольник (1 четв.), прямоугольник (2 четв.), четверть круга (3 четв.)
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

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
                String val = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                map.putIfAbsent(key, val);
            }
        }
        return map;
    }

    private static String errorJson(String message) {
        return "{\"received\": false, \"error\": \"" + message + "\"}";
    }

    // CGI-стиль ответа: заголовки, пустая строка, тело. Статус — через заголовок Status.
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