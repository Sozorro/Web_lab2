import java.io.*;
import java.net.*;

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
            
            // Формируем ответ
            String responseBody = "{\"message\": \"Привет от FastCGI сервера!\", \"status\": \"ok\"}";
            String response = "HTTP/1.1 200 OK\r\n" +
                            "Content-Type: application/json; charset=UTF-8\r\n" +
                            "Content-Length: " + responseBody.getBytes().length + "\r\n" +
                            "Connection: close\r\n" +
                            "\r\n" +
                            responseBody;
            
            // Отправляем ответ
            OutputStream out = client.getOutputStream();
            out.write(response.getBytes());
            out.flush();
            
            System.out.println("Ответ отправлен");
            
        } finally {
            client.close();
        }
    }
}