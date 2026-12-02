import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

/**
 * 数据读取、K近邻分类与测试集评估（控制台入口）。
 * samples[i]、labels[i]、distances[i] 始终通过同一个样本下标 i 一一对应。
 */
public class Main {

    private static final String DEFAULT_DATA_FOLDER =
            "data/optical+recognition+of+handwritten+digits/";
    private static final int DEFAULT_K = 3;
    private static final int DIGIT_COUNT = 10;

    // 测试集标签只在预测后核对答案，绝不作为特征传给 predict
    public static void main(String[] args) throws FileNotFoundException {
        int[][] trainRows = readAllRows(DEFAULT_DATA_FOLDER + "optdigits.tra");
        int[][] samples = buildSamples(trainRows);
        int[] labels = buildLabels(trainRows);

        int[][] testRows = readAllRows(DEFAULT_DATA_FOLDER + "optdigits.tes");
        int[][] testSamples = buildSamples(testRows);
        int[] testLabels = buildLabels(testRows);

        System.out.println("参考样本数 / Reference samples: " + samples.length);
        System.out.println("测试样本数 / Test samples: " + testSamples.length);
        if (samples.length > 0) {
            System.out.println("每个样本的特征数 / Features per sample: " + samples[0].length);
        }

        int predicted = predict(testSamples[0], samples, labels, DEFAULT_K);
        int actual = testLabels[0];

        System.out.println("预测数字 / Predicted digit: " + predicted);
        System.out.println("真实标签 / Label: " + actual);
        System.out.println("是否正确 / Correct: " + (predicted == actual));

        // 固定 K=3 检查下标排序，应输出 1 3 4，不参与测试集正确率计算
        int[] checkDistances = {45, 1, 38, 2, 3};
        int[] nearest = findNearestIndices(checkDistances, 3);

        System.out.print("最近邻下标检查 / Nearest indices (expected 1 3 4): ");
        for (int i = 0; i < nearest.length; i++) {
            System.out.print(nearest[i] + " ");
        }
        System.out.println();

        double accuracy = calculateAccuracy(samples, labels, testSamples, testLabels, DEFAULT_K);
        System.out.println("UCI 独立测试集正确率 / UCI test accuracy: " + accuracy * 100 + "%");
    }

    // ==================== 数据读取与构建 ====================

    /**
     * 先统计非空行数，再逐行解析为包含标签的二维数组。
     */
    public static int[][] readAllRows(String filePath) throws FileNotFoundException {
        int rowCount = countLines(filePath);
        int[][] rows = new int[rowCount][];

        try (Scanner reader = new Scanner(new File(filePath))) {
            int rowIndex = 0;
            while (reader.hasNextLine() && rowIndex < rows.length) {
                String line = reader.nextLine();
                if (!line.isBlank()) {
                    rows[rowIndex++] = parseLine(line);
                }
            }
        }

        return rows;
    }

    public static int countLines(String filePath) throws FileNotFoundException {
        int count = 0;
        try (Scanner reader = new Scanner(new File(filePath))) {
            while (reader.hasNextLine()) {
                if (!reader.nextLine().isBlank()) {
                    count++;
                }
            }
        }
        return count;
    }

    public static int[] parseLine(String line) {
        String[] parts = line.split(",");
        int[] numbers = new int[parts.length];

        for (int i = 0; i < parts.length; i++) {
            numbers[i] = Integer.parseInt(parts[i].trim());
        }

        return numbers;
    }

    /**
     * 去掉每行最后一列标签，生成与原行顺序一致的特征矩阵。
     */
    public static int[][] buildSamples(int[][] rows) {
        int[][] samples = new int[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            int[] row = rows[i];
            samples[i] = new int[row.length - 1];
            for (int j = 0; j < samples[i].length; j++) {
                samples[i][j] = row[j];
            }
        }
        return samples;
    }

