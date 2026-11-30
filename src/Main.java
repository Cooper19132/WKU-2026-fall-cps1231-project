import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

/**
 * 数据读取、K近邻分类和测试集评估。
 * Data loading, K-nearest neighbors classification, and test-set evaluation.
 * 本类的 main 用于控制台评估；手写演示请运行 DigitRecognizerUI。
 * Run this main for console evaluation; run DigitRecognizerUI for the drawing application.
 * samples[i]、labels[i]、distances[i] 始终通过同一个样本下标 i 对应。
 * samples[i], labels[i], and distances[i] refer to the same reference sample.
 */
public class Main {

    private static final String DEFAULT_DATA_FOLDER =
            "data/optical+recognition+of+handwritten+digits/";
    private static final int DEFAULT_K = 3;
    private static final int DIGIT_COUNT = 10;

    // 测试集标签只在预测后核对答案，不作为特征传给 predict。
    // Use test labels only to check predictions; never pass them as input features.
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

        // 小数组用于检查下标排序，应输出 1 3 4，不参与测试集正确率计算。
        // Small sorting check (expected 1 3 4); does not contribute to test accuracy.
        int[] checkDistances = {45, 1, 38, 2, 3};
        int[] nearest = findNearestIndices(checkDistances, 3);

        System.out.print("最近邻下标检查 / Nearest indices (expected 1 3 4): ");
        for (int index : nearest) {
            System.out.print(index + " ");
        }
        System.out.println();

