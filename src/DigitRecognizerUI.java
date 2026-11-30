import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import java.awt.BorderLayout;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;

/**
 * 图形界面入口：加载参考数据，将画板、图像处理和 K近邻预测连接起来。
 * GUI entry point: load reference data and connect drawing, image processing, and KNN prediction.
 */
public class DigitRecognizerUI {

    private static final String DATA_FILE_PATH =
            "data/optical+recognition+of+handwritten+digits/optdigits.tra";
    private static final int DEFAULT_K = 3;

    private static final String DEFAULT_PROMPT_HTML = toBilingualHtml(
            "请写一个数字（0～9），再点击识别",
            "Write one digit (0-9), then click Recognize"
    );
    private static final String EMPTY_CANVAS_HTML = toBilingualHtml(
            "画板为空，请先写一个数字（0～9）",
            "Canvas is empty. Please write a digit first."
    );

    public static void main(String[] args) {
        try {
            // 启动时读取一次参考样本，之后点击识别时直接复用数组。
            // Load reference samples once at startup and reuse them for each recognition.
            int[][] rows = Main.readAllRows(DATA_FILE_PATH);
            int[][] samples = Main.buildSamples(rows);
            int[] labels = Main.buildLabels(rows);

            System.out.println("已加载参考样本 / Loaded reference samples: " + samples.length);

            SwingUtilities.invokeLater(() -> createWindow(samples, labels));
        } catch (FileNotFoundException e) {
            String message = "找不到训练数据文件 / Training data file not found:\n"
                    + DATA_FILE_PATH
                    + "\n\n请确认工作目录已设为项目根目录。\n"
                    + "Please ensure the working directory is set to the project root.";
            System.err.println(message);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null, message, "启动失败 / Startup Error", JOptionPane.ERROR_MESSAGE
            ));
        }
    }

    public static void createWindow(int[][] samples, int[] labels) {
        JFrame window = new JFrame("手写数字识别 / Digit Recognizer · KNN");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setLayout(new BorderLayout());

        JLabel instruction = new JLabel(DEFAULT_PROMPT_HTML, SwingConstants.CENTER);
        DrawingPanel drawingPanel = new DrawingPanel();

        JButton recognizeButton = new JButton(toBilingualHtml("识别数字", "Recognize"));
        JButton clearButton = new JButton(toBilingualHtml("清空重写", "Clear"));

        drawingPanel.setToolTipText(
                "<html>按住鼠标或触控板拖动，每次写一个完整数字。<br>"
                        + "Drag to write one large, complete digit at a time.</html>"
        );
        recognizeButton.setToolTipText(
                "<html>识别笔迹，展示参与投票的三个最近邻。<br>"
                        + "Recognize and show the three neighbors that vote.</html>"
        );
        clearButton.setToolTipText(
                "<html>清除笔迹与结果，重新书写。<br>"
                        + "Clear the drawing and result to start again.</html>"
        );

        recognizeButton.addActionListener(e -> {
            BufferedImage image = drawingPanel.getImage();
            int[] bounds = ImageProcessor.findInkBounds(image);

            if (bounds == null) {
                instruction.setText(EMPTY_CANVAS_HTML);
                return;
            }

            BufferedImage normalized = ImageProcessor.normalize(image, bounds);
            int[] features = ImageProcessor.toFeatures(normalized);
            int prediction = NeighborResults.showResults(
                    window, normalized, features, samples, labels, DEFAULT_K
            );

            instruction.setText(toBilingualHtml(
                    "预测数字 / Prediction: " + prediction,
                    "可清空后重写 / Clear to write again"
            ));
        });

        clearButton.addActionListener(e -> {
            drawingPanel.clear();
            instruction.setText(DEFAULT_PROMPT_HTML);
        });

        JPanel buttons = new JPanel();
        buttons.add(recognizeButton);
        buttons.add(clearButton);

        window.add(instruction, BorderLayout.NORTH);
        window.add(drawingPanel, BorderLayout.CENTER);
        window.add(buttons, BorderLayout.SOUTH);

        // 固定窗口尺寸，使画板显示大小与内部 320×320 图片坐标保持一致。
        // Fix window size so canvas display stays aligned with the 320x320 image coordinates.
        window.pack();
        window.setResizable(false);
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    private static String toBilingualHtml(String zh, String en) {
        return "<html><center>" + zh + "<br>" + en + "</center></html>";
    }
}