    /**
     * 提取每行最后一列的数字标签，与 buildSamples 保持相同的行顺序。
     */
    public static int[] buildLabels(int[][] rows) {
        int[] labels = new int[rows.length];
        for (int i = 0; i < rows.length; i++) {
            int[] row = rows[i];
            labels[i] = row[row.length - 1];
        }
        return labels;
    }

    // ==================== K近邻分类 ====================

    /**
     * 对 input 分类：计算距离 → 选最近 K 个样本 → 投票 → 返回预测数字（0～9）。
     */
    public static int predict(int[] input, int[][] samples, int[] labels, int k) {
        if (k < 1 || k > samples.length) {
            throw new IllegalArgumentException(
                    "K 必须在1到" + samples.length + "之间 / K must be between 1 and " + samples.length
            );
        }

        int[] distances = calculateDistances(input, samples);
        int[] nearestIndices = findNearestIndices(distances, k);
        int[] votes = countVotes(nearestIndices, labels, k);

        return findMostVotedLabel(votes);
    }

    public static int[] calculateDistances(int[] input, int[][] samples) {
        int[] distances = new int[samples.length];
        for (int i = 0; i < samples.length; i++) {
            distances[i] = distanceSquared(input, samples[i]);
        }
        return distances;
    }

    /**
     * 平方欧氏距离：只比较远近时无需开方；64个0～16的整数最大平方和不超过 int 上限。
     */
    public static int distanceSquared(int[] a, int[] b) {
        int sum = 0;
        for (int i = 0; i < a.length; i++) {
            int diff = a[i] - b[i];
            sum += diff * diff;
        }
        return sum;
    }

    /**
     * 局部选择排序，选出距离最小的 k 个样本下标（复杂度 O(k*n)）。
     * 只交换下标，避免丢失距离与样本、标签的对应关系。
     */
    public static int[] findNearestIndices(int[] distances, int k) {
        int[] indices = new int[distances.length];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = i;
        }

        int[] nearestIndices = new int[k];
        for (int i = 0; i < k; i++) {
            int minPosition = i; // indices 中的位置，不是距离值或数字标签
            for (int j = i + 1; j < indices.length; j++) {
                if (distances[indices[j]] < distances[indices[minPosition]]) {
                    minPosition = j;
                }
            }

            int temp = indices[i];
            indices[i] = indices[minPosition];
            indices[minPosition] = temp;

            nearestIndices[i] = indices[i];
        }

        return nearestIndices;
    }

    /**
     * 统计前 k 个最近邻的数字投票；返回长度为 10 的数组，下标对应数字 0～9。
     */
    public static int[] countVotes(int[] sortedIndices, int[] labels, int k) {
        int[] votes = new int[DIGIT_COUNT];
        for (int i = 0; i < k; i++) {
            int sampleIndex = sortedIndices[i]; // 邻居排名位置 → 原样本下标
            int label = labels[sampleIndex];    // 原样本下标 → 数字标签
            votes[label]++;
        }
        return votes;
    }

    /**
     * 返回得票最多的数字（0～9）；从小到大扫描并使用 >，平票时保留较小数字。
     */
    public static int findMostVotedLabel(int[] votes) {
        int prediction = 0;
        for (int digit = 1; digit < votes.length; digit++) {
            if (votes[digit] > votes[prediction]) {
                prediction = digit;
            }
        }
        return prediction;
    }

    // ==================== 模型评估 ====================

    /**
     * 对独立测试集逐个预测，返回 0～1 的正确率（非画板手写实测正确率）。
     */
    public static double calculateAccuracy(
            int[][] samples, int[] labels,
            int[][] testSamples, int[] testLabels, int k) {

        int correctCount = 0;
        for (int i = 0; i < testSamples.length; i++) {
            if (predict(testSamples[i], samples, labels, k) == testLabels[i]) {
                correctCount++;
            }
        }

        return (double) correctCount / testSamples.length;
    }
}
