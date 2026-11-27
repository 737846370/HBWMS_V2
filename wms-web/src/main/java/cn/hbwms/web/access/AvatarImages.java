package cn.hbwms.web.access;

import cn.hbwms.core.support.BusinessException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Iterator;

final class AvatarImages {
    private AvatarImages() {}

    static byte[] normalize(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024)
            throw new BusinessException("请选择不超过 2 MB 的 PNG 或 JPEG 图片");
        try (InputStream input = file.getInputStream(); ImageInputStream stream = ImageIO.createImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new BusinessException("请选择有效的 PNG 或 JPEG 图片");
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!"PNG".equalsIgnoreCase(format) && !"JPEG".equalsIgnoreCase(format))
                    throw new BusinessException("仅支持 PNG 或 JPEG 图片");
                reader.setInput(stream);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width > 4096 || height > 4096) throw new BusinessException("图片宽高不能超过 4096 像素");
                BufferedImage original = reader.read(0);
                BufferedImage resized = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = resized.createGraphics();
                try {
                    int side = Math.min(width, height);
                    int x = (width - side) / 2, y = (height - side) / 2;
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(original, 0, 0, 128, 128, x, y, x + side, y + side, null);
                } finally {
                    graphics.dispose();
                }
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                ImageIO.write(resized, "png", output);
                return output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException failure) {
            throw new BusinessException("无法读取头像图片");
        }
    }
}