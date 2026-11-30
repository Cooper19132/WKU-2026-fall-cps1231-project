import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/**
 * 手写画板：接收鼠标事件，把笔迹保存在图片中，供 ImageProcessor 读取。
 * Drawing canvas: receive mouse events and store strokes in an image for ImageProcessor.
 */
public class DrawingPanel extends JPanel {

    private static final int CANVAS_SIZE = 320;
    private static final int BRUSH_WIDTH = 18;

    // 用图片保存笔迹，确保窗口重绘时笔迹不会消失。
    // Store strokes in an image so repainting does not erase them.
    private final BufferedImage image =
            new BufferedImage(CANVAS_SIZE, CANVAS_SIZE, BufferedImage.TYPE_INT_RGB);

    private int lastX;
    private int lastY;

    public DrawingPanel() {
        setPreferredSize(new Dimension(CANVAS_SIZE, CANVAS_SIZE));
        clear();

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastX = e.getX();
                lastY = e.getY();
                drawStroke(lastX, lastY, lastX, lastY);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int currentX = e.getX();
                int currentY = e.getY();
                drawStroke(lastX, lastY, currentX, currentY);
                lastX = currentX;
                lastY = currentY;
            }
        };

        // 按下与拖动属于不同事件类型，需分别注册同一个处理器。
        // Press and drag are distinct event types; register the handler for both.
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    private void drawStroke(int x1, int y1, int x2, int y2) {
        Graphics2D g = image.createGraphics();
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(
                BRUSH_WIDTH,
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND
        ));
        g.drawLine(x1, y1, x2, y2);
        g.dispose();

        repaint();
    }

    public void clear() {
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.dispose();

        repaint();
    }

    /**
     * 返回原图片供只读提取特征；清空与绘画仍由画板负责。
     * Return the backing image for read-only feature extraction; the canvas owns drawing and clearing.
     */
    public BufferedImage getImage() {
        return image;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(image, 0, 0, null);
    }
}
