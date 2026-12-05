package com.example.equipmentleasing.common.ml;

import android.content.Context;
import android.graphics.Bitmap;

import com.google.ai.edge.litert.Accelerator;
import com.google.ai.edge.litert.CompiledModel;
import com.google.ai.edge.litert.Environment;
import com.google.ai.edge.litert.TensorBuffer;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Isolates LiteRT's Kotlin metadata classes from the app's older Kotlin compiler. */
public final class LocalEquipmentDefectModel {
    private static final String MODEL_ASSET = "equipment_defect_model.tflite";
    private static final String LABELS_ASSET = "equipment_defect_labels.txt";
    private static final int IMAGE_SIZE = 224;
    private static final int PIXEL_COUNT = IMAGE_SIZE * IMAGE_SIZE;
    private static final int INPUT_ELEMENTS = PIXEL_COUNT * 3;
    private static final float RAW_SCORE_REJECTION_THRESHOLD = 0.91f;

    private static Environment environment;
    private static Engine engine;

    private LocalEquipmentDefectModel() {}

    public static Prediction classify(Context context, Bitmap bitmap) throws Exception {
        if (engine == null) {
            if (environment == null) environment = Environment.create();
            engine = new Engine(context, environment);
        }
        return engine.classify(bitmap);
    }

    public static final class Prediction {
        private final String label;
        private final boolean recognized;
        private final float rawTopScore;

        Prediction(String label, boolean recognized, float rawTopScore) {
            this.label = label;
            this.recognized = recognized;
            this.rawTopScore = rawTopScore;
        }

        public String getLabel() { return label; }
        public boolean isRecognized() { return recognized; }
        public float getRawTopScore() { return rawTopScore; }
    }

    private static final class Engine {
        private final List<String> labels;
        private final CompiledModel model;
        private final List<TensorBuffer> inputs = new ArrayList<>();
        private final List<TensorBuffer> outputs = new ArrayList<>();

        Engine(Context context, Environment environment) throws Exception {
            labels = readLabels(context);
            if (labels.size() != 6) throw new IllegalStateException("Expected six classifier labels");
            model = CompiledModel.create(
                    context.getAssets(),
                    MODEL_ASSET,
                    new CompiledModel.Options(Accelerator.CPU),
                    environment
            );
            try {
                inputs.addAll(model.createInputBuffers());
                outputs.addAll(model.createOutputBuffers());
                // RGB has three float values per pixel, matching the [1, 224, 224, 3] model input.
                infer(new float[INPUT_ELEMENTS]); // warm up before the first renter photo
            } catch (Exception failure) {
                close();
                throw failure;
            }
        }

        Prediction classify(Bitmap source) throws Exception {
            Bitmap scaled = Bitmap.createScaledBitmap(source, IMAGE_SIZE, IMAGE_SIZE, true);
            Bitmap readable = scaled.copy(Bitmap.Config.ARGB_8888, false);
            if (readable == null) {
                if (scaled != source) scaled.recycle();
                throw new IllegalStateException("Could not prepare the return photo for analysis");
            }
            try {
                int[] pixels = new int[PIXEL_COUNT];
                readable.getPixels(pixels, 0, IMAGE_SIZE, 0, 0, IMAGE_SIZE, IMAGE_SIZE);
                float[] input = new float[INPUT_ELEMENTS];
                for (int i = 0; i < pixels.length; i++) {
                    int pixel = pixels[i];
                    // The model contains its own 0..255 to -1..1 Rescaling layer.
                    input[i * 3] = (pixel >> 16) & 0xFF;
                    input[i * 3 + 1] = (pixel >> 8) & 0xFF;
                    input[i * 3 + 2] = pixel & 0xFF;
                }
                float[] scores = infer(input);
                if (scores.length != labels.size()) {
                    throw new IllegalStateException("Model output does not match the six defect labels");
                }
                // This model has no Softmax layer; use its raw scores for ranking and rejection.
                int best = 0;
                for (int i = 1; i < scores.length; i++) {
                    if (scores[i] > scores[best]) best = i;
                }
                float rawTopScore = scores[best];
                return new Prediction(
                        labels.get(best),
                        rawTopScore >= RAW_SCORE_REJECTION_THRESHOLD,
                        rawTopScore
                );
            } finally {
                readable.recycle();
                if (scaled != source && !scaled.isRecycled()) scaled.recycle();
            }
        }

        private float[] infer(float[] input) throws Exception {
            inputs.get(0).writeFloat(input);
            model.run(inputs, outputs);
            return outputs.get(0).readFloat();
        }

        private void close() {
            for (TensorBuffer buffer : inputs) {
                try { buffer.close(); } catch (Exception ignored) { }
            }
            for (TensorBuffer buffer : outputs) {
                try { buffer.close(); } catch (Exception ignored) { }
            }
            try { model.close(); } catch (Exception ignored) { }
        }

        private static List<String> readLabels(Context context) throws Exception {
            List<String> result = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    context.getAssets().open(LABELS_ASSET), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String label = line.trim();
                    if (!label.isEmpty()) result.add(label);
                }
            }
            return result;
        }
    }
}
