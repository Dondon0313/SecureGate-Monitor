package com.don.secure_gate.controller;

import com.don.secure_gate.service.WatermarkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

@RestController
@RequestMapping("/api/image")
// 允許跨域請求，這樣前端 (9000) 才能呼叫後端 (8080)
@CrossOrigin(origins = "*")
public class SecureGateController {

    @Autowired
    private WatermarkService watermarkService;

    @GetMapping(value = "/preview", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] getPreviewImage(@RequestParam(value = "name", defaultValue = "機密") String name) throws IOException {

        // 1. 產生假圖 (模擬從 DB 讀取)
        byte[] originalImageBytes = createDummyImage();

        // 2. 準備浮水印文字
        String dateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
        String watermarkText = name + " " + dateStr;

        // 3. 呼叫服務加工
        System.out.println("正在加密圖片，浮水印內容: " + watermarkText);
        return watermarkService.addTextWatermark(originalImageBytes, watermarkText);
    }

    // 畫一張假圖的方法
    private byte[] createDummyImage() throws IOException {
        BufferedImage buffer = new BufferedImage(500, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = buffer.createGraphics();

        // 黑底綠框 (駭客風格)
        g2d.setColor(Color.BLACK);
        g2d.fillRect(0, 0, 500, 300);
        g2d.setColor(Color.GREEN);
        g2d.setStroke(new BasicStroke(3));
        g2d.drawRect(10, 10, 480, 280);

        // 畫一個盾牌圖示
        g2d.setFont(new Font("Microsoft JhengHei", Font.BOLD, 40));
        g2d.drawString("CONFIDENTIAL", 100, 150);

        g2d.dispose();

        ByteArrayOutputStream os = new ByteArrayOutputStream();
        ImageIO.write(buffer, "png", os);
        return os.toByteArray();
    }
}