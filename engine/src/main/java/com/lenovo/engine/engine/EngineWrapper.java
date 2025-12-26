package com.lenovo.engine.engine;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Environment;
import android.util.Log;

import com.lenovo.engine.AgeDetector;
import com.lenovo.engine.FaceDetector;
import com.lenovo.engine.KeyPointDetector;
import com.lenovo.engine.Live;
import com.lenovo.engine.bean.DetectionResult;
import com.lenovo.engine.bean.FaceBox;

import java.util.List;

public class EngineWrapper {
  public static String modelFile = Environment.getExternalStorageDirectory().getPath() + "/lenovo_model/";

  private final Live live = new Live();
  private final FaceDetector faceDetector = new FaceDetector();
  private final AgeDetector ageDetector = new AgeDetector();
  private final KeyPointDetector keyPointDetector = new KeyPointDetector();
  private static volatile EngineWrapper instance;

  private EngineWrapper() {
  }

  public static EngineWrapper getInstance() {
    if (instance == null) {
      synchronized (EngineWrapper.class) {
        if (instance == null) {
          instance = new EngineWrapper();
        }
      }
    }
    return instance;
  }

  /**
   * 初始化模型
   *
   * @param context 上下文
   * @return 是否初始化成功
   */
  public boolean init(Context context) {
    int ret = faceDetector.loadModel(context.getAssets());
    if (ret == 0) {
      ret = live.loadModel(context.getAssets());
      if (ret == 0) {
        ret = ageDetector.loadModel(context.getAssets());
        if (ret == 0) {
          keyPointDetector.loadModel(context.getAssets());
          return true;
        }
      }
    }
    return false;
  }

  public void unInit() {
    faceDetector.destroy();
    live.destroy();
    ageDetector.destroy();
  }

  public List<FaceBox> detectFace(Bitmap bitmap) {
    return faceDetector.detect(bitmap);
  }

  public List<FaceBox> detectFaceTmp(byte[] yuv, int width, int height, int ori) {
    return keyPointDetector.detect(yuv, width, height, ori);
  }

  public List<FaceBox> detectFace(byte[] yuv, int width, int height, int ori) {
    return faceDetector.detect(yuv, width, height, ori);
  }

  public float detectLive(byte[] yuv, int width, int height, int ori, FaceBox faceBox) {
    return live.detect(yuv, width, height, ori, faceBox);
  }

  public void detectAge(Bitmap bitmap) {
    ageDetector.detect(bitmap);
  }

  public DetectionResult detect(byte[] yuv, int width, int height, int ori) {
    detectAge(null);

    long start1 = System.currentTimeMillis();
    List<FaceBox> faceBoxes = detectFaceTmp(yuv, width, height, ori);
    long end1 = System.currentTimeMillis();
    long time1 = end1 - start1;
    Log.d("ncnnFace", "人脸检测耗时：" + time1 + " ms");

    //List<FaceBox> faceBoxes = detectFace(yuv, width, height, ori);
    if (!faceBoxes.isEmpty()) {
      long start = System.currentTimeMillis();
      FaceBox faceBox = faceBoxes.get(0);

      float c = detectLive(yuv, width, height, ori, faceBox);
      faceBox.setConfidence(c);

      long end = System.currentTimeMillis();
      long time = end - start;
      return new DetectionResult(faceBox.getLeft(), faceBox.getTop(), faceBox.getRight(), faceBox.getBottom(), faceBox.getConfidence(), time, true);
    }
    return new DetectionResult();
  }
}
