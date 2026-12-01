import java.io.*;
import java.net.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class FastCGIServer {
    private static final int PORT = 9000;
    
    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("FastCGI сервер запущен на порту " + PORT);
        System.out.println("Ожидание запросов...");
        
        while (true) {
            Socket client = serverSocket.accept();
            System.out.println("Получено подключение от: " + client.getInetAddress());
            
            handleRequest(client);
        }
    }
    
    private static void handleRequest(Socket client) throws IOException {
        long startTime = System.currentTimeMillis();
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
            
            String requestLine = in.readLine();
            System.out.println("Запрос: " + requestLine);
            
            //заголовки
            String header;
            while ((header = in.readLine()) != null && !header.isEmpty()) {
                System.out.println("Заголовок: " + header);
            }

            //параметры из URL
            Map<String, String> params = parseRequest(requestLine);

            String xStr = params.get("x");
            String yStr = params.get("y");
            String rStr = params.get("r");
            
            System.out.println("Получены параметры: x=" + xStr + ", y=" + yStr + ", r=" + rStr);
            
            // Валидация
            if (xStr == null || yStr == null || rStr == null) {
                sendError(client, "Отсутствуют параметры");
                return;
            }
            
            double x, y, r;
            try {
                x = Double.parseDouble(xStr);
                y = Double.parseDouble(yStr);
                r = Double.parseDouble(rStr);
            } catch (NumberFormatException e) {
                sendError(client, "Некорректные числовые параметры");
                return;
            }

            boolean hit = isHit(x, y, r);
            long executionTime = System.currentTimeMillis() - startTime;
            //String currentTime = new Date().toString();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String currentTime = sdf.format(new Date());
            

            // ответ
            //String responseBody = "{\"message\": \"Привет от FastCGI сервера!\", \"status\": \"ok\"}";
            //String responseBody = "{\"received\": true, \"x\": \"" + x + "\", \"y\": \"" + y + "\", \"r\": \"" + r + "\", \"message\": \"Сервер получил данные точки\"}";
            /*String responseBody = String.format(
                "{\"received\": true, \"x\": %.2f, \"y\": %.2f, \"r\": %.2f, \"hit\": %s, \"currentTime\": \"%s\", \"executionTime\": %d}",
                x, y, r, hit, currentTime, executionTime
            );*/

            String responseBody = "{" +
                "\"received\": true, " +
                "\"x\": " + x + ", " +
                "\"y\": " + y + ", " +
                "\"r\": " + r + ", " +
                "\"hit\": " + hit + ", " +
                "\"currentTime\": \"" + currentTime + "\", " +
                "\"executionTime\": " + executionTime +
            "}";
            
            String response = "HTTP/1.1 200 OK\r\n" +
                            "Content-Type: application/json; charset=UTF-8\r\n" +
                            "Content-Length: " + responseBody.getBytes().length + "\r\n" +
                            "Connection: close\r\n" +
                            "\r\n" +
                            responseBody;

            OutputStream out = client.getOutputStream();
            out.write(response.getBytes());
            out.flush();
            
            System.out.println("Ответ отправлен");
            
        } finally {
            client.close();
        }
    }

    private static boolean isHit(double x, double y, double r) {
        double EPS = 1e-9;
        if (x >= 0 && y >= 0) {
            return y >= x - r - EPS;
        }
        if (x <= 0 && y >= 0) {
            return x * x + y * y <= (r / 2) * (r / 2) + EPS;
        }
        if (x <= 0 && y <= 0) {
            return x >= -r - EPS && y >= -r - EPS;
        }
        
        return false;
    }
    
    private static Map<String, String> parseRequest(String requestLine) {
        Map<String, String> params = new HashMap<>();
        if (requestLine == null || !requestLine.startsWith("GET")) return params;
        
        String[] parts = requestLine.split(" ");
        if (parts.length < 2) return params;
        
        String url = parts[1];
        int queryStart = url.indexOf('?');
        if (queryStart == -1) return params;
        
        String queryString = url.substring(queryStart + 1);
        String[] pairs = queryString.split("&");
        
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                params.put(keyValue[0], keyValue[1]);
            }
        }
        
        return params;
    }
    
    private static void sendError(Socket client, String message) throws IOException {
        String responseBody = "{\"received\": false, \"error\": \"" + message + "\"}";
        String response = "HTTP/1.1 400 Bad Request\r\n" +
                        "Content-Type: application/json; charset=UTF-8\r\n" +
                        "Content-Length: " + responseBody.getBytes().length + "\r\n" +
                        "Connection: close\r\n" +
                        "\r\n" +
                        responseBody;
        
        OutputStream out = client.getOutputStream();
        out.write(response.getBytes());
        out.flush();
    }
}