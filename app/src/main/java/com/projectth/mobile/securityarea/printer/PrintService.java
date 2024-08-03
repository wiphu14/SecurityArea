package com.projectth.mobile.securityarea.printer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Bitmap.Config;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.Handler;
import android.util.Log;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;

/**
 * Print Service for image,GBK text,Unicode text
 *
 * @author xuxl
 * @DateTime 2014-10-07 18:09:17
 */
public class PrintService {
    private static final String TAG = "PrintService";
    public static boolean getState = false;
    public static byte printState = 0;
    public static boolean isFUll = false;
    public static boolean isMain;
    public static final String ACTION_USB_PERMISSION = "com.wch.wchusbdriver.USB_PERMISSION";

    public static String print_Language="GBK";

    static PrinterClass _pl = null;

    public static void PrinterInit(int position, Context context, Handler mhandler, Handler handler) {
        _pl = PrinterClassFactory.create(position, context, mhandler, handler);
    }

    public static PrinterClass pl() {
        return _pl;
    }

    /**
     * Image Width<br/>
     * 58mm paper please set imageWidth=48<br/>
     * 80mm paper please set imageWidth=72
     */
    public static int imageWidth = 48;

    /**
     * change the text to gbk byte array
     *
     * @param textStr
     *            String text
     * @return gbk byte array
     */
    public byte[] getText(String textStr) {
        // TODO Auto-generated method stubbyte[] send;
        byte[] send = null;
        try {
            send = textStr.getBytes(print_Language);
        } catch (UnsupportedEncodingException e) {
            send = textStr.getBytes();
        }
        return send;
    }

    /**
     * change the bitmap to byte array
     *
     * @param bitmap
     * @return byte array
     */
    public byte[] getImage(Bitmap bitmap) {
        // TODO Auto-generated method stub
        bitmap = resizeImage(bitmap, imageWidth * 8,  bitmap.getHeight());


        // 图片缩放后，重新绘制到空白底图上，保证图片宽度一定是指定384或576
        Bitmap bitmapPrint = Bitmap.createBitmap(imageWidth * 8, bitmap.getHeight(), Config.RGB_565);
        Canvas canvas = new Canvas(bitmapPrint);
        Paint paint = new Paint();
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(bitmap, 0, 0, paint);
        bitmap.recycle();
        bitmap = null;


        int mWidth = bitmapPrint.getWidth();
        int mHeight = bitmapPrint.getHeight();

        int[] mIntArray = new int[mWidth * mHeight];
        bitmapPrint.getPixels(mIntArray, 0, mWidth, 0, 0, mWidth, mHeight);
        byte[] bt = PrinterLib.getBitmapData(mIntArray, mWidth, mHeight);

        // byte[] bt = PrinterLib.getBitmapData(bitmap);

        bitmapPrint.recycle();
        return bt;
    }

