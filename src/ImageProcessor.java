import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * 图片转特征：查找笔迹 → 等比例缩放并居中 → 按 8×8 区域统计笔画像素，生成 64 个特征。
 */
public class ImageProcessor {

    private static final int INK_BRIGHTNESS_THRESHOLD = 128;
    private static final int TARGET_SIZE = 32;
    private static final int MAX_SCALED_DIMENSION = 28;
    private static final int GRID_SIZE = 8;
    private static final int BLOCK_SIZE = 4;
    private static final int FEATURE_COUNT = GRID_SIZE * GRID_SIZE;

    /**
     * 返回笔迹包围盒 {minX, minY, width, height}；若画板为空则返回 null。
     */
    public static int[] findInkBounds(BufferedImage image) {
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (isInkPixel(image.getRGB(x, y))) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }

        if (maxX == -1) {
            return null;
        }

        // 两端坐标均包含在范围内，因此宽高加一
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;

        return new int[]{minX, minY, width, height};
    }

    /**
     * 裁剪笔迹，等比例缩放并居中到 32×32 白底黑字图片中。
     */
    public static BufferedImage normalize(BufferedImage image, int[] bounds) {
        int x = bounds[0];
        int y = bounds[1];
        int width = bounds[2];
        int height = bounds[3];

        BufferedImage cropped = image.getSubimage(x, y, width, height);

        // 长边缩放到 28，在 32×32 画布四周保留边距；极细笔画至少保留 1 像素
        double scale = (double) MAX_SCALED_DIMENSION / Math.max(width, height);
        int newWidth = Math.max(1, (int) Math.round(width * scale));
        int newHeight = Math.max(1, (int) Math.round(height * scale));

        BufferedImage normalized = new BufferedImage(
                TARGET_SIZE, TARGET_SIZE, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g = normalized.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, TARGET_SIZE, TARGET_SIZE);

        int offsetX = (TARGET_SIZE - newWidth) / 2;
        int offsetY = (TARGET_SIZE - newHeight) / 2;
        g.drawImage(cropped, offsetX, offsetY, newWidth, newHeight, null);
        g.dispose();

        return normalized;
    }

    /**
     * 将 32×32 图片按 8×8 个 4×4 区域统计笔画像素，展开为 64 个特征（0～16）。
     */
    public static int[] toFeatures(BufferedImage image) {
        int[] features = new int[FEATURE_COUNT];
        for (int row = 0; row < GRID_SIZE; row++) {
            for (int col = 0; col < GRID_SIZE; col++) {
                features[row * GRID_SIZE + col] = countBlockInk(image, row, col);
            }
        }
        return features;
    }

    private static int countBlockInk(BufferedImage image, int blockRow, int blockCol) {
        int inkCount = 0;
        int startX = blockCol * BLOCK_SIZE;
        int startY = blockRow * BLOCK_SIZE;

        for (int dy = 0; dy < BLOCK_SIZE; dy++) {
            for (int dx = 0; dx < BLOCK_SIZE; dx++) {
                if (isInkPixel(image.getRGB(startX + dx, startY + dy))) {
                    inkCount++;
                }
            }
        }
        return inkCount;
    }

    private static boolean isInkPixel(int rgb) {
        Color color = new Color(rgb);
        int brightness = (color.getRed() + color.getGreen() + color.getBlue()) / 3;
        return brightness < INK_BRIGHTNESS_THRESHOLD;
    }
}
