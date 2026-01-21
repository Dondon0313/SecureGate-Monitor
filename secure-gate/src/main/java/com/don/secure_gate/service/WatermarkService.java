package com.don.secure_gate.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Level 2: 印鑑影像浮水印服務
 * 負責在圖片上繪製半透明文字
 */
@Service
public class WatermarkService {

    /**
     * 為圖片加上文字浮水印
     *
     * @param imageBytes 原始圖片的 byte 陣列
     * @param text       要印上去的文字 (例如: "王小明 2026-01-13")
     * @return 加上浮水印後的圖片 byte 陣列
     */
    public byte[] addTextWatermark(byte[] imageBytes, String text) throws IOException {
        // 1. 將 byte[] 轉為 BufferedImage (準備畫布)
        InputStream is = new ByteArrayInputStream(imageBytes);
        BufferedImage originalImage = ImageIO.read(is);

        if (originalImage == null) {
            return imageBytes; // 如果不是圖片，直接原樣返回
        }

        int width = originalImage.getWidth();
        int height = originalImage.getHeight();

        // 2. 建立 Graphics2D 物件 (拿起畫筆)
        BufferedImage watermarkedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = watermarkedImage.createGraphics();

        // 3. 畫入原始圖片
        g2d.drawImage(originalImage, 0, 0, null);

        // 4. 設定畫筆屬性 (透明度、顏色、字型)
        // AlphaComposite.SRC_OVER 代表蓋在上面，0.3f 代表 30% 不透明度 (即 70% 透明)
        AlphaComposite alphaChannel = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f);
        g2d.setComposite(alphaChannel);
        g2d.setColor(Color.GRAY); // 浮水印顏色
        g2d.setFont(new Font("Microsoft JhengHei", Font.BOLD, 30)); // 使用微軟正黑體，粗體，30號字

        // 5. 計算文字旋轉 (旋轉 45 度)
        AffineTransform affineTransform = new AffineTransform();
        affineTransform.rotate(Math.toRadians(-45), 0, 0);
        Font rotatedFont = g2d.getFont().deriveFont(affineTransform);
        g2d.setFont(rotatedFont);

        // 6. 繪製文字 (平鋪滿整張圖)
        // 透過迴圈，每隔一段距離就印一次名字，防止有人裁切圖片
        int xGap = 150; // 水平間距
        int yGap = 150; // 垂直間距

        for (int x = -width / 2; x < width * 1.5; x += xGap) {
            for (int y = -height / 2; y < height * 1.5; y += yGap) {
                g2d.drawString(text, x, y);
            }
        }

        // 7. 釋放畫筆資源
        g2d.dispose();

        // 8. 輸出結果
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        // 寫出為 PNG 格式 (支援透明背景)
        ImageIO.write(watermarkedImage, "png", os);
        return os.toByteArray();
    }
}