    public byte[] getImageGray(Bitmap bitmap) {
        // TODO Auto-generated method stub
        int mHeight = bitmap.getHeight();
        bitmap = resizeImage(bitmap, imageWidth * 8, mHeight);

        // 图片缩放后，重新绘制到空白底图上，保证图片宽度一定是指定384或576
        Bitmap bitmapPrint = Bitmap.createBitmap(imageWidth * 8, bitmap.getHeight(), Config.RGB_565);
        Canvas canvas = new Canvas(bitmapPrint);
        Paint paint = new Paint();
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(bitmap, 0, 0, paint);
        bitmap.recycle();
        bitmap = null;

        int w = bitmapPrint.getWidth();
        int h = bitmapPrint.getHeight();
        int[] mIntArray = new int[w * h];
        bitmapPrint.getPixels(mIntArray, 0, w, 0, 0, w, h);
        byte[] bt = PrinterLib.getBitmapDataGray(mIntArray, w, h);

        // byte[] bt = PrinterLib.getBitmapData(bitmap);
        //getFileFromBytes(bt, "/sdcard/1.print");

        bitmapPrint.recycle();
        return bt;
    }
    public byte[] getImagePoint(Bitmap bitmap) {
        byte temp = 0;
        int j = 7;
        int start = 0;
        bitmap = resizeImage(bitmap, imageWidth * 8, bitmap.getHeight());
        int mWidth=bitmap.getWidth();
        int mHeight = bitmap.getHeight();
        bitmap=convertGreyImgByFloyd(bitmap);
        saveBitmap(bitmap);
        int[] data = new int[mWidth * mHeight];
        int perline = mWidth / 8;
        byte[] result = new byte[mWidth * mHeight / 8];
        bitmap.getPixels(data, 0, mWidth, 0, 0, mWidth, mHeight);
        for (int i = 0; i < mWidth * mHeight; i++) {
            temp = (byte) ((byte) (data[i] << j) + temp);
            j--;
            if (j < 0) {
                j = 7;
            }
            if (i % 8 == 7) {
                result[start++] = temp;
                temp = 0;
            }
        }
        if (j != 7) {
            result[start++] = temp;
        }

        int aHeight = 24 - (mHeight) % 24;
        byte[] add = new byte[aHeight * perline];
        byte[] nresult = new byte[mWidth * (mHeight) / 8 + aHeight * perline];
        System.arraycopy(result, 0, nresult, 0, result.length);
        System.arraycopy(add, 0, nresult, result.length, add.length);

        int newSize = 0;

        short widthLine = (short)(mWidth / 8);
        short heightLine = 24;
        int headLen = 8;

        int totalPackage = mHeight / heightLine;
        int endPackage = mHeight % heightLine;
        if (endPackage != 0)
        {
            newSize=((totalPackage + 1) * headLen) + nresult.length;// 打印数组
        }else{
            newSize=totalPackage * headLen + nresult.length;
        }

        byte[] bytesImage = new byte[newSize];// 打印数组

        byte[] bytehead = new byte[headLen];// 每行打印头

        bytehead[0] = (byte)0x1d;
        bytehead[1] = (byte)0x76;
        bytehead[2] = (byte)0x30;
        bytehead[3] = (byte)0x00;
        bytehead[4] = (byte)(widthLine & 0xff);//xL
        bytehead[5] = (byte)(widthLine >> 8);//xH
        bytehead[6] = (byte)(heightLine & 0xff);//yL
        bytehead[7] = (byte)(heightLine >> 8);//yH
        for (int index = 0; index < mHeight; index += heightLine)
        {
            int copyLen = perline;
            if (mHeight - index < heightLine)
            {
                copyLen = mHeight - index;
            }
            int headStart = ((index * perline) + (index / heightLine * headLen));
            System.arraycopy(bytehead, 0, bytesImage, headStart, headLen);
            System.arraycopy(nresult, index * perline, bytesImage, headStart + headLen, (heightLine * perline));
        }
        return bytesImage;
    }
    /***
     * 图片去色,返回灰度图片
     * @param bmpOriginal 传入的图片
     * @return 去色后的图片
     */
    public static Bitmap toGrayscale(Bitmap bmpOriginal) {
        int width, height;
        height = bmpOriginal.getHeight();
        width = bmpOriginal.getWidth();


        Bitmap bmpGrayscale = Bitmap.createBitmap(width, height, Config.RGB_565);
        Canvas c = new Canvas(bmpGrayscale);
        Paint paint = new Paint();
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0);
        ColorMatrixColorFilter f = new ColorMatrixColorFilter(cm);
        paint.setColorFilter(f);
        c.drawBitmap(bmpOriginal, 0, 0, paint);
        return bmpGrayscale;
    }

    public Bitmap convertGreyImgByFloyd(Bitmap img) {
        int width = img.getWidth();         //获取位图的宽
        int height = img.getHeight();       //获取位图的高
        int[] pixels = new int[width * height]; //通过位图的大小创建像素点数组
        img.getPixels(pixels, 0, width, 0, 0, width, height);
        int[] gray = new int[height * width];
        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                int grey = pixels[width * i + j];
                int red = ((grey & 0x00FF0000) >> 16);
                gray[width * i + j] = red;
            }
        }
        int e = 0;
        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                int g = gray[width * i + j];
                if (g >= 128) {
                    pixels[width * i + j] = 0xffffffff;
                    e = g - 255;
                } else {
                    pixels[width * i + j] = 0xff000000;
                    e = g - 0;
                }
                if (j < width - 1 && i < height - 1) {
                    //右边像素处理
                    gray[width * i + j + 1] += 3 * e / 8;

                    //下
                    gray[width * (i + 1) + j] += 3 * e / 8;

                    //右下
                    gray[width * (i + 1) + j + 1] += e / 4;
                } else if (j == width - 1 && i < height - 1) {//靠右或靠下边的像素的情况
                    //下方像素处理
                    gray[width * (i + 1) + j] += 3 * e / 8;
                } else if (j < width - 1 && i == height - 1) {
                    //右边像素处理
                    gray[width * (i) + j + 1] += e / 4;
                }
            }
        }

        Bitmap mBitmap = Bitmap.createBitmap(width, height, Config.RGB_565);
        mBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return mBitmap;
    }
    public byte[] getImageRaster(Bitmap bitmap) {
        // TODO Auto-generated method stub
        int mHeight = bitmap.getHeight();
        bitmap = resizeImage(bitmap, imageWidth * 8, mHeight);

        // 图片缩放后，重新绘制到空白底图上，保证图片宽度一定是指定384或576
        Bitmap bitmapPrint = Bitmap.createBitmap(imageWidth * 8, bitmap.getHeight(), Config.RGB_565);
        Canvas canvas = new Canvas(bitmapPrint);
        Paint paint = new Paint();
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(bitmap, 0, 0, paint);
        bitmap.recycle();
        bitmap = null;

        int w = bitmapPrint.getWidth();
        int h = bitmapPrint.getHeight();
        int[] mIntArray = new int[w * h];
        bitmapPrint.getPixels(mIntArray, 0, w, 0, 0, w, h);
        byte[] bt = PrinterLib.getRasterBitmapData(mIntArray, w, h);

        //byte[] bt = PrinterLib.getBitmapData(bitmap);
        getFileFromBytes(bt, "/sdcard/1.print");

        bitmapPrint.recycle();
        return bt;
    }

    /**
     * 把字节数组保存为一个文件
     *
     * @EditTime 2007-8-13 上午11:45:56
     */
    public static File getFileFromBytes(byte[] b, String outputFile) {
        BufferedOutputStream stream = null;
        File file = null;
        try {
            file = new File(outputFile);
            FileOutputStream fstream = new FileOutputStream(file);
            stream = new BufferedOutputStream(fstream);
            stream.write(b);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException e1) {
                    e1.printStackTrace();
                }
            }
        }
        return file;
    }

    /**
     * change the text to unicode byte array
     *
     * @param textStr
     *            String text
     * @return unicode byte array
     */
    public byte[] getTextUnicode(String textStr) {
        // TODO Auto-generated method stub
        byte[] send = string2Unicode(textStr);
        return send;
    }

    /**
     * 重新调整图片大小 resize the bitmap
     *
     * @param bitmap
     * @param w
     * @param h
     * @return 返回对应大小的图片
     */
    public static Bitmap resizeImage(Bitmap bitmap, int w, int h) {
        Bitmap BitmapOrg = bitmap;
        int width = BitmapOrg.getWidth();
        int height = BitmapOrg.getHeight();
        Bitmap resizedBitmap;
        if (width > w) {
            float scaleWidth = ((float) w) / width;
            float scaleHeight = ((float) h) / height;
            Matrix matrix = new Matrix();
            matrix.postScale(scaleWidth, scaleWidth);
            resizedBitmap = Bitmap.createBitmap(BitmapOrg, 0, 0, width, height, matrix, true);
        } else if (height > h && width < w) {
            float scaleWidth = ((float) w) / width;
            float scaleHeight = ((float) h) / height;
            Matrix matrix = new Matrix();
            matrix.postScale(scaleHeight, scaleHeight);
            resizedBitmap = Bitmap.createBitmap(BitmapOrg, 0, 0, width, height, matrix, true);
        } else {
            resizedBitmap = Bitmap.createBitmap(width, height, Config.RGB_565);
            Canvas canvas = new Canvas(resizedBitmap);
            Paint paint = new Paint();
            canvas.drawColor(Color.WHITE);
            canvas.drawBitmap(bitmap, 0, 0, paint);
        }
        return resizedBitmap;
    }

    public static byte[] string2Unicode(String s) {
        try {
            StringBuffer out = new StringBuffer("");
            byte[] bytes = s.getBytes("unicode");
            byte[] bt = new byte[bytes.length - 2];
            for (int i = 2, j = 0; i < bytes.length - 1; i += 2, j += 2) {
                bt[j] = (byte) (bytes[i + 1] & 0xff);
                bt[j + 1] = (byte) (bytes[i] & 0xff);
            }
            return bt;
        } catch (Exception e) {
            try {
                byte[] bt = s.getBytes("GBK");
                return bt;
            } catch (UnsupportedEncodingException e1) {
                // TODO Auto-generated catch block
                e1.printStackTrace();
                return null;
            }
        }
    }

    private byte[] StartBmpToPrintCode(Bitmap bitmap) {
        byte temp = 0;
        int j = 7;
        int start = 0;
        if (bitmap != null) {
            int mWidth = bitmap.getWidth();
            int mHeight = bitmap.getHeight();

            int[] mIntArray = new int[mWidth * mHeight];
            byte[] data = new byte[mWidth * mHeight];
            bitmap.getPixels(mIntArray, 0, mWidth, 0, 0, mWidth, mHeight);
            encodeYUV420SP(data, mIntArray, mWidth, mHeight);
            byte[] result = new byte[mWidth * mHeight / 8];
            for (int i = 0; i < mWidth * mHeight; i++) {
                temp = (byte) ((byte) (data[i] << j) + temp);
                j--;
                if (j < 0) {
                    j = 7;
                }
                if (i % 8 == 7) {
                    result[start++] = temp;
                    temp = 0;
                }
            }
            if (j != 7) {
                result[start++] = temp;
            }

            int aHeight = 24 - mHeight % 24;
            int perline = mWidth / 8;
            byte[] add = new byte[aHeight * perline];
            byte[] nresult = new byte[mWidth * mHeight / 8 + aHeight * perline];
            System.arraycopy(result, 0, nresult, 0, result.length);
            System.arraycopy(add, 0, nresult, result.length, add.length);

            byte[] byteContent = new byte[(mWidth / 8 + 4) * (mHeight + aHeight)];// 打印数组
            byte[] bytehead = new byte[4];// 每行打印头
            bytehead[0] = (byte) 0x1f;
            bytehead[1] = (byte) 0x10;
            bytehead[2] = (byte) (mWidth / 8);
            bytehead[3] = (byte) 0x00;
            for (int index = 0; index < mHeight + aHeight; index++) {
                System.arraycopy(bytehead, 0, byteContent, index * (perline + 4), 4);
                System.arraycopy(nresult, index * perline, byteContent, index * (perline + 4) + 4, perline);

            }
            return byteContent;
        }
        return null;

    }

    public void encodeYUV420SP(byte[] yuv420sp, int[] rgba, int width, int height) {
        final int frameSize = width * height;
        int[] U, V;
        U = new int[frameSize];
        V = new int[frameSize];
        final int uvwidth = width / 2;
        int r, g, b, y, u, v;
        int bits = 8;
        int index = 0;
        int f = 0;
        for (int j = 0; j < height; j++) {
            for (int i = 0; i < width; i++) {
                r = (rgba[index] & 0xff000000) >> 24;
                g = (rgba[index] & 0xff0000) >> 16;
                b = (rgba[index] & 0xff00) >> 8;
                // rgb to yuv
                y = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
                u = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
                v = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;
                // clip y
                // yuv420sp[index++] = (byte) ((y < 0) ? 0 : ((y > 255) ? 255 :
                // y));
                byte temp = (byte) ((y < 0) ? 0 : ((y > 255) ? 255 : y));
                yuv420sp[index++] = temp > 0 ? (byte) 1 : (byte) 0;

                // {
                // if (f == 0) {
                // yuv420sp[index++] = 0;
                // f = 1;
                // } else {
                // yuv420sp[index++] = 1;
                // f = 0;
                // }

                // }

            }

        }
        f = 0;
    }

    /**
     * 将字符串形式表示的十六进制数转换为byte数组
     */
    public static byte[] hexStringToBytes(String hexString) {
        hexString = hexString.toLowerCase();
        String[] hexStrings = hexString.split(" ");
        byte[] bytes = new byte[hexStrings.length];
        for (int i = 0; i < hexStrings.length; i++) {
            char[] hexChars = hexStrings[i].toCharArray();
            bytes[i] = (byte) (charToByte(hexChars[0]) << 4 | charToByte(hexChars[1]));
        }
        return bytes;
    }

    private static byte charToByte(char c) {
        return (byte) "0123456789abcdef".indexOf(c);
    }

    /**
     *
     * @param content
     */
    public void createFile(String path, byte[] content) throws IOException {
        FileOutputStream fos = new FileOutputStream(path);
        fos.write(content);
        fos.close();
    }

    /**
     * 保存图片
     */
    public void saveBitmap(Bitmap bm) {
        Log.e(TAG, "保存图片");
        File f = new File("/sdcard/point.jpg");
        if (f.exists()) {
            f.delete();
        }
        try {
            FileOutputStream out = new FileOutputStream(f);
            bm.compress(Bitmap.CompressFormat.PNG, 90, out);
            out.flush();
            out.close();
            Log.i(TAG, "已经保存");
        } catch (FileNotFoundException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }
}
