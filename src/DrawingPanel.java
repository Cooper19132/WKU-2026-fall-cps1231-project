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
 * 手写画板：接收鼠标事件，把笔迹保存在 320×320 图片中供特征提取。
 */
public class DrawingPanel extends JPanel {

    private static final int CANVAS_SIZE = 320;
    private static final int BRUSH_WIDTH = 18;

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

        // 按下与拖动属于不同事件类型，需分别注册同一个处理器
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

    public BufferedImage getImage() {
        return image;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(image, 0, 0, null);
    }
}
