import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;

/**
 * 展示预测结果以及实际参与投票的参考样本，帮助解释 K近邻的判断过程。
 * Show predictions and the reference samples that actually voted, explaining KNN decisions.
 */
public class NeighborResults {

    private static final int GRID_SIZE = 8;
    private static final int FEATURE_MAX_VALUE = 16;
    private static final int PREVIEW_SIZE = 96;
    private static final int PANEL_GAP = 12;

    /**
     * 使用同一批最近邻完成投票并弹窗展示；关闭后返回预测数字（0～9）。
     * Vote and display with the same nearest neighbors; returns the predicted digit (0-9).
     */
    public static int showResults(
            JFrame window,
            BufferedImage normalized,
            int[] features,
            int[][] samples,
            int[] labels,
            int k) {

        int[] distances = Main.calculateDistances(features, samples);
        int[] nearestIndices = Main.findNearestIndices(distances, k);
        int[] votes = Main.countVotes(nearestIndices, labels, k);
        int prediction = Main.findMostVotedLabel(votes);

        // 第一列显示手写笔迹，后续各列依次显示 K 个最近邻。
        // First column shows the processed drawing; remaining columns show the K neighbors.
        JPanel resultsPanel = new JPanel(new GridLayout(1, k + 1, PANEL_GAP, 0));

        resultsPanel.add(createImagePanel(
                toBilingualHtml("你的笔迹（处理后）", "Your processed drawing"),
                normalized,
                "预测 / Prediction: " + prediction
        ));

        for (int i = 0; i < k; i++) {
            int sampleIndex = nearestIndices[i];
            BufferedImage sampleImage = sampleToImage(samples[sampleIndex]);

            resultsPanel.add(createImagePanel(
                    toBilingualHtml("最近邻 " + (i + 1), "Neighbor " + (i + 1)),
                    sampleImage,
                    "<html><center>"
                            + "真实标签 / Label: " + labels[sampleIndex]
                            + "<br>平方距离<br>Squared distance: "
                            + distances[sampleIndex]
                            + "</center></html>"
            ));
        }

        JOptionPane.showMessageDialog(
                window,
                resultsPanel,
                "预测 / Prediction: " + prediction + " | 邻居数 / Neighbors K = " + k,
                JOptionPane.PLAIN_MESSAGE
        );

        return prediction;
    }

    /**
     * 把 64 个 0～16 的特征还原为 8×8 灰度示意图，仅用于可视化参考样本的块密度分布。
     * Render 64 values in 0-16 as an 8x8 grayscale approximation of block intensities.
     */
    public static BufferedImage sampleToImage(int[] features) {
        BufferedImage image = new BufferedImage(GRID_SIZE, GRID_SIZE, BufferedImage.TYPE_INT_RGB);

        for (int row = 0; row < GRID_SIZE; row++) {
            for (int col = 0; col < GRID_SIZE; col++) {
                int value = Math.max(0, Math.min(FEATURE_MAX_VALUE, features[row * GRID_SIZE + col]));
                int gray = 255 - value * 255 / FEATURE_MAX_VALUE;
                Color color = new Color(gray, gray, gray);
                image.setRGB(col, row, color.getRGB());
            }
        }

        return image;
    }

    public static JPanel createImagePanel(String title, BufferedImage image, String detail) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        Image enlarged = image.getScaledInstance(PREVIEW_SIZE, PREVIEW_SIZE, Image.SCALE_REPLICATE);
        JLabel imageLabel = new JLabel(new ImageIcon(enlarged));
        JLabel detailLabel = new JLabel(detail, SwingConstants.CENTER);

        detailLabel.setToolTipText(
                "<html>标签为真实数字；平方距离越小表示特征越接近。<br>"
                        + "Labels are true digits; smaller squared distances mean closer features.<br>"
                        + "距离不是置信度或正确率 / Distance is not confidence or accuracy.</html>"
        );

        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(imageLabel, BorderLayout.CENTER);
        panel.add(detailLabel, BorderLayout.SOUTH);

        return panel;
    }

    private static String toBilingualHtml(String zh, String en) {
        return "<html><center>" + zh + "<br>" + en + "</center></html>";
    }
}
