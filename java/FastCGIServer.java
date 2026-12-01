import java.io.*;
import java.net.*;
import java.util.HashMap;
import java.util.Map;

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
            String x = params.getOrDefault("x", "не указано");
            String y = params.getOrDefault("y", "не указано");
            String r = params.getOrDefault("r", "не указано");
            System.out.println("Получены параметры: x=" + x + ", y=" + y + ", r=" + r);

            // ответ
            //String responseBody = "{\"message\": \"Привет от FastCGI сервера!\", \"status\": \"ok\"}";
            String responseBody = "{\"received\": true, \"x\": \"" + x + "\", \"y\": \"" + y + "\", \"r\": \"" + r + "\", \"message\": \"Сервер получил данные точки\"}";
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
}