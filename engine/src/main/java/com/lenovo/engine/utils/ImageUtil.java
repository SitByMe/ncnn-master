package com.lenovo.engine.utils;

import android.graphics.ImageFormat;
import android.media.Image;
import android.util.Log;

import androidx.annotation.IntDef;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.nio.ByteBuffer;

public class ImageUtil {

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({Type.YUV420P, Type.YUV420SP, Type.NV21})
  public @interface Type {
    int YUV420P = 0;
    int YUV420SP = 1;
    int NV21 = 2;
  }

  private static final String TAG = "ImageUtil";

  void encodeYUV420SP(byte[] yuv420sp, int[] argb, int width, int height) {
    final int frameSize = width * height;
    int yIndex = 0;
    int uvIndex = frameSize;
    int a, r, g, b, y, u, v;
    int index = 0;
    for (int j = 0; j < height; j++) {
      for (int i = 0; i < width; i++) {
        // a is not used obviously
        a = (argb[index] & 0xff000000) >> 24;
        r = (argb[index] & 0xff0000) >> 16;
        g = (argb[index] & 0xff00) >> 8;
        b = (argb[index] & 0xff) >> 0;
        // well known RGB to YUV algorithm
        y = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
        u = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
        v = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;
        // NV21 has a plane of Y and interleaved planes of VU each sampled by a factor of 2
        //    meaning for every 4 Y pixels there are 1 V and 1 U.  Note the sampling is every other
        //    pixel AND every other scanline.
        yuv420sp[yIndex++] = (byte) ((y < 0) ? 0 : ((y > 255) ? 255 : y));
        if (j % 2 == 0 && index % 2 == 0) {
          yuv420sp[uvIndex++] = (byte) ((v < 0) ? 0 : ((v > 255) ? 255 : v));
          yuv420sp[uvIndex++] = (byte) ((u < 0) ? 0 : ((u > 255) ? 255 : u));
        }
        index++;
      }
    }
  }

  public static byte[] rgba2yuv(byte[] rgba, int w, int h) {
    final int l = w * h;
    byte[] res = new byte[l * 3 / 2];
    int index = 0;
    int yIndex = 0;
    int uvIndex = l;
    int a, r, g, b, y, u, v;
    for (int j = 0; j < h; j++) {
      for (int i = 0; i < w; i++) {

        r = rgba[index * 4 + 0] & 0xff;
        g = rgba[index * 4 + 1] & 0xff;
        b = rgba[index * 4 + 2] & 0xff;
        a = 0;

        // well known RGB to YUV algorithm
        y = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
        u = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
        v = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;

        // NV21 has a plane of Y and interleaved planes of VU each sampled by a factor of 2
        //    meaning for every 4 Y pixels there are 1 V and 1 U.  Note the sampling is every other
        //    pixel AND every other scanline.
        res[yIndex++] = (byte) ((y < 0) ? 0 : ((y > 255) ? 255 : y));
        if (j % 2 == 0 && index % 2 == 0) {
          res[uvIndex++] = (byte) ((u < 0) ? 0 : ((u > 255) ? 255 : u));
          res[uvIndex++] = (byte) ((v < 0) ? 0 : ((v > 255) ? 255 : v));

        }

        index++;
      }
    }
    return res;
  }

  /***
   * 此方法内注释以640*480为例
   * 未考虑CropRect的
   *
   * @param image image
   * @param type type
   * @return result
   */
  public static byte[] getBytesFromImageAsType(Image image, @Type int type) {
    try {
      //获取源数据，如果是YUV格式的数据planes.length = 3
      //plane[i]里面的实际数据可能存在byte[].length <= capacity (缓冲区总大小)
      final Image.Plane[] planes = image.getPlanes();
      //数据有效宽度，一般的，图片width <= rowStride，这也是导致byte[].length <= capacity的原因
      // 所以我们只取width部分
      int width = image.getWidth();
      int height = image.getHeight();
      //此处用来装填最终的YUV数据，需要1.5倍的图片大小，因为Y U V 比例为 4:1:1
      byte[] yuvBytes = new byte[width * height * ImageFormat.getBitsPerPixel(ImageFormat.YUV_420_888) / 8];
      //目标数组的装填到的位置
      int dstIndex = 0;
      //临时存储uv数据的
      byte[] uBytes = new byte[width * height / 4];
      byte[] vBytes = new byte[width * height / 4];
      int uIndex = 0;
      int vIndex = 0;

      int pixelsStride, rowStride;
      for (int i = 0; i < planes.length; i++) {
        pixelsStride = planes[i].getPixelStride();
        rowStride = planes[i].getRowStride();
        ByteBuffer buffer = planes[i].getBuffer();
        //如果pixelsStride==2，一般的Y的buffer长度=640*480，UV的长度=640*480/2-1
        //源数据的索引，y的数据是byte中连续的，u的数据是v向左移以为生成的，两者都是偶数位为有效数据
        byte[] bytes = new byte[buffer.capacity()];
        buffer.get(bytes);
        int srcIndex = 0;
        if (i == 0) {
          //直接取出来所有Y的有效区域，也可以存储成一个临时的bytes，到下一步再copy
          for (int j = 0; j < height; j++) {
            System.arraycopy(bytes, srcIndex, yuvBytes, dstIndex, width);
            srcIndex += rowStride;
            dstIndex += width;
          }
        } else if (i == 1) {
          //根据pixelsStride取相应的数据
          for (int j = 0; j < height >> 1; j++) {
            for (int k = 0; k < width >> 1; k++) {
              uBytes[uIndex++] = bytes[srcIndex];
              srcIndex += pixelsStride;
            }
            if (pixelsStride == 2) {
              srcIndex += rowStride - width;
            } else if (pixelsStride == 1) {
              srcIndex += rowStride - (width >> 1);
            }
          }
        } else if (i == 2) {
          //根据pixelsStride取相应的数据
          for (int j = 0; j < height / 2; j++) {
            for (int k = 0; k < width / 2; k++) {
              vBytes[vIndex++] = bytes[srcIndex];
              srcIndex += pixelsStride;
            }
            if (pixelsStride == 2) {
              srcIndex += rowStride - width;
            } else if (pixelsStride == 1) {
              srcIndex += rowStride - width / 2;
            }
          }
        }
      }
      image.close();
      //根据要求的结果类型进行填充
      switch (type) {
        case Type.YUV420P:
          System.arraycopy(uBytes, 0, yuvBytes, dstIndex, uBytes.length);
          System.arraycopy(vBytes, 0, yuvBytes, dstIndex + uBytes.length, vBytes.length);
          break;
        case Type.YUV420SP:
          for (int i = 0; i < vBytes.length; i++) {
            yuvBytes[dstIndex++] = uBytes[i];
            yuvBytes[dstIndex++] = vBytes[i];
          }
          break;
        case Type.NV21:
          for (int i = 0; i < vBytes.length; i++) {
            yuvBytes[dstIndex++] = vBytes[i];
            yuvBytes[dstIndex++] = uBytes[i];
          }
          break;
        default:
          break;
      }
      return yuvBytes;
    } catch (final Exception e) {
      if (image != null) {
        image.close();
      }
      Log.i(TAG, e.toString());
    }
    return null;
  }
}