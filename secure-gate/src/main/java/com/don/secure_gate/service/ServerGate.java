package com.don.secure_gate.service;

import org.springframework.messaging.simp.SimpMessagingTemplate; // 👈 關鍵
import org.springframework.beans.factory.annotation.Autowired;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Level 3: OCSI TCP 伺服器
 * 負責監聽來自驗印機或外部系統的 Socket 連線
 */
@Service
public class ServerGate {

    private static final Logger logger = LoggerFactory.getLogger(ServerGate.class);
    private static final int LISTEN_PORT = 10001; // 設定監聽 Port

    // 執行緒池：用來處理多個同時連線的客戶端 (避免單一連線卡死整個 Server)
    private final ExecutorService threadPool = Executors.newCachedThreadPool();

    private ServerSocket serverSocket;
    private boolean isRunning = false;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * Spring Boot 啟動後，自動執行此方法
     */
    @PostConstruct
    public void startServer() {
        // 必須開一個新的執行緒來跑 Server，否則會卡住 Spring 的啟動流程
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(LISTEN_PORT);
                isRunning = true;
                logger.info("TCP Server : 啟動 OCSI TCP 伺服端，監聽 Port: {}", LISTEN_PORT);

                while (isRunning) {
                    // 1. 等待客戶端連線 (會阻塞在這裡，直到有人連進來)
                    Socket clientSocket = serverSocket.accept();
                    logger.info("TCP Server : 收到新的連線來自 {}", clientSocket.getInetAddress());

                    // 2. 丟給執行緒池去處理 (這樣主迴圈可以立刻回去等待下一個人)
                    threadPool.submit(() -> handleClient(clientSocket));
                }
            } catch (IOException e) {
                if (isRunning) {
                    logger.error("TCP Server 啟動失敗或異常中斷", e);
                }
            }
        }).start();
    }

    /**
     * 處理單一客戶端的邏輯 (這裡是真正做事的地方)
     */
    private void handleClient(Socket socket) {
        try (
                Socket s = socket;
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            // 簡單的 Echo 測試：讀一行，回傳一行
            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                logger.info("收到電文: {}", inputLine);

                try {
                    if (messagingTemplate != null) {
                        messagingTemplate.convertAndSend("/topic/logs", inputLine);
                        System.out.println("✅ 已推播到 WebSocket: " + inputLine);
                    } else {
                        System.err.println("❌ messagingTemplate 是 null，無法推播！");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // 模擬業務邏輯處理
                String response = "Server收到: " + inputLine;

                // 回傳給客戶端
                out.println(response);
            }
        } catch (IOException e) {
            logger.warn("客戶端連線中斷: {}", e.getMessage());
        }
    }

    /**
     * Spring Boot 關閉時，釋放資源
     */
    @PreDestroy
    public void stopServer() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            threadPool.shutdown();
            logger.info("TCP Server 已關閉");
        } catch (IOException e) {
            logger.error("關閉 TCP Server 時發生錯誤", e);
        }
    }
}