        double accuracy = calculateAccuracy(samples, labels, testSamples, testLabels, DEFAULT_K);
        System.out.println("UCI 独立测试集正确率 / UCI test accuracy: " + accuracy * 100 + "%");
    }

    // ==================== 数据读取与构建 / Data Loading ====================

    /**
     * 读取整个数据文件：先统计非空行数，再逐行解析为包含标签的二维数组。
     * Count non-blank lines, then parse each row into a 2D array that includes labels.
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

    /**
     * 统计文件中的非空行数，供定长数组分配空间。
     * Count non-blank lines in the file for fixed-size array allocation.
     */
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

    /**
     * 解析逗号分隔的整数行；输入不应包含标题或缺失值。
     * Parse a comma-separated line of integers without headers or missing values.
     */
    public static int[] parseLine(String line) {
        String[] parts = line.split(",");
        int[] numbers = new int[parts.length];

        for (int i = 0; i < parts.length; i++) {
            numbers[i] = Integer.parseInt(parts[i].trim());
        }

        return numbers;
    }

    /**
     * 从每行中去掉最后一列标签，生成与原行顺序一致的特征矩阵。
     * Copy each row without its final label column, preserving row order.
     */
    public static int[][] buildSamples(int[][] rows) {
        int[][] samples = new int[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            samples[i] = extractFeatures(rows[i]);
        }
        return samples;
    }

    /**
     * 提取每行最后一列的数字标签，与 buildSamples 保持相同的行顺序。
     * Extract the final label from each row, preserving the same order as buildSamples.
     */
    public static int[] buildLabels(int[][] rows) {
        int[] labels = new int[rows.length];
        for (int i = 0; i < rows.length; i++) {
            labels[i] = extractLabel(rows[i]);
        }
        return labels;
    }

    public static int[] extractFeatures(int[] row) {
        if (row.length < 2) {
            throw new IllegalArgumentException(
                    "每行至少需要一个特征和一个标签 / Each row requires at least one feature and a label"
            );
        }

        int[] features = new int[row.length - 1];
        System.arraycopy(row, 0, features, 0, features.length);
        return features;
    }

    public static int extractLabel(int[] row) {
        if (row.length == 0) {
            throw new IllegalArgumentException("数据行不能为空 / Row must not be empty");
        }
        return row[row.length - 1];
    }

    /**
     * 读取非空文件的第一行。保留此入门练习方法；完整加载请使用 readAllRows。
     * Read the first line of a nonempty file. Kept for learning; use readAllRows for full loading.
     */
    public static String readFirstLine(String filePath) throws FileNotFoundException {
        try (Scanner reader = new Scanner(new File(filePath))) {
            return reader.nextLine();
        }
    }

    // ==================== K近邻分类 / KNN Classification ====================

    /**
     * 对 input 分类：计算距离 → 选择最近 K 个样本 → 投票 → 返回数字标签。
     * Classify input: calculate distances, select K neighbors, vote, and return a digit label.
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
     * 计算等长特征数组的平方欧氏距离：累加 (a[i] - b[i])²。
     * Compute squared Euclidean distance for equal-length arrays: sum (a[i] - b[i])^2.
     * 本项目特征为64个0～16的整数，最大距离为64×16²，int 足够保存。
     * For 64 integers in 0-16, the max distance is 64 * 16^2, which fits in int.
     */
    public static int distanceSquared(int[] a, int[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException(
                    "特征长度不一致 / Feature lengths do not match: " + a.length + " vs " + b.length
            );
        }

        int sum = 0;
        for (int i = 0; i < a.length; i++) {
            int diff = a[i] - b[i];
            sum += diff * diff;
        }
        return sum;
    }

    /**
     * 局部选择排序：每轮从未选出的样本中找一个最近邻，只选 k 轮，复杂度 O(k*n)。
     * Partial selection sort: select one nearest remaining sample per round for k rounds, O(k*n).
     * 只交换下标以保留距离与样本、标签的对应关系；距离相等时不保证保持原顺序。
     * Swaps indices to preserve sample/label alignment; not stable for distance ties.
     */
    public static int[] findNearestIndices(int[] distances, int k) {
        if (k < 1 || k > distances.length) {
            throw new IllegalArgumentException(
                    "K 必须在1到" + distances.length + "之间 / K must be between 1 and " + distances.length
            );
        }

        int[] indices = new int[distances.length];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = i;
        }

        int[] nearestIndices = new int[k];
        for (int i = 0; i < k; i++) {
            int minPosition = i; // indices 中的位置，不是距离值或数字标签 / Position in indices, not distance or digit label.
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
     * 统计前 k 个最近邻的数字投票；返回长度为 10 的数组，下标为数字类别 0～9。
     * Count digit votes from the top k neighbors; returns a length-10 array indexed by digit 0-9.
     */
    public static int[] countVotes(int[] sortedIndices, int[] labels, int k) {
        if (k < 1 || k > sortedIndices.length) {
            throw new IllegalArgumentException(
                    "K 必须在1到" + sortedIndices.length + "之间 / K must be between 1 and " + sortedIndices.length
            );
        }

        int[] votes = new int[DIGIT_COUNT];
        for (int i = 0; i < k; i++) {
            int sampleIndex = sortedIndices[i]; // 邻居排名位置 → 原样本下标 / Neighbor position -> original sample index.
            int label = labels[sampleIndex];    // 原样本下标 → 数字标签 / Original sample index -> digit label.
            if (label < 0 || label >= DIGIT_COUNT) {
                throw new IllegalArgumentException("无效数字标签 / Invalid digit label: " + label);
            }
            votes[label]++;
        }
        return votes;
    }

    /**
     * 返回得票最多的数字类别（0～9）；从小到大扫描并使用 >，平票时保留较小数字。
     * Return the most voted digit (0-9); ascending scan with > retains the smaller digit on ties.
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

    /**
     * 完整选择排序，保留供学习对照；当前预测使用 findNearestIndices。
     * Full selection sort, kept for comparison; prediction uses findNearestIndices.
     */
    public static int[] sortIndicesByDistance(int[] distances) {
        if (distances.length == 0) {
            return new int[0];
        }
        return findNearestIndices(distances, distances.length);
    }

    // ==================== 模型评估 / Evaluation ====================

    /**
     * 对独立测试集逐个预测，返回 0～1 的正确率（非画板手写实测正确率）。
     * Predict each test sample and return accuracy in 0-1 (not canvas-drawing accuracy).
     */
    public static double calculateAccuracy(
            int[][] samples, int[] labels,
            int[][] testSamples, int[] testLabels, int k) {

        if (testSamples.length == 0) {
            throw new IllegalArgumentException(
                    "测试样本不能为空 / Test samples must not be empty"
            );
        }

        int correctCount = 0;
        for (int i = 0; i < testSamples.length; i++) {
            int predicted = predict(testSamples[i], samples, labels, k);
            if (predicted == testLabels[i]) {
                correctCount++;
            }
        }

        return (double) correctCount / testSamples.length;
    }
}
